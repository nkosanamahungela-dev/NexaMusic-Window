package com.nexamusic.desktop

import nexamusic.desktopapp.generated.resources.Res
import nexamusic.desktopapp.generated.resources.app_icon
import nexamusic.desktopapp.generated.resources.app_icon_mint_n
import java.util.prefs.Preferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.DrawableResource

/** The two official NexaMusic desktop icon choices. */
internal enum class DesktopAppIcon(
    val resource: DrawableResource,
    val assetPath: String,
    val labelKey: String,
    val defaultLabel: String,
) {
    MUSIC_NOTE(Res.drawable.app_icon, "drawable/app_icon.png", "d_app_icon_music_note", "Music Note"),
    MINT_N(Res.drawable.app_icon_mint_n, "drawable/app_icon_mint_n.png", "d_app_icon_mint_n", "Mint N");

    val slug: String
        get() = name.lowercase().replace('_', '-')

    companion object {
        val available: List<DesktopAppIcon> = entries.toList()
    }
}

internal object DesktopAppIconSettings {
    internal const val KEY = "desktop_app_icon"
    private val persistence = DesktopPersistence()
    private val _selected = MutableStateFlow(read(persistence.preferences))
    val selected: StateFlow<DesktopAppIcon> = _selected

    fun select(icon: DesktopAppIcon) {
        if (icon !in DesktopAppIcon.available || _selected.value == icon) return
        persistence.saveString(KEY, icon.name)
        _selected.value = icon
    }

    internal fun read(preferences: Preferences): DesktopAppIcon =
        DesktopAppIcon.available.firstOrNull {
            it.name == DesktopPreferenceChunks.read(preferences, KEY)
        } ?: DesktopAppIcon.MUSIC_NOTE
}
