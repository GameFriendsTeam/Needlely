package ru.gamefriendsteam.level.generator

import ru.gamefriendsteam.level.Chunk

interface Generator {
    fun generate(chunkX: Int, chunkZ: Int): Chunk
}
