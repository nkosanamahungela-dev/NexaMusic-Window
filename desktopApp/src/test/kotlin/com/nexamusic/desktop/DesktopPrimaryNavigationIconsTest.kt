package com.nexamusic.desktop

import com.nexamusic.music.ui.icons.NexaMusicIcons
import kotlin.test.Test
import kotlin.test.assertNotSame
import kotlin.test.assertSame

class DesktopPrimaryNavigationIconsTest {
    @Test
    fun `all primary desktop destinations share exact mobile tab vectors`() {
        assertSame(NexaMusicIcons.Home, DesktopPrimaryNavigationIcons.Home)
        assertSame(NexaMusicIcons.TabExplore, DesktopPrimaryNavigationIcons.New)
        assertSame(NexaMusicIcons.TabSearch, DesktopPrimaryNavigationIcons.Search)
        assertSame(NexaMusicIcons.TabRadio, DesktopPrimaryNavigationIcons.Radio)
        assertSame(NexaMusicIcons.TabLibrary, DesktopPrimaryNavigationIcons.Library)
    }

    @Test
    fun `search and library do not regress to the older stroked icons`() {
        assertNotSame(NexaMusicIcons.Search, DesktopPrimaryNavigationIcons.Search)
        assertNotSame(NexaMusicIcons.Library, DesktopPrimaryNavigationIcons.Library)
    }
}
