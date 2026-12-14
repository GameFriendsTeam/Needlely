package ru.gamefriendsteam.level

import io.netty.buffer.ByteBuf
import io.netty.buffer.Unpooled
import org.cloudburstmc.protocol.common.util.VarInts

class Chunk(val x: Int, val z: Int, private val airId: Int) {
    private val sections = arrayOfNulls<SubChunk>(SECTION_COUNT)

    fun getBlock(x: Int, y: Int, z: Int): Int =
        sections[sectionIndex(y)]?.get(x, y and 15, z) ?: airId

    fun setBlock(x: Int, y: Int, z: Int, networkId: Int) {
        val index = sectionIndex(y)
        val section = sections[index] ?: SubChunk(airId).also { sections[index] = it }
        section[x, y and 15, z] = networkId
    }

    val sectionsToSend: Int get() = sections.indexOfLast { it != null && !it.isEmpty } + 1

    fun serialize(biomeId: Int): ByteBuf {
        val buffer = Unpooled.buffer()
        for (index in 0 until sectionsToSend) {
            (sections[index] ?: SubChunk(airId)).write(buffer, index + MIN_SECTION)
        }
        repeat(SECTION_COUNT) {
            buffer.writeByte(1)
            VarInts.writeInt(buffer, biomeId)
        }
        buffer.writeByte(0)
        return buffer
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
