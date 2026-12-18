package ru.gamefriendsteam.network.protocol

import org.cloudburstmc.protocol.bedrock.packet.RemoveEntityPacket as BedrockRemoveEntityPacket

class RemoveEntityPacket(private val entityId: Long) : Packet {
    override fun toBedrock() = BedrockRemoveEntityPacket().also { it.uniqueEntityId = entityId }
}
