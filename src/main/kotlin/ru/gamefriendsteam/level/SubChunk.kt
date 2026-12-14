package ru.gamefriendsteam.level

import io.netty.buffer.ByteBuf
import org.cloudburstmc.protocol.common.util.VarInts

class SubChunk(private val airId: Int) {
    private val blocks = IntArray(SIZE) { airId }

    operator fun get(x: Int, y: Int, z: Int): Int = blocks[index(x, y, z)]

    operator fun set(x: Int, y: Int, z: Int, networkId: Int) {
        blocks[index(x, y, z)] = networkId
    }

    val isEmpty: Boolean get() = blocks.all { it == airId }

    fun write(buffer: ByteBuf, sectionY: Int) {
        buffer.writeByte(9)
        buffer.writeByte(if (isEmpty) 0 else 1)
        buffer.writeByte(sectionY)
        if (isEmpty) return

        val palette = LinkedHashMap<Int, Int>()
        val indices = IntArray(SIZE) { palette.getOrPut(blocks[it]) { palette.size } }
        val bits = intArrayOf(1, 2, 3, 4, 5, 6, 8, 16).first { palette.size <= 1 shl it }
        val perWord = 32 / bits

        buffer.writeByte((bits shl 1) or 1)
        for (start in 0 until SIZE step perWord) {
            var word = 0
            for (i in 0 until minOf(perWord, SIZE - start)) {
                word = word or (indices[start + i] shl (i * bits))
            }
            buffer.writeIntLE(word)
        }
        VarInts.writeInt(buffer, palette.size)
        palette.keys.forEach { VarInts.writeInt(buffer, it) }
    }

    private fun index(x: Int, y: Int, z: Int): Int = (x shl 8) or (z shl 4) or y

    companion object {
        const val SIZE = 4096
    }
}
