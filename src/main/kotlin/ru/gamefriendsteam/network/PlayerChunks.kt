package ru.gamefriendsteam.network

import org.cloudburstmc.math.vector.Vector3i
import org.cloudburstmc.protocol.bedrock.BedrockServerSession
import org.cloudburstmc.protocol.bedrock.packet.ChunkRadiusUpdatedPacket
import org.cloudburstmc.protocol.bedrock.packet.LevelChunkPacket
import org.cloudburstmc.protocol.bedrock.packet.NetworkChunkPublisherUpdatePacket
import ru.gamefriendsteam.level.generator.PlatformGenerator
import kotlin.math.floor

class PlayerChunks(
    private val session: BedrockServerSession,
    private val generator: PlatformGenerator,
    private val biomeId: Int,
    private val maxViewDistance: Int,
) {
    private var viewDistance = 0
    private var center: Pair<Int, Int> = 0 to 0
    private val sent = HashSet<Pair<Int, Int>>()

    fun setViewDistance(requested: Int) {
        viewDistance = requested.coerceIn(1, maxViewDistance)
        session.sendPacket(ChunkRadiusUpdatedPacket().apply { radius = viewDistance })
    }

    fun sendAroundCenter() = sendAround(center.first, center.second)

    fun moveTo(blockX: Float, blockZ: Float) {
        val chunk = floor(blockX).toInt() shr 4 to (floor(blockZ).toInt() shr 4)
        if (chunk != center) sendAround(chunk.first, chunk.second)
    }

    private fun sendAround(chunkX: Int, chunkZ: Int) {
        center = chunkX to chunkZ
        session.sendPacket(NetworkChunkPublisherUpdatePacket().apply {
            position = Vector3i.from(chunkX shl 4, 0, chunkZ shl 4)
            radius = viewDistance shl 4
        })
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
        val chunk = generator.generate(x, z)
        session.sendPacket(LevelChunkPacket().apply {
            chunkX = x
            chunkZ = z
            dimension = 0
            subChunksLength = chunk.sectionsToSend
            data = chunk.serialize(biomeId)
        })
    }
}
