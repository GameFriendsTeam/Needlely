package ru.gft.needlely.network

import ru.gft.needlely.PlayerList
import ru.gft.needlely.network.protocol.AddPlayerPacket
import ru.gft.needlely.network.protocol.AnimatePacket
import ru.gft.needlely.network.protocol.MovePlayerPacket
import ru.gft.needlely.network.protocol.PlayerListPacket
import ru.gft.needlely.network.protocol.RemoveEntityPacket

class PlayerVisibility(private val players: PlayerList) {
    fun show(session: PlayerSession) {
        synchronized(this) {
            showLocked(session)
        }
    }

    fun hide(session: PlayerSession) {
        synchronized(this) {
            hideLocked(session)
        }
    }

    fun move(session: PlayerSession, tick: Long) {
        val packet = MovePlayerPacket.moved(session.player, tick)
        players.others(session).forEach { it.send(packet) }
    }

    fun swingArm(session: PlayerSession) {
        val packet = AnimatePacket.swingArm(session.player.id)
        players.others(session).forEach { it.send(packet) }
    }

    private fun showLocked(session: PlayerSession) {
        if (!players.register(session)) return
        val others = players.others(session)
        if (others.isNotEmpty()) {
            session.send(PlayerListPacket.add(others.map { it.player }))
            others.forEach { session.send(AddPlayerPacket(it.player)) }
        }
        others.forEach {
            it.send(PlayerListPacket.add(listOf(session.player)))
            it.send(AddPlayerPacket(session.player))
        }
    }

    private fun hideLocked(session: PlayerSession) {
        if (!players.unregister(session)) return
        players.others(session).forEach {
            it.send(PlayerListPacket.remove(listOf(session.player.uuid)))
            it.send(RemoveEntityPacket(session.player.id))
        }
    }
}
