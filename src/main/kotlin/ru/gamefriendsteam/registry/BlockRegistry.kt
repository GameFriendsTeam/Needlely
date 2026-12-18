package ru.gamefriendsteam.registry

import ru.gamefriendsteam.blocks.Block

class BlockRegistry(private val palette: BlockPalette) {
    private val blocks = LinkedHashMap<String, Block>()
    private val byNetworkId = HashMap<Int, Block>()
    private val byItem = HashMap<String, Block>()

    val size: Int get() = blocks.size

    fun register(block: Block) {
        require(block.identifier !in blocks) { "Block is already registered: ${block.identifier}" }
        require(block.networkId in palette) { "Block is missing from the palette: ${block.identifier}" }
        blocks[block.identifier] = block
        byNetworkId[block.networkId] = block
        block.itemIdentifier?.let { byItem[it] = block }
    }

    operator fun get(identifier: String): Block =
        requireNotNull(blocks[identifier]) { "Unknown block: $identifier" }

    fun byNetworkId(networkId: Int): Block? = byNetworkId[networkId]

    fun byItem(itemIdentifier: String): Block? = byItem[itemIdentifier]

    fun all(): Collection<Block> = blocks.values
}
