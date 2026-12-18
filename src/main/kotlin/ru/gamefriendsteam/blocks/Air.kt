package ru.gamefriendsteam.blocks

object Air : Block("minecraft:air") {
    override val descriptionId = "tile.air"
    override val itemIdentifier: String? = null

    override val hardness = -1f
    override val friction = 0.9f
    override val lightDampening = 0
    override val translucency = 1f
    override val isSolid = false
    override val isReplaceable = true
    override val canContainLiquid = true

    override fun drops(): List<BlockDrop> = emptyList()
}
