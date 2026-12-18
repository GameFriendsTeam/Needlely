package ru.gamefriendsteam.network

import org.cloudburstmc.protocol.bedrock.BedrockServerSession
import ru.gamefriendsteam.level.Level
import ru.gamefriendsteam.network.protocol.ChunkRadiusUpdatedPacket
import ru.gamefriendsteam.network.protocol.LevelChunkPacket
import ru.gamefriendsteam.network.protocol.NetworkChunkPublisherUpdatePacket
import ru.gamefriendsteam.network.protocol.send
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.floor

class PlayerChunks(
    private val session: BedrockServerSession,
    private val level: Level,
    private val biomeId: Int,
    private val maxViewDistance: Int,
) {
    private var viewDistance = 0
    private var center: Pair<Int, Int> = 0 to 0
    private val sent = ConcurrentHashMap.newKeySet<Pair<Int, Int>>()

    fun isLoaded(chunkX: Int, chunkZ: Int): Boolean = (chunkX to chunkZ) in sent

    fun setViewDistance(requested: Int) {
        viewDistance = requested.coerceIn(1, maxViewDistance)
        session.send(ChunkRadiusUpdatedPacket(viewDistance))
    }

    fun sendAroundCenter() = sendAround(center.first, center.second)

    fun moveTo(blockX: Float, blockZ: Float) {
        val chunk = floor(blockX).toInt() shr 4 to (floor(blockZ).toInt() shr 4)
        if (chunk != center) sendAround(chunk.first, chunk.second)
    }

    private fun sendAround(chunkX: Int, chunkZ: Int) {
        center = chunkX to chunkZ
        session.send(NetworkChunkPublisherUpdatePacket(chunkX, chunkZ, viewDistance))
        val wanted = HashSet<Pair<Int, Int>>()
        for (dx in -viewDistance..viewDistance) {
            for (dz in -viewDistance..viewDistance) {
                wanted += (chunkX + dx) to (chunkZ + dz)
            }
        }
        sent.retainAll(wanted)
        for ((x, z) in wanted) {
            if (sent.add(x to z)) sendChunk(x, z)
        }
    }

    private fun sendChunk(x: Int, z: Int) {
        session.send(LevelChunkPacket(level.chunk(x, z), biomeId))
    }
}
