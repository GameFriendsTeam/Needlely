package ru.gamefriendsteam

import org.cloudburstmc.math.vector.Vector3f
import org.cloudburstmc.protocol.bedrock.data.GameType
import ru.gamefriendsteam.entity.Entity
import ru.gamefriendsteam.entity.GameMode
import ru.gamefriendsteam.entity.Player
import ru.gamefriendsteam.inventory.PlayerInventory
import ru.gamefriendsteam.level.Level
import ru.gamefriendsteam.level.generator.PlatformGenerator
import ru.gamefriendsteam.network.LocalPlayer
import ru.gamefriendsteam.network.protocol.StartGamePacket
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlayerTest {
    private val level = Level(PlatformGenerator(), TestData.registries.blocks)
    private val player = Player(LocalPlayer.ID, level, PlayerInventory()).also { it.moveToEye(LocalPlayer.spawnPosition) }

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
}
