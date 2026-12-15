package ru.gamefriendsteam.network.protocol

import org.cloudburstmc.protocol.bedrock.packet.VoxelShapesPacket as BedrockVoxelShapesPacket

object VoxelShapesPacket : Packet {
    override fun toBedrock() = BedrockVoxelShapesPacket().also {
        it.shapes = emptyList()
        it.nameMap = emptyMap()
    }
}
