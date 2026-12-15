package ru.gamefriendsteam.network.protocol

import java.util.UUID
import org.cloudburstmc.protocol.bedrock.packet.ResourcePacksInfoPacket as BedrockResourcePacksInfoPacket

object ResourcePacksInfoPacket : Packet {
    override fun toBedrock() = BedrockResourcePacksInfoPacket().also {
        it.worldTemplateId = UUID(0, 0)
        it.worldTemplateVersion = ""
    }
}
