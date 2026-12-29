package com.nexamusic.desktop

import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.channels.FileChannel
import java.nio.channels.FileLock
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Ensures only a single NexaMusic Desktop process runs per user profile.
 *
 * When a second instance starts while the first is running (including hidden in the system tray),
 * the second instance notifies the first over a loopback socket to raise its window and exits.
 */
internal object DesktopSingleInstance {
    private const val COMMAND_SHOW = "SHOW"
    private const val LOCK_FILE_NAME = "instance.lock"
    private const val PORT_FILE_NAME = "instance.port"
    private const val CONNECT_TIMEOUT_MS = 1_000
    private const val PORT_READ_RETRIES = 6
    private const val PORT_READ_DELAY_MS = 100L

    private val released = AtomicBoolean(false)
    @Volatile private var lockChannel: FileChannel? = null
    @Volatile private var fileLock: FileLock? = null
    @Volatile private var serverSocket: ServerSocket? = null
    @Volatile private var listenerThread: Thread? = null

    private fun stateDir(): Path =
        Path.of(System.getProperty("user.home", "."), ".nexamusic")

    private fun migrateLegacyStateDir(target: Path) {
        val legacy = Path.of(System.getProperty("user.home", "."), ".bitchord")
        if (!Files.isDirectory(legacy)) return

        // Preserve the lock file inode and port file if an older build is still running.
        val legacyLockPath = legacy.resolve(LOCK_FILE_NAME)
        if (Files.exists(legacyLockPath)) {
            val channel = runCatching {
                FileChannel.open(legacyLockPath, StandardOpenOption.CREATE, StandardOpenOption.WRITE)
            }.getOrNull()
            if (channel != null) {
                val lock = runCatching { channel.tryLock() }.getOrNull()
                if (lock == null) {
                    runCatching { channel.close() }
                    notifyExisting(legacy.resolve(PORT_FILE_NAME))
                    throw IllegalStateException("An older NexaMusic instance is already running")
                }
                runCatching { lock.release() }
                runCatching { channel.close() }
            }
        }

        Files.createDirectories(target)
        Files.list(legacy).use { stream ->
            stream.forEach { source ->
                val destination = target.resolve(source.fileName)
                if (Files.exists(destination)) Files.deleteIfExists(source)
                else Files.move(source, destination)
            }
        }
        Files.deleteIfExists(legacy)
    }

    /**
     * Attempts to claim the single-instance lock.
     * Returns `true` if this process is the primary instance, or `false` if an existing instance
     * is already running and has been asked to show its window.
     */
    fun acquireOrNotifyExisting(
        dir: Path = stateDir(),
        onActivate: () -> Unit = { DesktopWindowVisibility.raise() },
    ): Boolean {
        if (dir == stateDir()) {
            try {
                migrateLegacyStateDir(dir)
            } catch (_: IllegalStateException) {
                return false
            }
        }
        val lockPath = dir.resolve(LOCK_FILE_NAME)
        val portPath = dir.resolve(PORT_FILE_NAME)
        return runCatching {
            Files.createDirectories(dir)
            val channel = FileChannel.open(
                lockPath,
                StandardOpenOption.CREATE,
                StandardOpenOption.WRITE,
            )
            val lock = try {
                channel.tryLock()
            } catch (_: Throwable) {
                null
            }
            if (lock == null) {
                runCatching { channel.close() }
                notifyExisting(portPath)
                return false
            }
            released.set(false)
            lockChannel = channel
            fileLock = lock
            startListener(portPath, onActivate)
            true
        }.getOrElse { error ->
            DesktopTrackLog.log("single-instance lock failed (${error.javaClass.simpleName}); continuing")
            true
        }
    }

    private fun notifyExisting(portPath: Path): Boolean {
        repeat(PORT_READ_RETRIES) { attempt ->
            val port = runCatching {
                if (Files.isRegularFile(portPath)) {
                    Files.readString(portPath).trim().toIntOrNull()
                } else {
                    null
                }
            }.getOrNull()
            if (port != null && port in 1..65535) {
                val sent = runCatching {
                    Socket().use { socket ->
                        socket.connect(InetSocketAddress(InetAddress.getLoopbackAddress(), port), CONNECT_TIMEOUT_MS)
                        socket.soTimeout = CONNECT_TIMEOUT_MS
                        PrintWriter(socket.getOutputStream(), true).println(COMMAND_SHOW)
                    }
                    true
                }.getOrDefault(false)
                if (sent) return true
            }
            if (attempt < PORT_READ_RETRIES - 1) {
                runCatching { Thread.sleep(PORT_READ_DELAY_MS) }
            }
        }
        return false
    }

    private fun startListener(portPath: Path, onActivate: () -> Unit) {
        val server = ServerSocket(0, 4, InetAddress.getLoopbackAddress())
        serverSocket = server
        runCatching { Files.writeString(portPath, server.localPort.toString()) }
        val thread = Thread({
            while (!released.get() && !server.isClosed) {
                val client = runCatching { server.accept() }.getOrNull() ?: break
                runCatching {
                    client.use { socket ->
                        socket.soTimeout = CONNECT_TIMEOUT_MS
                        val line = BufferedReader(InputStreamReader(socket.getInputStream())).readLine()
                        if (line?.trim() == COMMAND_SHOW) {
                            onActivate()
                        }
                    }
                }
            }
        }, "nexamusic-single-instance").apply {
            isDaemon = true
            start()
        }
        listenerThread = thread
    }

    /** Releases the lock and closes the activation socket (safe to call multiple times). */
    fun release() {
        if (!released.compareAndSet(false, true)) return
        runCatching { serverSocket?.close() }
        serverSocket = null
        listenerThread = null
        runCatching { fileLock?.release() }
        fileLock = null
        runCatching { lockChannel?.close() }
        lockChannel = null
    }
}
