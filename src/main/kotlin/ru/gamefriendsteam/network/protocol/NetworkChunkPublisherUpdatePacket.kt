package ru.gamefriendsteam.network.protocol

import org.cloudburstmc.math.vector.Vector3i
import org.cloudburstmc.protocol.bedrock.packet.NetworkChunkPublisherUpdatePacket as BedrockNetworkChunkPublisherUpdatePacket

class NetworkChunkPublisherUpdatePacket(
    private val chunkX: Int,
    private val chunkZ: Int,
    private val radiusInChunks: Int,
) : Packet {
    override fun toBedrock() = BedrockNetworkChunkPublisherUpdatePacket().also {
        it.position = Vector3i.from(chunkX shl 4, 0, chunkZ shl 4)
        it.radius = radiusInChunks shl 4
    }
}
