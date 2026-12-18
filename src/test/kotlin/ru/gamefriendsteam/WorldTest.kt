package ru.gamefriendsteam

import ru.gamefriendsteam.blocks.Blocks
import ru.gamefriendsteam.level.generator.PlatformGenerator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class WorldTest {
    private val world = PlatformGenerator()
    private val air = Blocks.AIR.networkId
    private val grass = Blocks.GRASS_BLOCK.networkId

    @Test
    fun `21x21 platform exists only at height 0`() {
        val found = HashSet<Triple<Int, Int, Int>>()
        for (cx in -2..2) {
            for (cz in -2..2) {
                val chunk = world.generate(cx, cz)
                for (x in 0..15) for (z in 0..15) for (y in -64..319) {
                    val id = chunk.getBlock(x, y, z)
                    if (id != air) {
                        assertEquals(grass, id)
                        found += Triple(cx * 16 + x, y, cz * 16 + z)
                    }
                }
            }
        }
        val expected = (-10..10).flatMap { x -> (-10..10).map { z -> Triple(x, 0, z) } }.toSet()
        assertEquals(expected, found)
    }

    @Test
    fun `serialized chunk can be read back`() {
        val chunk = world.generate(-1, -1)
        val serialized = chunk.serialize(1)
        assertEquals(5, serialized.subChunkCount)
        val read = readBlocks(serialized.data, serialized.subChunkCount, air)
        assertEquals(100, read.size)
        assertTrue(read.all { (pos, id) -> pos.first >= 6 && pos.second == 0 && pos.third >= 6 && id == grass })
    }

    @Test
    fun `chunk outside the platform is empty`() {
        val chunk = world.generate(5, 5)
        val serialized = chunk.serialize(1)
        assertEquals(0, serialized.subChunkCount)
        assertTrue(readBlocks(serialized.data, 0, air).isEmpty())
    }

    @Test
    fun `height outside the world is rejected`() {
        assertFailsWith<IllegalArgumentException> { world.generate(0, 0).setBlock(0, 320, 0, grass) }
    }
}
