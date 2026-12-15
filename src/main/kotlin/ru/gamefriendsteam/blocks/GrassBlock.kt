package ru.gamefriendsteam.blocks

object GrassBlock : Block("minecraft:grass_block") {
    override val descriptionId = "tile.grass"
    override val tags = setOf(
        "minecraft:dirt",
        "minecraft:fertilize_area",
        "minecraft:grass",
        "minecraft:is_shovel_item_destructible",
    )

    override val hardness = 0.6f
    override val explosionResistance = 0.6f
    override val mapColor = MapColor(0.572549f, 0.7372549f, 0.34509805f, 0f)
    override val toolType = ToolType.SHOVEL

    override fun drops(): List<BlockDrop> = listOf(BlockDrop("minecraft:dirt"))
}
