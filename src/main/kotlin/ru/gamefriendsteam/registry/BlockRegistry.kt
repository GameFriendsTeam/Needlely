package ru.gamefriendsteam.registry

import ru.gamefriendsteam.blocks.Block

class BlockRegistry(private val palette: BlockPalette) {
    private val blocks = LinkedHashMap<String, Block>()

    val size: Int get() = blocks.size

    fun register(block: Block) {
        require(block.identifier !in blocks) { "Block is already registered: ${block.identifier}" }
        require(block.networkId in palette) { "Block is missing from the palette: ${block.identifier}" }
        blocks[block.identifier] = block
    }

    operator fun get(identifier: String): Block =
        requireNotNull(blocks[identifier]) { "Unknown block: $identifier" }

    fun all(): Collection<Block> = blocks.values
}
