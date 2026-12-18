package ru.gamefriendsteam

import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

class PlayerList(private val maxPlayers: Int) {
    private val count = AtomicInteger()
    private val entityIds = AtomicLong(1)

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
}
