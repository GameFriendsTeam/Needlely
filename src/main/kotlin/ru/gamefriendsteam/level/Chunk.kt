package ru.gamefriendsteam.level

import io.netty.buffer.Unpooled
import org.cloudburstmc.protocol.common.util.VarInts

class Chunk(val x: Int, val z: Int, private val airId: Int) {
    private val sections = arrayOfNulls<SubChunk>(SECTION_COUNT)

    @Synchronized
    fun getBlock(x: Int, y: Int, z: Int): Int =
        sections[sectionIndex(y)]?.get(x, y and 15, z) ?: airId

    @Synchronized
    fun setBlock(x: Int, y: Int, z: Int, networkId: Int) {
        val index = sectionIndex(y)
        val section = sections[index] ?: SubChunk(airId).also { sections[index] = it }
        section[x, y and 15, z] = networkId
    }

    @Synchronized
    fun serialize(biomeId: Int): SerializedChunk {
        val count = sections.indexOfLast { it != null && !it.isEmpty } + 1
        val buffer = Unpooled.buffer()
        for (index in 0 until count) {
            (sections[index] ?: SubChunk(airId)).write(buffer, index + MIN_SECTION)
        }
        repeat(SECTION_COUNT) {
            buffer.writeByte(1)
            VarInts.writeInt(buffer, biomeId)
        }
        buffer.writeByte(0)
        return SerializedChunk(count, buffer)
    }

    private fun sectionIndex(y: Int): Int {
        require(y in MIN_Y..MAX_Y) { "Height outside the world: $y" }
        return (y shr 4) - MIN_SECTION
    }

    companion object {
        const val MIN_Y = -64
        const val MAX_Y = 319
        const val MIN_SECTION = -4
        const val SECTION_COUNT = 24
    }
}
