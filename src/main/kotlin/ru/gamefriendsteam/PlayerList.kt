package ru.gamefriendsteam

import java.util.concurrent.atomic.AtomicInteger

class PlayerList(private val maxPlayers: Int) {
    private val count = AtomicInteger()

    val size: Int get() = count.get()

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
