package ru.gamefriendsteam.blocks

data class MapColor(val red: Float, val green: Float, val blue: Float, val alpha: Float) {
    companion object {
        val NONE = MapColor(0f, 0f, 0f, 0f)
    }
}
