package ru.gamefriendsteam

import io.netty.buffer.Unpooled
import org.cloudburstmc.protocol.bedrock.codec.v2225.Bedrock_v2225
import org.cloudburstmc.protocol.bedrock.data.EncodingSettings
import org.cloudburstmc.protocol.bedrock.data.definitions.ItemDefinition
import org.cloudburstmc.protocol.common.SimpleDefinitionRegistry
import ru.gamefriendsteam.entity.GameMode
import ru.gamefriendsteam.network.JoinSequence
import kotlin.test.Test
import kotlin.test.assertEquals

class PacketEncodingTest {
    @Test
    fun `all join packets encode and decode without leftovers`() {
        val codec = Bedrock_v2225.CODEC
        val helper = codec.createHelper()
        helper.encodingSettings = EncodingSettings.CLIENT
        helper.blockDefinitions = TestData.registries.blockPalette.definitionRegistry()
        helper.itemDefinitions = SimpleDefinitionRegistry.builder<ItemDefinition>()
            .addAll(TestData.registries.items.definitions)
            .build()

        for (ours in JoinSequence.packets(ServerConfig(), TestData.registries, GameMode.CREATIVE)) {
            val packet = ours.toBedrock()
            val buffer = Unpooled.buffer()
            codec.tryEncode(helper, buffer, packet)
            val id = codec.getPacketDefinition(packet.javaClass).id
            val decoded = codec.tryDecode(helper, buffer, id)
            assertEquals(packet.javaClass, decoded.javaClass)
            assertEquals(0, buffer.readableBytes(), "leftover bytes after ${packet.javaClass.simpleName}")
            buffer.release()
        }
    }

    @Test
    fun `structure data and voxel shapes are sent before start game`() {
        val order = JoinSequence.packets(ServerConfig(), TestData.registries, GameMode.CREATIVE).map { it.toBedrock().javaClass.simpleName }
        assertEquals(
            listOf("JigsawStructureDataPacket", "VoxelShapesPacket", "StartGamePacket"),
            order.take(3),
        )
    }
}
