package ru.gamefriendsteam

import org.cloudburstmc.nbt.NbtMap
import org.cloudburstmc.nbt.NbtType
import ru.gamefriendsteam.blocks.BlockDrop
import ru.gamefriendsteam.blocks.Blocks
import ru.gamefriendsteam.blocks.ToolType
import ru.gamefriendsteam.registry.BlockPalette
import ru.gamefriendsteam.registry.readJsonMapping
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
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
            val entry = mapping.getValue(block.identifier)
            val state = entry.getAsJsonArray("states")[0].asJsonObject
            val id = block.identifier

            assertEquals(entry["descriptionId"].asString, block.descriptionId, id)
            assertEquals(entry.getAsJsonArray("tags").map { it.asString }.toSet(), block.tags, id)
            assertEquals(entry["requiresCorrectTool"].asBoolean, block.requiresCorrectTool, id)
            assertEquals(entry["translucency"].asFloat, block.translucency, id)

            assertEquals(state["hardness"].asFloat, block.hardness, id)
            assertEquals(state["explosionResistance"].asFloat, block.explosionResistance, id)
            assertEquals(state["friction"].asFloat, block.friction, id)
            assertEquals(state["flameOdds"].asInt, block.flameOdds, id)
            assertEquals(state["burnOdds"].asInt, block.burnOdds, id)
            assertEquals(state["lightEmission"].asInt, block.lightEmission, id)
            assertEquals(state["lightDampening"].asInt, block.lightDampening, id)
            assertEquals(state["canContainLiquid"].asBoolean, block.canContainLiquid, id)

            val color = state.getAsJsonArray("mapColor").map { it.asFloat }
            assertEquals(color, listOf(block.mapColor.red, block.mapColor.green, block.mapColor.blue, block.mapColor.alpha), id)

            val speeds = state.getAsJsonObject("destroySpeeds").entrySet().associate { it.key to it.value.asFloat }
            assertEquals(speeds, block.destroySpeeds, id)
            assertEquals(state.getAsJsonArray("harvestedBy").map { it.asString }.toSet(), block.harvestedBy, id)

            val drops = state.getAsJsonObject("drops").getAsJsonArray("items").map {
                BlockDrop(it.asJsonObject["item"].asString, it.asJsonObject["minCount"].asInt, it.asJsonObject["maxCount"].asInt)
            }
            assertEquals(drops.toSet(), block.drops().toSet(), id)
        }
    }

    @Test
    fun `tools are mapped to their destroy speeds`() {
        assertEquals(7, ToolType.SHOVEL.destroySpeeds().size)
        assertEquals(2f, ToolType.PICKAXE.destroySpeeds().getValue("minecraft:wooden_pickaxe"))
        assertEquals(12f, ToolType.AXE.destroySpeeds().getValue("minecraft:golden_axe"))
        assertEquals(mapOf("minecraft:shears" to 5f), ToolType.SHEARS.destroySpeeds())
        assertTrue(ToolType.NONE.destroySpeeds().isEmpty())
    }

    @Test
    fun `air and grass have the expected behaviour`() {
        assertTrue(Blocks.AIR.isReplaceable)
        assertFalse(Blocks.AIR.isSolid)
        assertTrue(Blocks.AIR.drops().isEmpty())
        assertEquals(listOf(BlockDrop("minecraft:dirt")), Blocks.GRASS_BLOCK.drops())
        assertEquals(ToolType.SHOVEL, Blocks.GRASS_BLOCK.toolType)
    }

    @Test
    fun `a block cannot be registered twice`() {
        assertFailsWith<IllegalArgumentException> { registries.blocks.register(Blocks.AIR) }
    }
}
