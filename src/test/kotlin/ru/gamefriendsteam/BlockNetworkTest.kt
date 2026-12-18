package ru.gamefriendsteam

import org.cloudburstmc.math.vector.Vector3f
import org.cloudburstmc.protocol.bedrock.data.LevelEvent
import org.cloudburstmc.protocol.bedrock.data.PlayerActionType
import org.cloudburstmc.protocol.bedrock.packet.InventoryContentPacket
import org.cloudburstmc.protocol.bedrock.packet.LevelEventPacket
import org.cloudburstmc.protocol.bedrock.packet.UpdateBlockPacket
import ru.gamefriendsteam.blocks.Blocks
import ru.gamefriendsteam.support.GameClient
import ru.gamefriendsteam.support.TestServer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class BlockNetworkTest {
    private val grass = Blocks.GRASS_BLOCK.networkId
    private val air = Blocks.AIR.networkId

    private fun at(x: Int, y: Int, z: Int): (UpdateBlockPacket) -> Boolean =
        { it.blockPosition.x == x && it.blockPosition.y == y && it.blockPosition.z == z }

    private fun GameClient.joined(): GameClient {
        assertEquals("spawned", connect())
        await(InventoryContentPacket::class.java)
        return this
    }

    @Test
    fun `a placed block is confirmed to the player`() {
        TestServer().use { server ->
            GameClient(server.port).use { client ->
                client.joined().placeBlock(3, 0, 0, face = 1)
                val update = client.await(UpdateBlockPacket::class.java, test = at(3, 1, 0))
                assertEquals(grass, update.definition.runtimeId)
                assertSame(Blocks.GRASS_BLOCK, server.server.level.getBlock(3, 1, 0))
            }
        }
    }

    @Test
    fun `the inventory is resent after using an item`() {
        TestServer().use { server ->
            GameClient(server.port).use { client ->
                client.joined().placeBlock(3, 0, 0, face = 1)
                client.await(UpdateBlockPacket::class.java, test = at(3, 1, 0))
                val before = client.all(InventoryContentPacket::class.java).size
                client.placeBlock(4, 0, 0, face = 1)
                client.await(UpdateBlockPacket::class.java, test = at(4, 1, 0))
                while (client.all(InventoryContentPacket::class.java).size <= before) Thread.sleep(20)
            }
        }
    }

    @Test
    fun `a rejected placement is reverted`() {
        TestServer().use { server ->
            GameClient(server.port).use { client ->
                client.joined().placeBlock(0, 0, 0, face = 1)
                val update = client.await(UpdateBlockPacket::class.java, test = at(0, 1, 0))
                assertEquals(air, update.definition.runtimeId)
                assertSame(Blocks.AIR, server.server.level.getBlock(0, 1, 0))
            }
        }
    }

    @Test
    fun `a predicted break removes the block and shows particles`() {
        TestServer().use { server ->
            GameClient(server.port).use { client ->
                client.joined().sendBlockAction(PlayerActionType.BLOCK_PREDICT_DESTROY, 3, 0, 0)
                val update = client.await(UpdateBlockPacket::class.java, test = at(3, 0, 0))
                assertEquals(air, update.definition.runtimeId)
                val event = client.await(LevelEventPacket::class.java)
                assertEquals(LevelEvent.PARTICLE_DESTROY_BLOCK, event.type)
                assertEquals(grass, event.data)
                assertSame(Blocks.AIR, server.server.level.getBlock(3, 0, 0))
            }
        }
    }

    @Test
    fun `a break started and stopped removes the block`() {
        TestServer().use { server ->
            GameClient(server.port).use { client ->
                client.joined().sendBlockAction(PlayerActionType.START_BREAK, 4, 0, 0)
                client.sendBlockAction(PlayerActionType.STOP_BREAK, 4, 0, 0)
                client.await(UpdateBlockPacket::class.java, test = at(4, 0, 0))
                assertSame(Blocks.AIR, server.server.level.getBlock(4, 0, 0))
            }
        }
    }

    @Test
    fun `an out of reach break is reverted`() {
        TestServer().use { server ->
            GameClient(server.port).use { client ->
                client.joined()
                client.sendMove(Vector3f.from(500.5f, 2.62f, 0.5f))
                client.sendBlockAction(PlayerActionType.BLOCK_PREDICT_DESTROY, 3, 0, 0)
                val update = client.await(UpdateBlockPacket::class.java, test = at(3, 0, 0))
                assertEquals(grass, update.definition.runtimeId)
                assertSame(Blocks.GRASS_BLOCK, server.server.level.getBlock(3, 0, 0))
            }
        }
    }

    @Test
    fun `other players see the changes`() {
        TestServer().use { server ->
            GameClient(server.port).use { builder ->
                GameClient(server.port).use { watcher ->
                    builder.joined()
                    watcher.joined()
                    builder.placeBlock(3, 0, 0, face = 1)
                    watcher.await(UpdateBlockPacket::class.java, test = at(3, 1, 0))
                    assertEquals(grass, watcher.blockAt(3, 1, 0))

                    builder.sendBlockAction(PlayerActionType.BLOCK_PREDICT_DESTROY, 3, 1, 0)
                    watcher.await(UpdateBlockPacket::class.java) { at(3, 1, 0)(it) && it.definition.runtimeId == air }
                    assertEquals(air, watcher.blockAt(3, 1, 0))
                }
            }
        }
    }

    @Test
    fun `a player joining later receives the changed world`() {
        TestServer().use { server ->
            GameClient(server.port).use { builder ->
                builder.joined().placeBlock(3, 0, 0, face = 1)
                builder.await(UpdateBlockPacket::class.java, test = at(3, 1, 0))
            }
            GameClient(server.port).use { late ->
                late.joined()
                assertEquals(grass, late.blockAt(3, 1, 0))
            }
        }
    }
}
