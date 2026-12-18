package ru.gft.needlely.network.protocol

import org.cloudburstmc.protocol.bedrock.packet.CreativeContentPacket as BedrockCreativeContentPacket

object CreativeContentPacket : Packet {
    override fun toBedrock() = BedrockCreativeContentPacket()
}
