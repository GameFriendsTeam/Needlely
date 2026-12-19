package ru.gft.needlely.network.protocol

import org.cloudburstmc.protocol.bedrock.packet.AnimatePacket as BedrockAnimatePacket

class AnimatePacket private constructor(
    private val entityId: Long,
    private val action: BedrockAnimatePacket.Action,
) : Packet {
    override fun toBedrock() = BedrockAnimatePacket().also {
        it.runtimeEntityId = entityId
        it.action = action
    }

    companion object {
        fun swingArm(entityId: Long) = AnimatePacket(entityId, BedrockAnimatePacket.Action.SWING_ARM)
    }
}
