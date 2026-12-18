package ru.gamefriendsteam.level.generator

import ru.gamefriendsteam.blocks.Blocks
import ru.gamefriendsteam.level.Chunk

class PlatformGenerator : Generator {
    override fun generate(chunkX: Int, chunkZ: Int): Chunk {
        val chunk = Chunk(chunkX, chunkZ, Blocks.AIR.networkId)
        for (x in 0..15) {
            for (z in 0..15) {
                if (isPlatform((chunkX shl 4) + x, (chunkZ shl 4) + z)) {
                    chunk.setBlock(x, PLATFORM_Y, z, Blocks.GRASS_BLOCK.networkId)
                }
            }
        }
        return chunk
    }

    fun isPlatform(x: Int, z: Int): Boolean = x in -RADIUS..RADIUS && z in -RADIUS..RADIUS

    companion object {
        const val PLATFORM_Y = 0
        const val RADIUS = 10
    }
}
