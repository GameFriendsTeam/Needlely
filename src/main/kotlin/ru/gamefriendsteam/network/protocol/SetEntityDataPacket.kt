package ru.gamefriendsteam.network.protocol

import org.cloudburstmc.protocol.bedrock.data.entity.EntityFlag
import org.cloudburstmc.protocol.bedrock.packet.SetEntityDataPacket as BedrockSetEntityDataPacket

class SetEntityDataPacket(
    private val runtimeEntityId: Long,
    private val flags: Map<EntityFlag, Boolean>,
) : Packet {
    override fun toBedrock() = BedrockSetEntityDataPacket().also { packet ->
        packet.runtimeEntityId = runtimeEntityId
        flags.forEach { (flag, value) -> packet.metadata.setFlag(flag, value) }
    }

    companion object {
        fun forPlayer(entityId: Long) = SetEntityDataPacket(
            entityId,
            mapOf(
                EntityFlag.HAS_GRAVITY to true,
                EntityFlag.HAS_COLLISION to true,
                EntityFlag.BREATHING to true,
            ),
        )
    }
}
