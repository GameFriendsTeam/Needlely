package ru.gamefriendsteam.network.protocol

import org.cloudburstmc.protocol.bedrock.packet.CreativeContentPacket as BedrockCreativeContentPacket

object CreativeContentPacket : Packet {
    override fun toBedrock() = BedrockCreativeContentPacket()
}
