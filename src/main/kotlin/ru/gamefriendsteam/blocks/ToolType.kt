package ru.gamefriendsteam.blocks

enum class ToolType(private val suffix: String?) {
    NONE(null),
    SHOVEL("shovel"),
    PICKAXE("pickaxe"),
    AXE("axe"),
    HOE("hoe"),
    SWORD("sword"),
    SHEARS(null);

    fun destroySpeeds(): Map<String, Float> = when (this) {
        NONE -> emptyMap()
        SHEARS -> mapOf("minecraft:shears" to SHEARS_SPEED)
        else -> ToolTier.entries.associate { "minecraft:${it.prefix}_$suffix" to it.destroySpeed }
    }

    private companion object {
        const val SHEARS_SPEED = 5f
    }
}
