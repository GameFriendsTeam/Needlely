package ru.gamefriendsteam.blocks

object GrassBlock : Block("minecraft:grass_block") {
    override val hardness = 0.6f
    override val explosionResistance = 0.6f
    override val toolType = ToolType.SHOVEL

    override fun drops(): List<String> = listOf("minecraft:dirt")
}
