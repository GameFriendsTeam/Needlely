package ru.gamefriendsteam.blocks

enum class ToolTier(val prefix: String, val destroySpeed: Float) {
    WOODEN("wooden", 2f),
    STONE("stone", 4f),
    COPPER("copper", 5f),
    IRON("iron", 6f),
    DIAMOND("diamond", 8f),
    NETHERITE("netherite", 9f),
    GOLDEN("golden", 12f),
}
