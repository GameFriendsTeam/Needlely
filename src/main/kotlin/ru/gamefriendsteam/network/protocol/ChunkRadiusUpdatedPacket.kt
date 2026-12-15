package ru.gamefriendsteam.network.protocol

import org.cloudburstmc.protocol.bedrock.packet.ChunkRadiusUpdatedPacket as BedrockChunkRadiusUpdatedPacket

class ChunkRadiusUpdatedPacket(private val radius: Int) : Packet {
    override fun toBedrock() = BedrockChunkRadiusUpdatedPacket().also { it.radius = radius }
}
