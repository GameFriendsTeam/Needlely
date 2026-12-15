package ru.gamefriendsteam.network.protocol

import org.cloudburstmc.protocol.bedrock.packet.PlayStatusPacket as BedrockPlayStatusPacket

class PlayStatusPacket private constructor(private val status: BedrockPlayStatusPacket.Status) : Packet {
    override fun toBedrock() = BedrockPlayStatusPacket().also { it.status = status }

    companion object {
        fun loginSuccess() = PlayStatusPacket(BedrockPlayStatusPacket.Status.LOGIN_SUCCESS)

        fun playerSpawn() = PlayStatusPacket(BedrockPlayStatusPacket.Status.PLAYER_SPAWN)

        fun unsupportedProtocol(clientProtocol: Int, serverProtocol: Int) = PlayStatusPacket(
            if (clientProtocol < serverProtocol) {
                BedrockPlayStatusPacket.Status.LOGIN_FAILED_CLIENT_OLD
            } else {
                BedrockPlayStatusPacket.Status.LOGIN_FAILED_SERVER_OLD
            },
        )
    }
}
