package ru.gamefriendsteam.blocks

object Air : Block("minecraft:air") {
    override val hardness = -1f
    override val friction = 0.9f
    override val lightDampening = 0
    override val isSolid = false
    override val isReplaceable = true

    override fun drops(): List<String> = emptyList()
}
