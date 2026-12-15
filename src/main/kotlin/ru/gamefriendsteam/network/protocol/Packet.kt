package ru.gamefriendsteam.network.protocol

import org.cloudburstmc.protocol.bedrock.BedrockSession
import org.cloudburstmc.protocol.bedrock.packet.BedrockPacket

interface Packet {
    fun toBedrock(): BedrockPacket
}

fun BedrockSession.send(packet: Packet) = sendPacket(packet.toBedrock())

fun BedrockSession.sendImmediately(packet: Packet) = sendPacketImmediately(packet.toBedrock())
