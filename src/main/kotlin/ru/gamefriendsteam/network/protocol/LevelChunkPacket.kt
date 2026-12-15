package ru.gamefriendsteam.network.protocol

import ru.gamefriendsteam.level.Chunk
import org.cloudburstmc.protocol.bedrock.packet.LevelChunkPacket as BedrockLevelChunkPacket

class LevelChunkPacket(private val chunk: Chunk, private val biomeId: Int) : Packet {
    override fun toBedrock() = BedrockLevelChunkPacket().also {
        it.chunkX = chunk.x
        it.chunkZ = chunk.z
        it.dimension = 0
        it.subChunksLength = chunk.sectionsToSend
        it.data = chunk.serialize(biomeId)
    }
}
