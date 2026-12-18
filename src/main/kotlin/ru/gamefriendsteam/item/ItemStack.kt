package ru.gamefriendsteam.item

data class ItemStack(val identifier: String, val count: Int = 1, val networkId: Int = 0) {
    init {
        require(count in 1..MAX_COUNT) { "Invalid stack size: $count" }
    }

    companion object {
        const val MAX_COUNT = 64
    }
}
