package ru.gamefriendsteam.network.protocol

import ru.gamefriendsteam.level.Chunk
import org.cloudburstmc.protocol.bedrock.packet.LevelChunkPacket as BedrockLevelChunkPacket

class LevelChunkPacket(private val chunk: Chunk, private val biomeId: Int) : Packet {
    override fun toBedrock(): BedrockLevelChunkPacket {
        val serialized = chunk.serialize(biomeId)
        return BedrockLevelChunkPacket().also {
            it.chunkX = chunk.x
            it.chunkZ = chunk.z
            it.dimension = 0
            it.subChunksLength = serialized.subChunkCount
            it.data = serialized.data
        }
    }
}
