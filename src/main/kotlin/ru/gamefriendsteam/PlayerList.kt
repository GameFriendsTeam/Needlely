package ru.gamefriendsteam

import ru.gamefriendsteam.network.PlayerSession
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

class PlayerList(private val maxPlayers: Int) {
    private val count = AtomicInteger()
    private val entityIds = AtomicLong(1)
    private val visible = CopyOnWriteArrayList<PlayerSession>()

    val size: Int get() = count.get()

    fun nextEntityId(): Long = entityIds.getAndIncrement()

    fun tryAdd(): Boolean {
        if (count.incrementAndGet() > maxPlayers) {
            count.decrementAndGet()
            return false
        }
        return true
    }

    fun remove() {
        count.decrementAndGet()
    }

    fun register(session: PlayerSession) {
        visible += session
    }

    fun unregister(session: PlayerSession): Boolean = visible.remove(session)

    fun others(session: PlayerSession): List<PlayerSession> = visible.filter { it !== session }
}
