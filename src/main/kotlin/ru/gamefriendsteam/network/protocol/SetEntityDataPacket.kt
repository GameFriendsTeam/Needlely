package ru.gamefriendsteam.network.protocol

import org.cloudburstmc.protocol.bedrock.data.entity.EntityFlag
import ru.gamefriendsteam.network.LocalPlayer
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
        fun localPlayer() = SetEntityDataPacket(
            LocalPlayer.ID,
            mapOf(
                EntityFlag.HAS_GRAVITY to true,
                EntityFlag.HAS_COLLISION to true,
                EntityFlag.BREATHING to true,
            ),
        )
    }
}
