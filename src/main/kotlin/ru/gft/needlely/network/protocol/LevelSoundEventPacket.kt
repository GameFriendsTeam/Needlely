package ru.gft.needlely.network.protocol

import org.cloudburstmc.math.vector.Vector3f
import org.cloudburstmc.protocol.bedrock.data.SoundEvent
import ru.gft.needlely.blocks.Block
import org.cloudburstmc.protocol.bedrock.packet.LevelSoundEventPacket as BedrockLevelSoundEventPacket

class LevelSoundEventPacket private constructor(
    private val sound: SoundEvent,
    private val position: Vector3f,
    private val extraData: Int,
) : Packet {
    override fun toBedrock() = BedrockLevelSoundEventPacket().also {
        it.sound = sound
        it.position = position
        it.extraData = extraData
        it.identifier = ""
        it.isBabySound = false
        it.isRelativeVolumeDisabled = false
        it.entityUniqueId = NO_ENTITY
    }

    companion object {
        private const val NO_ENTITY = -1L

        fun blockPlaced(x: Int, y: Int, z: Int, block: Block) = LevelSoundEventPacket(
            SoundEvent.PLACE,
            Vector3f.from(x + 0.5f, y + 0.5f, z + 0.5f),
            block.networkId,
        )
    }
}
