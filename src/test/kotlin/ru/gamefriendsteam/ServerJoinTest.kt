package ru.gamefriendsteam

import org.cloudburstmc.protocol.bedrock.data.inventory.itemstack.request.ItemStackRequest
import org.cloudburstmc.protocol.bedrock.data.inventory.itemstack.response.ItemStackResponseStatus
import org.cloudburstmc.protocol.bedrock.packet.InventoryContentPacket
import org.cloudburstmc.protocol.bedrock.packet.ItemStackRequestPacket
import org.cloudburstmc.protocol.bedrock.packet.ItemStackResponsePacket
import org.cloudburstmc.protocol.bedrock.packet.PlayerHotbarPacket
import org.cloudburstmc.protocol.bedrock.data.auth.AuthType
import org.cloudburstmc.protocol.bedrock.data.auth.CertificateChainPayload
import ru.gamefriendsteam.blocks.Blocks
import ru.gamefriendsteam.inventory.PlayerInventory
import ru.gamefriendsteam.network.Authenticator
import ru.gamefriendsteam.network.LoginRejected
import ru.gamefriendsteam.support.GameClient
import ru.gamefriendsteam.support.TestServer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ServerJoinTest {
    @Test
    fun `player joins and receives the platform`() {
        TestServer().use { server ->
            GameClient(server.port).use { client ->
                assertEquals("spawned", client.connect())
                assertEquals(441, client.blocks.size)
                assertTrue(client.blocks.all { (pos, id) -> pos.second == 0 && id == Blocks.GRASS_BLOCK.networkId })
            }
        }
    }

    @Test
    fun `unsigned login is rejected in online mode`() {
        val payload = CertificateChainPayload(listOf("a.b.c"), AuthType.SELF_SIGNED)
        assertFailsWith<LoginRejected> { Authenticator.authenticate(payload, "", onlineMode = true) }
    }

    @Test
    fun `outdated client is rejected`() {
        TestServer().use { server ->
            GameClient(server.port, protocol = 1000).use { client ->
                val outcome = client.connect()
                assertTrue(outcome != "spawned", outcome)
            }
        }
    }

    @Test
    fun `player receives the inventory and the selected slot after joining`() {
        TestServer().use { server ->
            GameClient(server.port).use { client ->
                client.connect()
                val inventory = client.await(InventoryContentPacket::class.java)
                assertEquals(PlayerInventory.SIZE, inventory.contents.size)
                assertEquals("minecraft:grass_block", inventory.contents[0].definition.identifier)
                assertEquals(Blocks.GRASS_BLOCK.networkId, inventory.contents[0].blockDefinition!!.runtimeId)
                assertTrue(inventory.contents[0].netId > 0)
                assertEquals(0, client.await(PlayerHotbarPacket::class.java).selectedHotbarSlot)
            }
        }
    }

    @Test
    fun `item stack requests are rejected`() {
        TestServer().use { server ->
            GameClient(server.port).use { client ->
                client.connect()
                client.await(InventoryContentPacket::class.java)
                client.send(ItemStackRequestPacket().apply { requests.add(ItemStackRequest(5, arrayOf(), arrayOf())) })
                val response = client.await(ItemStackResponsePacket::class.java)
                assertEquals(5, response.entries.single().requestId)
                assertEquals(ItemStackResponseStatus.ERROR, response.entries.single().result)
            }
        }
    }
}
