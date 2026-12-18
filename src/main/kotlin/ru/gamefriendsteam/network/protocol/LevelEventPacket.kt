package ru.gamefriendsteam.network.protocol

import org.cloudburstmc.math.vector.Vector3f
import org.cloudburstmc.protocol.bedrock.data.LevelEvent
import org.cloudburstmc.protocol.bedrock.data.LevelEventType
import ru.gamefriendsteam.blocks.Block
import org.cloudburstmc.protocol.bedrock.packet.LevelEventPacket as BedrockLevelEventPacket

class LevelEventPacket private constructor(
    private val type: LevelEventType,
    private val position: Vector3f,
    private val data: Int,
) : Packet {
    override fun toBedrock() = BedrockLevelEventPacket().also {
        it.type = type
        it.position = position
        it.data = data
    }

    companion object {
        fun blockDestroyed(x: Int, y: Int, z: Int, block: Block) = LevelEventPacket(
            LevelEvent.PARTICLE_DESTROY_BLOCK,
            Vector3f.from(x + 0.5f, y + 0.5f, z + 0.5f),
            block.networkId,
        )
    }
}
