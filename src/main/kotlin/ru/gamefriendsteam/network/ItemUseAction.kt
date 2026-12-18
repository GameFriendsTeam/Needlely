package ru.gamefriendsteam.network

enum class ItemUseAction {
    CLICK_BLOCK,
    CLICK_AIR,
    BREAK_BLOCK;

    val id: Int get() = ordinal

    companion object {
        fun fromId(id: Int): ItemUseAction? = entries.getOrNull(id)
    }
}
