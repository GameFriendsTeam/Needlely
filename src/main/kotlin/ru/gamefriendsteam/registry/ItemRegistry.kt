package ru.gamefriendsteam.registry

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import org.cloudburstmc.nbt.NbtList
import org.cloudburstmc.nbt.NbtMap
import org.cloudburstmc.nbt.NbtType
import org.cloudburstmc.protocol.bedrock.data.definitions.ItemDefinition
import org.cloudburstmc.protocol.bedrock.data.definitions.SimpleItemDefinition
import org.cloudburstmc.protocol.bedrock.data.inventory.ItemVersion

class ItemRegistry private constructor(val definitions: List<ItemDefinition>) {
    companion object {
        fun load(): ItemRegistry = ItemRegistry(
            readJsonMapping("items.json").getAsJsonArray("items").map { element ->
                val item = element.asJsonObject
                val componentBased = item["componentBased"].asBoolean
                SimpleItemDefinition(
                    item["name"].asString,
                    item["id"].asInt,
                    ItemVersion.valueOf(item["version"].asString.uppercase()),
                    componentBased,
                    if (componentBased) compound(item.getAsJsonObject("nbt")["value"]) else NbtMap.EMPTY,
                )
            },
        )

        private fun compound(value: JsonElement): NbtMap {
            val builder = NbtMap.builder()
            for ((key, node) in value.asJsonObject.entrySet()) {
                val tag = node as JsonObject
                builder[key] = tag(tag["type"].asString, tag["value"])
            }
            return builder.build()
        }

        private fun tag(type: String, value: JsonElement): Any = when (type) {
            "byte" -> value.asByte
            "short" -> value.asShort
            "int" -> value.asInt
            "float" -> value.asFloat
            "string" -> value.asString
            "compound" -> compound(value)
            "list" -> list(value.asJsonObject)
            else -> error("Unsupported NBT type: $type")
        }

        private fun list(node: JsonObject): NbtList<*> {
            val values = node.getAsJsonArray("value")
            return when (val type = node["type"].asString) {
                "compound" -> NbtList(NbtType.COMPOUND, values.map(::compound))
                "int" -> NbtList(NbtType.INT, values.map { it.asInt })
                "float" -> NbtList(NbtType.FLOAT, values.map { it.asFloat })
                "string" -> NbtList(NbtType.STRING, values.map { it.asString })
                "end" -> NbtList(NbtType.END)
                else -> error("Unsupported NBT list type: $type")
            }
        }
    }
}
