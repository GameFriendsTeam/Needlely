package ru.gamefriendsteam

import org.cloudburstmc.math.vector.Vector3f
import org.cloudburstmc.protocol.bedrock.data.GameType
import ru.gamefriendsteam.blocks.Blocks
import ru.gamefriendsteam.entity.Entity
import ru.gamefriendsteam.entity.GameMode
import ru.gamefriendsteam.entity.Player
import ru.gamefriendsteam.inventory.PlayerInventory
import ru.gamefriendsteam.item.ItemStack
import ru.gamefriendsteam.level.Level
import ru.gamefriendsteam.level.generator.PlatformGenerator
import ru.gamefriendsteam.math.BlockFace
import ru.gamefriendsteam.network.LocalPlayer
import ru.gamefriendsteam.network.protocol.StartGamePacket
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class PlayerTest {
    private val blocks = TestData.registries.blocks
    private val level = Level(PlatformGenerator(), blocks)
    private val player = Player(LocalPlayer.ID, level, blocks, PlayerInventory.starter(blocks))
        .also { it.moveToEye(LocalPlayer.spawnPosition) }

    @Test
    fun `a player is an entity with a body`() {
        val entity: Entity = player
        assertEquals(LocalPlayer.ID, entity.id)
        assertEquals(0.6f, entity.width)
        assertEquals(1.8f, entity.height)
        assertEquals(1.62f, entity.eyeHeight)
    }

    @Test
    fun `the eye position is above the feet`() {
        player.moveToEye(Vector3f.from(2f, 10.62f, -3f))
        assertEquals(Vector3f.from(2f, 9f, -3f), player.position)
        assertEquals(Vector3f.from(2f, 10.62f, -3f), player.eyePosition)
    }

    @Test
    fun `the player spawns on top of the platform`() {
        assertEquals(1f, player.position.y, 1e-5f)
    }

    @Test
    fun `the body occupies the expected space`() {
        assertTrue(player.collidesWith(0, 1, 0))
        assertTrue(player.collidesWith(0, 2, 0))
        assertFalse(player.collidesWith(0, 0, 0))
        assertFalse(player.collidesWith(0, 3, 0))
        assertFalse(player.collidesWith(1, 1, 0))
    }

    @Test
    fun `distance is measured from the eyes to the block center`() {
        player.moveToEye(Vector3f.from(0.5f, 2.5f, 0.5f))
        assertEquals(4.0, player.distanceSquaredTo(0, 0, 0), 1e-9)
        assertEquals(0.0, player.distanceSquaredTo(0, 2, 0), 1e-9)
    }

    @Test
    fun `players start in creative mode`() {
        assertEquals(GameMode.CREATIVE, player.gameMode)
    }

    @Test
    fun `every game mode has its own network type`() {
        assertEquals(GameMode.entries.size, GameMode.entries.map { it.bedrockType }.toSet().size)
        assertEquals(GameType.SURVIVAL, GameMode.SURVIVAL.bedrockType)
    }

    @Test
    fun `the game mode is sent to the client`() {
        val packet = StartGamePacket(ServerConfig(), GameMode.SURVIVAL).toBedrock()
        assertEquals(GameType.SURVIVAL, packet.playerGameType)
        assertEquals(GameType.SURVIVAL, packet.levelGameType)
    }

    @Test
    fun `a block can be broken`() {
        assertTrue(player.breakBlock(3, 0, 0))
        assertSame(Blocks.AIR, level.getBlock(3, 0, 0))
    }

    @Test
    fun `air cannot be broken`() {
        assertFalse(player.breakBlock(3, 5, 0))
    }

    @Test
    fun `blocks out of reach cannot be broken`() {
        player.moveToEye(Vector3f.from(100f, 2.62f, 0.5f))
        assertFalse(player.breakBlock(0, 0, 0))
        assertSame(Blocks.GRASS_BLOCK, level.getBlock(0, 0, 0))
    }

    @Test
    fun `only game modes with instant break can break blocks`() {
        player.gameMode = GameMode.SURVIVAL
        assertFalse(player.breakBlock(3, 0, 0))
        player.gameMode = GameMode.ADVENTURE
        assertFalse(player.breakBlock(3, 0, 0))
        assertSame(Blocks.GRASS_BLOCK, level.getBlock(3, 0, 0))
    }

    @Test
    fun `a block is placed against the clicked face`() {
        val placed = player.placeBlock(3, 0, 0, BlockFace.UP, hotbarSlot = 0)
        assertNotNull(placed)
        assertEquals(listOf(3, 1, 0), listOf(placed.x, placed.y, placed.z))
        assertSame(Blocks.GRASS_BLOCK, level.getBlock(3, 1, 0))
    }

    @Test
    fun `creative placing does not consume the item`() {
        player.placeBlock(3, 0, 0, BlockFace.UP, hotbarSlot = 0)
        assertEquals(ItemStack.MAX_COUNT, player.inventory[0]?.count)
    }

    @Test
    fun `survival placing consumes the item`() {
        player.gameMode = GameMode.SURVIVAL
        player.inventory[0] = ItemStack("minecraft:grass_block", 2)
        assertNotNull(player.placeBlock(3, 0, 0, BlockFace.UP, hotbarSlot = 0))
        assertEquals(1, player.inventory[0]?.count)
        assertNotNull(player.placeBlock(4, 0, 0, BlockFace.UP, hotbarSlot = 0))
        assertNull(player.inventory[0])
        assertNull(player.placeBlock(5, 0, 0, BlockFace.UP, hotbarSlot = 0))
    }

    @Test
    fun `adventure players cannot place blocks`() {
        player.gameMode = GameMode.ADVENTURE
        assertNull(player.placeBlock(3, 0, 0, BlockFace.UP, hotbarSlot = 0))
        assertSame(Blocks.AIR, level.getBlock(3, 1, 0))
    }

    @Test
    fun `placing selects the used hotbar slot`() {
        player.inventory[2] = ItemStack("minecraft:grass_block")
        player.placeBlock(3, 0, 0, BlockFace.UP, hotbarSlot = 2)
        assertEquals(2, player.inventory.heldSlot)
    }

    @Test
    fun `a block cannot be placed inside the player`() {
        assertNull(player.placeBlock(0, 0, 0, BlockFace.UP, hotbarSlot = 0))
        assertSame(Blocks.AIR, level.getBlock(0, 1, 0))
    }

    @Test
    fun `an empty hand places nothing`() {
        assertNull(player.placeBlock(3, 0, 0, BlockFace.UP, hotbarSlot = 1))
    }

    @Test
    fun `clicking air places nothing`() {
        assertNull(player.placeBlock(3, 5, 0, BlockFace.UP, hotbarSlot = 0))
    }

    @Test
    fun `an occupied position is not replaced`() {
        assertNull(player.placeBlock(3, 0, 0, BlockFace.WEST, hotbarSlot = 0))
    }

    @Test
    fun `an invalid slot places nothing`() {
        assertNull(player.placeBlock(3, 0, 0, BlockFace.UP, hotbarSlot = 9))
    }

    @Test
    fun `blocks cannot be placed above the world`() {
        level.setBlock(3, 319, 0, Blocks.GRASS_BLOCK)
        player.moveToEye(Vector3f.from(3.5f, 320f, 0.5f))
        assertNull(player.placeBlock(3, 319, 0, BlockFace.UP, hotbarSlot = 0))
    }

    @Test
    fun `blocks out of reach cannot be placed`() {
        level.setBlock(30, 0, 0, Blocks.GRASS_BLOCK)
        assertNull(player.placeBlock(30, 0, 0, BlockFace.UP, hotbarSlot = 0))
    }
}
