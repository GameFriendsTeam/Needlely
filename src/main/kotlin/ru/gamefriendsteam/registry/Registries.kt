package ru.gamefriendsteam.registry

import org.slf4j.LoggerFactory
import ru.gamefriendsteam.blocks.Blocks

class Registries(
    val blockPalette: BlockPalette,
    val blocks: BlockRegistry,
    val items: ItemRegistry,
    val biomes: BiomeRegistry,
    val entities: EntityRegistry,
) {
    companion object {
        private val log = LoggerFactory.getLogger(Registries::class.java)

        fun load(): Registries {
            val palette = BlockPalette.load()
            val blocks = BlockRegistry(palette).also(Blocks::registerAll)
            log.info("Blocks: {} registered, {} states in palette", blocks.size, palette.size)
            val items = ItemRegistry.load()
            log.info("Items: {}", items.definitions.size)
            val biomes = BiomeRegistry.load()
            log.info("Biomes: {}", biomes.size)
            val entities = EntityRegistry.load()
            log.info("Entities: {}", entities.size)
            return Registries(palette, blocks, items, biomes, entities)
        }
    }
}
