package com.nexamusic.desktop

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import java.nio.file.Files
import java.util.UUID
import java.util.prefs.Preferences
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class DesktopAppIconTest {
    @Test fun pickerContainsOnlyTheTwoNexaMusicIconsAndPersistsSelection() =
        runDesktopComposeUiTest(width = 480, height = 300) {
            val previous = DesktopAppIconSettings.selected.value
            try {
                DesktopAppIconSettings.select(DesktopAppIcon.MUSIC_NOTE)
                setContent { MaterialTheme { DesktopAppIconPicker() } }
                onNodeWithTag("app-icon-music-note").assertIsSelected()
                onNodeWithTag("app-icon-mint-n").performClick().assertIsSelected()
                runOnIdle {
                    assertEquals(DesktopAppIcon.MINT_N, DesktopAppIconSettings.read(DesktopPersistence().preferences))
                    assertEquals(listOf(DesktopAppIcon.MUSIC_NOTE, DesktopAppIcon.MINT_N), DesktopAppIcon.available)
                }
            } finally {
                DesktopAppIconSettings.select(previous)
            }
        }

    @Test fun missingOrLegacyPreferenceDefaultsToMusicNote() {
        val preferences = Preferences.userRoot().node("com.nexamusic.desktop.test.icons-test")
        try {
            assertEquals(DesktopAppIcon.MUSIC_NOTE, DesktopAppIconSettings.read(preferences))
            preferences.put(DesktopAppIconSettings.KEY, "DARK")
            assertEquals(DesktopAppIcon.MUSIC_NOTE, DesktopAppIconSettings.read(preferences))
        } finally {
            preferences.removeNode()
        }
    }

    @Test fun bothIconsRenderAtEveryWindowsSizeAndEncodeAsMultiSizeIco() = runBlocking {
        val tempDir = Files.createTempDirectory("nexamusic-ico-test").toFile()
        try {
            for (icon in DesktopAppIcon.available) {
                val images = DesktopWindowIcon.renderAll(icon)
                assertEquals(DesktopWindowIcon.WINDOW_SIZES.size, images.size, icon.name)
                assertTrue(images.all { it.width == it.height && it.width in DesktopWindowIcon.WINDOW_SIZES })
                val ico = assertNotNull(DesktopWindowIcon.ensureVariantIco(icon, images, tempDir))
                val header = java.nio.ByteBuffer.wrap(ico.readBytes()).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                assertEquals(0.toShort(), header.short)
                assertEquals(1.toShort(), header.short)
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
