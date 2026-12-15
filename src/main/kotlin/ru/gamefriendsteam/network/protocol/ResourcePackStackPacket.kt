package ru.gamefriendsteam.network.protocol

import org.cloudburstmc.protocol.bedrock.packet.ResourcePackStackPacket as BedrockResourcePackStackPacket

object ResourcePackStackPacket : Packet {
    override fun toBedrock() = BedrockResourcePackStackPacket().also { it.gameVersion = "*" }
}
