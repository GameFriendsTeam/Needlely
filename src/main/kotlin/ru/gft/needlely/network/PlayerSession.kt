package ru.gft.needlely.network

import ru.gft.needlely.entity.Player
import ru.gft.needlely.network.protocol.Packet

interface PlayerSession {
    val player: Player

    fun send(packet: Packet)
}
