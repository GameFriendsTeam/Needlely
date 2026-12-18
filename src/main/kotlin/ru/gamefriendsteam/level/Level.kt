package ru.gamefriendsteam.level

import ru.gamefriendsteam.blocks.Block
import ru.gamefriendsteam.blocks.Blocks
import ru.gamefriendsteam.level.generator.Generator
import ru.gamefriendsteam.registry.BlockRegistry
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

class Level(private val generator: Generator, private val blocks: BlockRegistry) {
    private val chunks = ConcurrentHashMap<Long, Chunk>()
    private val listeners = CopyOnWriteArrayList<BlockChangeListener>()

    fun chunk(chunkX: Int, chunkZ: Int): Chunk =
        chunks.computeIfAbsent(key(chunkX, chunkZ)) { generator.generate(chunkX, chunkZ) }

    fun isInside(y: Int): Boolean = y in Chunk.MIN_Y..Chunk.MAX_Y

    fun getBlock(x: Int, y: Int, z: Int): Block {
        if (!isInside(y)) return Blocks.AIR
        return blocks.byNetworkId(chunk(x shr 4, z shr 4).getBlock(x and 15, y, z and 15)) ?: Blocks.AIR
    }

    fun setBlock(x: Int, y: Int, z: Int, block: Block): Boolean {
        if (!isInside(y)) return false
        val chunk = chunk(x shr 4, z shr 4)
        val old = synchronized(chunk) {
            val current = getBlock(x, y, z)
            if (current.networkId == block.networkId) return false
            chunk.setBlock(x and 15, y, z and 15, block.networkId)
            current
        }
        listeners.forEach { it.onBlockChange(x, y, z, old, block) }
        return true
    }

    fun addListener(listener: BlockChangeListener) {
        listeners += listener
    }

    fun removeListener(listener: BlockChangeListener) {
        listeners -= listener
    }

    private fun key(chunkX: Int, chunkZ: Int): Long = (chunkX.toLong() shl 32) or (chunkZ.toLong() and 0xffffffffL)
}
