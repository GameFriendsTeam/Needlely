package ru.gamefriendsteam.registry

import org.cloudburstmc.nbt.NbtMap
import org.cloudburstmc.nbt.NbtType
import org.cloudburstmc.nbt.NbtUtils
import org.cloudburstmc.protocol.bedrock.data.definitions.BlockDefinition
import org.cloudburstmc.protocol.bedrock.data.definitions.SimpleBlockDefinition
import org.cloudburstmc.protocol.common.DefinitionRegistry
import org.cloudburstmc.protocol.common.SimpleDefinitionRegistry
import java.io.ByteArrayOutputStream

class BlockPalette private constructor(private val definitions: List<BlockDefinition>) {
    private val networkIds: Set<Int> = definitions.mapTo(HashSet()) { it.runtimeId }

    val size: Int get() = definitions.size

    operator fun contains(networkId: Int): Boolean = networkId in networkIds

    fun definitionRegistry(): DefinitionRegistry<BlockDefinition> =
        SimpleDefinitionRegistry.builder<BlockDefinition>().addAll(definitions).build()

    companion object {
        fun load(): BlockPalette {
            val root = NbtUtils.createGZIPReader(openMapping("block_palette.nbt")).use { it.readTag() as NbtMap }
            val definitions = root.getList("blocks", NbtType.COMPOUND).map { block ->
                val name = block.getString("name")
                val states = block.getCompound("states")
                SimpleBlockDefinition(name, hash(name, states), states)
            }
            val collisions = definitions.size - definitions.distinctBy { it.runtimeId }.size
            check(collisions == 0) { "Block hash collisions: $collisions" }
            return BlockPalette(definitions)
        }

        fun hash(name: String, states: NbtMap): Int {
            val sorted = NbtMap.builder()
            states.keys.sorted().forEach { sorted[it] = requireNotNull(states[it]) }
            val tag = NbtMap.builder()
                .putString("name", name)
                .putCompound("states", sorted.build())
                .build()
            val bytes = ByteArrayOutputStream()
            NbtUtils.createWriterLE(bytes).use { it.writeTag(tag) }
            var hash = 0x811c9dc5.toInt()
            for (byte in bytes.toByteArray()) {
                hash = (hash xor (byte.toInt() and 0xff)) * 0x01000193
            }
            return hash
        }
    }
}
