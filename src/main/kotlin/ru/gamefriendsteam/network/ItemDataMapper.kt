package ru.gamefriendsteam.network

import org.cloudburstmc.protocol.bedrock.data.inventory.ItemData
import ru.gamefriendsteam.item.ItemStack
import ru.gamefriendsteam.registry.BlockRegistry
import ru.gamefriendsteam.registry.ItemRegistry

class ItemDataMapper(private val items: ItemRegistry, private val blocks: BlockRegistry) {
    fun toItemData(stack: ItemStack?): ItemData {
        if (stack == null) return ItemData.AIR
        return ItemData.builder()
            .definition(items[stack.identifier])
            .count(stack.count)
            .blockDefinition(blocks.byItem(stack.identifier)?.definition)
            .usingNetId(true)
            .netId(stack.networkId)
            .build()
    }
}
