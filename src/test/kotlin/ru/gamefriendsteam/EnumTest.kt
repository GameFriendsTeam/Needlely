package ru.gamefriendsteam

import ru.gamefriendsteam.entity.GameMode
import ru.gamefriendsteam.math.BlockFace
import ru.gamefriendsteam.network.ItemUseAction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EnumTest {
    @Test
    fun `block faces follow the protocol numbering`() {
        assertEquals(listOf(0, 1, 2, 3, 4, 5), BlockFace.entries.map { it.id })
        assertEquals(BlockFace.UP, BlockFace.fromId(1))
        assertEquals(BlockFace.EAST, BlockFace.fromId(5))
        assertNull(BlockFace.fromId(6))
        assertNull(BlockFace.fromId(-1))
    }

    @Test
    fun `opposite faces have opposite offsets`() {
        fun offset(face: BlockFace) = Triple(face.offsetX, face.offsetY, face.offsetZ)
        assertEquals(Triple(0, 1, 0), offset(BlockFace.UP))
        assertEquals(Triple(0, -1, 0), offset(BlockFace.DOWN))
        assertEquals(Triple(0, 0, -1), offset(BlockFace.NORTH))
        assertEquals(Triple(-1, 0, 0), offset(BlockFace.WEST))
        assertTrue(BlockFace.entries.all { it.offsetX + it.offsetY + it.offsetZ in listOf(-1, 1) })
    }

    @Test
    fun `item use actions follow the protocol numbering`() {
        assertEquals(ItemUseAction.CLICK_BLOCK, ItemUseAction.fromId(0))
        assertEquals(ItemUseAction.CLICK_AIR, ItemUseAction.fromId(1))
        assertEquals(ItemUseAction.BREAK_BLOCK, ItemUseAction.fromId(2))
        assertNull(ItemUseAction.fromId(3))
    }

    @Test
    fun `game modes describe what the player may do`() {
        assertTrue(GameMode.CREATIVE.canBuild && GameMode.CREATIVE.instantBreak && GameMode.CREATIVE.infiniteItems)
        assertTrue(GameMode.SURVIVAL.canBuild)
        assertFalse(GameMode.SURVIVAL.instantBreak || GameMode.SURVIVAL.infiniteItems)
        assertFalse(GameMode.ADVENTURE.canBuild)
        assertFalse(GameMode.SPECTATOR.canBuild)
    }
}
