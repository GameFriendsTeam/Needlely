package ru.gamefriendsteam

import org.cloudburstmc.nbt.NbtMap
import org.cloudburstmc.nbt.NbtType
import ru.gamefriendsteam.blocks.Blocks
import ru.gamefriendsteam.registry.BlockPalette
import ru.gamefriendsteam.registry.readJsonMapping
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class RegistryTest {
    private val registries = TestData.registries

    @Test
    fun `air hash matches the known value`() {
        assertEquals(-604749536, BlockPalette.hash("minecraft:air", NbtMap.EMPTY))
        assertEquals(-604749536, Blocks.AIR.networkId)
    }

    @Test
    fun `state key order does not affect the hash`() {
        val first = NbtMap.builder().putInt("a", 1).putByte("b", 0).build()
        val second = NbtMap.builder().putByte("b", 0).putInt("a", 1).build()
        assertEquals(BlockPalette.hash("minecraft:x", first), BlockPalette.hash("minecraft:x", second))
    }

    @Test
    fun `all mappings load`() {
        assertTrue(registries.blockPalette.size > 10_000)
        assertTrue(registries.items.definitions.size > 2_000)
        assertEquals(1, registries.biomes.id("plains"))
        assertTrue(registries.entities.identifiers.getList("idlist", NbtType.COMPOUND).isNotEmpty())
    }

    @Test
    fun `registered blocks match the mapping data`() {
        val mapping = readJsonMapping("blocks.json").getAsJsonArray("blocks")
            .map { it.asJsonObject }
            .associateBy { it["name"].asString }

        for (block in registries.blocks.all()) {
            val state = mapping.getValue(block.identifier).getAsJsonArray("states")[0].asJsonObject
            assertEquals(state["hardness"].asFloat, block.hardness, block.identifier)
            assertEquals(state["explosionResistance"].asFloat, block.explosionResistance, block.identifier)
            assertEquals(state["friction"].asFloat, block.friction, block.identifier)
            assertEquals(state["lightEmission"].asInt, block.lightEmission, block.identifier)
            assertEquals(state["lightDampening"].asInt, block.lightDampening, block.identifier)
        }
    }

    @Test
    fun `a block cannot be registered twice`() {
        assertFailsWith<IllegalArgumentException> { registries.blocks.register(Blocks.AIR) }
    }
}
