package com.nexamusic.music.ui.screens

import androidx.compose.ui.unit.dp
import com.nexamusic.music.data.YtMusicRepository
import com.nexamusic.music.ui.components.SHELF_CARD_WIDTH
import kotlin.test.Test
import kotlin.test.assertEquals

class LibraryShelfCardWidthTest {
    private val playlists = YtMusicRepository.PLAYLISTS_SHELF

    @Test
    fun `only desktop Library Playlists thumbnails are compact`() {
        assertEquals(112.dp, libraryShelfCardWidth(playlists, desktop = true))
    }

    @Test
    fun `Android and other Library shelves retain their original widths`() {
        assertEquals(SHELF_CARD_WIDTH, libraryShelfCardWidth(playlists, desktop = false))
        assertEquals(SHELF_CARD_WIDTH, libraryShelfCardWidth("Albums", desktop = true))
        assertEquals(SHELF_CARD_WIDTH, libraryShelfCardWidth("Artists", desktop = false))
    }
}
