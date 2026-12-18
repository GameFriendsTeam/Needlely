package ru.gamefriendsteam


import ru.gamefriendsteam.blocks.Blocks
import ru.gamefriendsteam.level.BlockChangeListener
import ru.gamefriendsteam.level.Level
import ru.gamefriendsteam.level.generator.PlatformGenerator
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class LevelTest {
    private fun level() = Level(PlatformGenerator(), TestData.registries.blocks)

    @Test
    fun `blocks are read from the generated platform`() {
        val level = level()
        assertSame(Blocks.GRASS_BLOCK, level.getBlock(0, 0, 0))
        assertSame(Blocks.AIR, level.getBlock(0, 1, 0))
        assertSame(Blocks.AIR, level.getBlock(50, 0, 50))
        assertSame(Blocks.AIR, level.getBlock(0, -100, 0))
        assertSame(Blocks.AIR, level.getBlock(0, 400, 0))
    }

    @Test
    fun `a chunk is generated once`() {
        val level = level()
        assertSame(level.chunk(1, 1), level.chunk(1, 1))
    }

    @Test
    fun `setting a block changes it and notifies listeners`() {
        val level = level()
        val changes = ArrayList<List<Any>>()
        level.addListener { x, y, z, old, new -> changes += listOf(x, y, z, old, new) }

        assertTrue(level.setBlock(3, 1, -4, Blocks.GRASS_BLOCK))
        assertSame(Blocks.GRASS_BLOCK, level.getBlock(3, 1, -4))
        assertEquals(listOf<Any>(3, 1, -4, Blocks.AIR, Blocks.GRASS_BLOCK), changes.single())
    }

    @Test
    fun `setting the same block does nothing`() {
        val level = level()
        var notified = false
        level.addListener { _, _, _, _, _ -> notified = true }
        assertFalse(level.setBlock(0, 0, 0, Blocks.GRASS_BLOCK))
        assertFalse(notified)
    }

    @Test
    fun `blocks outside the world cannot be set`() {
        assertFalse(level().setBlock(0, 320, 0, Blocks.GRASS_BLOCK))
        assertFalse(level().setBlock(0, -65, 0, Blocks.GRASS_BLOCK))
    }

    @Test
    fun `removed listeners are not notified`() {
        val level = level()
        var count = 0
        val listener = BlockChangeListener { _, _, _, _, _ -> count++ }
        level.addListener(listener)
        level.removeListener(listener)
        level.setBlock(0, 1, 0, Blocks.GRASS_BLOCK)
        assertEquals(0, count)
    }

    @Test
    fun `changes are visible in the serialized chunk`() {
        val level = level()
        level.setBlock(2, 20, 3, Blocks.GRASS_BLOCK)
        val serialized = level.chunk(0, 0).serialize(1)
        assertEquals(6, serialized.subChunkCount)
        val blocks = readBlocks(serialized.data, serialized.subChunkCount, Blocks.AIR.networkId)
        assertEquals(Blocks.GRASS_BLOCK.networkId, blocks[Triple(2, 20, 3)])
    }

    @Test
    fun `concurrent changes in one chunk are not lost`() {
        val level = level()
        val threads = (0 until 4).map { t ->
            thread {
                for (i in 0 until 200) level.setBlock(t, 10 + i % 50, i / 50, Blocks.GRASS_BLOCK)
            }
        }
        threads.forEach { it.join() }
        for (t in 0 until 4) for (i in 0 until 200) {
            assertSame(Blocks.GRASS_BLOCK, level.getBlock(t, 10 + i % 50, i / 50))
        }
    }
}
