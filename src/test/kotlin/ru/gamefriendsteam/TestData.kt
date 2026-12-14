package ru.gamefriendsteam

import io.netty.buffer.ByteBuf
import org.cloudburstmc.protocol.common.util.VarInts
import ru.gamefriendsteam.registry.Registries

object TestData {
    val registries: Registries by lazy { Registries.load() }
}

fun readBlocks(data: ByteBuf, sections: Int, airId: Int): Map<Triple<Int, Int, Int>, Int> {
    val result = HashMap<Triple<Int, Int, Int>, Int>()
    repeat(sections) {
        check(data.readUnsignedByte().toInt() == 9) { "section version" }
        val layers = data.readUnsignedByte().toInt()
        val sectionY = data.readByte().toInt()
        repeat(layers) {
            val bits = data.readUnsignedByte().toInt() shr 1
            val perWord = 32 / bits
            val words = IntArray((4096 + perWord - 1) / perWord) { data.readIntLE() }
            val palette = List(VarInts.readInt(data)) { VarInts.readInt(data) }
            for (i in 0 until 4096) {
                val id = palette[(words[i / perWord] ushr (i % perWord * bits)) and ((1 shl bits) - 1)]
                if (id != airId) result[Triple(i shr 8, sectionY * 16 + (i and 15), (i shr 4) and 15)] = id
            }
        }
    }
    repeat(24) {
        check(data.readUnsignedByte().toInt() == 1) { "biome palette" }
        VarInts.readInt(data)
    }
    check(data.readByte().toInt() == 0) { "border blocks" }
    check(!data.isReadable) { "unread bytes: ${data.readableBytes()}" }
    return result
}
