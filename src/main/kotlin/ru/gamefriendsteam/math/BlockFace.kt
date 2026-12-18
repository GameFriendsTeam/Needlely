package ru.gamefriendsteam.math

enum class BlockFace(val offsetX: Int, val offsetY: Int, val offsetZ: Int) {
    DOWN(0, -1, 0),
    UP(0, 1, 0),
    NORTH(0, 0, -1),
    SOUTH(0, 0, 1),
    WEST(-1, 0, 0),
    EAST(1, 0, 0);

    val id: Int get() = ordinal

    companion object {
        fun fromId(id: Int): BlockFace? = entries.getOrNull(id)
    }
}
