package ru.gft.needlely.level.generator

import ru.gft.needlely.level.Chunk

interface Generator {
    fun generate(chunkX: Int, chunkZ: Int): Chunk
}
