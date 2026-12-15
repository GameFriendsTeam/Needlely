package ru.gamefriendsteam

import org.cloudburstmc.math.vector.Vector3f
import org.cloudburstmc.protocol.bedrock.data.Ability
import org.cloudburstmc.protocol.bedrock.data.entity.EntityFlag
import org.cloudburstmc.protocol.bedrock.packet.MovePlayerPacket as BedrockMovePlayerPacket
import org.cloudburstmc.protocol.bedrock.packet.PlayStatusPacket as BedrockPlayStatusPacket
import ru.gamefriendsteam.blocks.Blocks
import ru.gamefriendsteam.level.generator.PlatformGenerator
import ru.gamefriendsteam.network.LocalPlayer
import ru.gamefriendsteam.network.protocol.LevelChunkPacket
import ru.gamefriendsteam.network.protocol.MovePlayerPacket
import ru.gamefriendsteam.network.protocol.NetworkChunkPublisherUpdatePacket
import ru.gamefriendsteam.network.protocol.PlayStatusPacket
import ru.gamefriendsteam.network.protocol.SetEntityDataPacket
import ru.gamefriendsteam.network.protocol.UpdateAbilitiesPacket
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProtocolPacketTest {
    @Test
    fun `player has gravity and collision`() {
        val metadata = SetEntityDataPacket.localPlayer().toBedrock().metadata
        assertTrue(metadata.getFlag(EntityFlag.HAS_GRAVITY))
        assertTrue(metadata.getFlag(EntityFlag.HAS_COLLISION))
    }

    @Test
    fun `flying ability follows the flight state`() {
        fun values(flying: Boolean) = UpdateAbilitiesPacket(flying).toBedrock().abilityLayers.single().abilityValues
        assertTrue(Ability.FLYING in values(true))
        assertFalse(Ability.FLYING in values(false))
        assertTrue(Ability.VERTICAL_FLY_SPEED in values(false))
    }

    @Test
    fun `play status is chosen by the protocol difference`() {
        assertEquals(BedrockPlayStatusPacket.Status.LOGIN_SUCCESS, PlayStatusPacket.loginSuccess().toBedrock().status)
        assertEquals(BedrockPlayStatusPacket.Status.PLAYER_SPAWN, PlayStatusPacket.playerSpawn().toBedrock().status)
        assertEquals(
            BedrockPlayStatusPacket.Status.LOGIN_FAILED_CLIENT_OLD,
            PlayStatusPacket.unsupportedProtocol(1000, 2225).toBedrock().status,
        )
        assertEquals(
            BedrockPlayStatusPacket.Status.LOGIN_FAILED_SERVER_OLD,
            PlayStatusPacket.unsupportedProtocol(3000, 2225).toBedrock().status,
        )
    }

    @Test
    fun `level chunk carries the serialized chunk`() {
        val chunk = PlatformGenerator().generate(-1, -1)
        val packet = LevelChunkPacket(chunk, biomeId = 1).toBedrock()
        assertEquals(-1, packet.chunkX)
        assertEquals(-1, packet.chunkZ)
        assertEquals(chunk.sectionsToSend, packet.subChunksLength)
        val blocks = readBlocks(packet.data.duplicate(), packet.subChunksLength, Blocks.AIR.networkId)
        assertEquals(100, blocks.size)
    }

    @Test
    fun `chunk publisher position is given in blocks`() {
        val packet = NetworkChunkPublisherUpdatePacket(chunkX = 2, chunkZ = -3, radiusInChunks = 4).toBedrock()
        assertEquals(32, packet.position.x)
        assertEquals(-48, packet.position.z)
        assertEquals(64, packet.radius)
    }

    @Test
    fun `teleport puts the player on the platform`() {
        val packet = MovePlayerPacket.teleportToSpawn(Vector3f.ZERO, tick = 7).toBedrock()
        assertEquals(BedrockMovePlayerPacket.Mode.TELEPORT, packet.mode)
        assertEquals(LocalPlayer.spawnPosition, packet.position)
        assertEquals(7, packet.tick)
    }
}
