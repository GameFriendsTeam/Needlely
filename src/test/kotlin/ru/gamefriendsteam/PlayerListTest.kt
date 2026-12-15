package ru.gamefriendsteam

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlayerListTest {
    @Test
    fun `players are limited by capacity`() {
        val players = PlayerList(2)
        assertTrue(players.tryAdd())
        assertTrue(players.tryAdd())
        assertFalse(players.tryAdd())
        assertEquals(2, players.size)
    }

    @Test
    fun `a slot is freed when a player leaves`() {
        val players = PlayerList(1)
        assertTrue(players.tryAdd())
        players.remove()
        assertEquals(0, players.size)
        assertTrue(players.tryAdd())
    }
}
