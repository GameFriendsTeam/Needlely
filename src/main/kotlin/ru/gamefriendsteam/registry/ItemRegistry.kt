package ru.gamefriendsteam.registry

import org.cloudburstmc.nbt.NbtMap
import org.cloudburstmc.protocol.bedrock.data.definitions.ItemDefinition
import org.cloudburstmc.protocol.bedrock.data.definitions.SimpleItemDefinition
import org.cloudburstmc.protocol.bedrock.data.inventory.ItemVersion

class ItemRegistry private constructor(val definitions: List<ItemDefinition>) {
    private val byIdentifier: Map<String, ItemDefinition> = definitions.associateBy { it.identifier }

    operator fun get(identifier: String): ItemDefinition =
        requireNotNull(byIdentifier[identifier]) { "Unknown item: $identifier" }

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
                    if (componentBased) TypedNbt.compound(item.getAsJsonObject("nbt")["value"]) else NbtMap.EMPTY,
                )
            },
        )
    }
}
