package ru.gamefriendsteam.network.protocol

import org.cloudburstmc.protocol.bedrock.data.inventory.ContainerId
import ru.gamefriendsteam.inventory.PlayerInventory
import ru.gamefriendsteam.network.ItemDataMapper
import org.cloudburstmc.protocol.bedrock.packet.InventoryContentPacket as BedrockInventoryContentPacket

class InventoryContentPacket(
    private val inventory: PlayerInventory,
    private val mapper: ItemDataMapper,
) : Packet {
    override fun toBedrock() = BedrockInventoryContentPacket().also { packet ->
        packet.containerId = ContainerId.INVENTORY
        packet.contents = inventory.contents().map(mapper::toItemData)
    }
}
