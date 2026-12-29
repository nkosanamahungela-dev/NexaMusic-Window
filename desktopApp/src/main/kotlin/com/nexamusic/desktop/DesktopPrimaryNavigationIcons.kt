package com.nexamusic.desktop

import androidx.compose.ui.graphics.vector.ImageVector
import com.nexamusic.music.ui.icons.NexaMusicIcons

/**
 * One mapping for desktop's sidebar and compact navigation, using the exact vectors drawn by
 * NexaMusic mobile's bottom tabs. "New" is the desktop name for the mobile Explore destination.
 *
 * Keep legacy NexaMusicIcons.Search/Library for non-tab UI; these tab glyphs are intentionally
 * the filled/cupertino variants, not the older stroked icons.
 */
internal object DesktopPrimaryNavigationIcons {
    val Home: ImageVector get() = NexaMusicIcons.Home
    val New: ImageVector get() = NexaMusicIcons.TabExplore
    val Search: ImageVector get() = NexaMusicIcons.TabSearch
    val Radio: ImageVector get() = NexaMusicIcons.TabRadio
    val Library: ImageVector get() = NexaMusicIcons.TabLibrary
}
