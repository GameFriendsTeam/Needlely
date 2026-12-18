package ru.gamefriendsteam.network

import ru.gamefriendsteam.PlayerList
import ru.gamefriendsteam.network.protocol.AddPlayerPacket
import ru.gamefriendsteam.network.protocol.MovePlayerPacket
import ru.gamefriendsteam.network.protocol.PlayerListPacket
import ru.gamefriendsteam.network.protocol.RemoveEntityPacket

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

    private fun showLocked(session: PlayerSession) {
        val others = players.others(session)
        if (others.isNotEmpty()) {
            session.send(PlayerListPacket.add(others.map { it.player }))
            others.forEach { session.send(AddPlayerPacket(it.player)) }
        }
        players.register(session)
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
