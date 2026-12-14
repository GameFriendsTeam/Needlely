package ru.gamefriendsteam.registry

import org.cloudburstmc.protocol.bedrock.data.biome.BiomeDefinitionData
import org.cloudburstmc.protocol.bedrock.data.biome.BiomeDefinitions
import java.awt.Color

class BiomeRegistry private constructor(
    private val ids: Map<String, Int>,
    private val data: Map<String, BiomeDefinitionData>,
) {
    val size: Int get() = data.size

    fun id(name: String): Int = requireNotNull(ids[name]) { "Unknown biome: $name" }

    fun definitions() = BiomeDefinitions(LinkedHashMap(data))

    companion object {
        fun load(): BiomeRegistry {
            val ids = HashMap<String, Int>()
            val data = LinkedHashMap<String, BiomeDefinitionData>()
            for (element in readJsonMapping("biomes.json").getAsJsonArray("biomes")) {
                val biome = element.asJsonObject
                val name = biome["name"].asString
                val definition = biome.getAsJsonObject("definition")
                ids[name] = biome["id"].asInt
                data[name] = BiomeDefinitionData(
                    null,
                    definition["temperature"].asFloat,
                    definition["downfall"].asFloat,
                    0f,
                    definition["depth"].asFloat,
                    definition["scale"].asFloat,
                    Color(definition["mapWaterColor"].asInt, true),
                    definition["rain"].asBoolean,
                    definition.getAsJsonArray("tags")?.map { it.asString },
                    null,
                )
            }
            return BiomeRegistry(ids, data)
        }
    }
}
