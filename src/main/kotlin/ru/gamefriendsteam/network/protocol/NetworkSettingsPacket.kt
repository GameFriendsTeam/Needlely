package ru.gamefriendsteam.network.protocol

import org.cloudburstmc.protocol.bedrock.data.PacketCompressionAlgorithm
import org.cloudburstmc.protocol.bedrock.packet.NetworkSettingsPacket as BedrockNetworkSettingsPacket

class NetworkSettingsPacket(private val compressionThreshold: Int = 1) : Packet {
    override fun toBedrock() = BedrockNetworkSettingsPacket().also {
        it.compressionThreshold = compressionThreshold
        it.compressionAlgorithm = PacketCompressionAlgorithm.ZLIB
    }
}
