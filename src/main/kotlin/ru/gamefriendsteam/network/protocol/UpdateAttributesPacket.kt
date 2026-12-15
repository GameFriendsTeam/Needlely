package ru.gamefriendsteam.network.protocol

import org.cloudburstmc.protocol.bedrock.data.AttributeData
import ru.gamefriendsteam.network.LocalPlayer
import org.cloudburstmc.protocol.bedrock.packet.UpdateAttributesPacket as BedrockUpdateAttributesPacket

class UpdateAttributesPacket(
    private val runtimeEntityId: Long,
    private val attributes: List<AttributeData>,
) : Packet {
    override fun toBedrock() = BedrockUpdateAttributesPacket().also {
        it.runtimeEntityId = runtimeEntityId
        it.attributes = attributes
    }

    companion object {
        fun localPlayer() = UpdateAttributesPacket(
            LocalPlayer.ID,
            listOf(
                AttributeData("minecraft:health", 0f, 20f, 20f, 20f),
                AttributeData("minecraft:movement", 0f, Float.MAX_VALUE, 0.1f, 0.1f),
                AttributeData("minecraft:player.hunger", 0f, 20f, 20f, 20f),
            ),
        )
    }
}
