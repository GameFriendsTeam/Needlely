package ru.gamefriendsteam.network

import ru.gamefriendsteam.entity.Player
import ru.gamefriendsteam.network.protocol.Packet

interface PlayerSession {
    val player: Player

    fun send(packet: Packet)
}
