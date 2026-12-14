package ru.gamefriendsteam.registry

import org.cloudburstmc.nbt.NbtMap
import org.cloudburstmc.nbt.NbtType

class EntityRegistry private constructor(val identifiers: NbtMap) {
    val size: Int get() = identifiers.getList("idlist", NbtType.COMPOUND).size

    companion object {
        fun load(): EntityRegistry {
            val entries = readJsonMapping("entities.json").getAsJsonArray("entities").map { element ->
                val entity = element.asJsonObject
                NbtMap.builder()
                    .putString("id", entity["name"].asString)
                    .putInt("rid", entity["id"].asInt)
                    .putBoolean("hasspawnegg", entity["hasSpawnEgg"].asBoolean)
                    .putBoolean("summonable", entity["summonable"].asBoolean)
                    .build()
            }
            return EntityRegistry(NbtMap.builder().putList("idlist", NbtType.COMPOUND, entries).build())
        }
    }
}
