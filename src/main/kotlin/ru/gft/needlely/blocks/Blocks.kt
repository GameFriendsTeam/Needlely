package ru.gft.needlely.blocks

import ru.gft.needlely.registry.BlockRegistry

object Blocks {
    val AIR: Block = Air
    val GRASS_BLOCK: Block = GrassBlock

    fun registerAll(registry: BlockRegistry) {
        registry.register(AIR)
        registry.register(GRASS_BLOCK)
    }
}
