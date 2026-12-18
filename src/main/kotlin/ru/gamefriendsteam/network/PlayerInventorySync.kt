package ru.gamefriendsteam.network

import org.cloudburstmc.protocol.bedrock.BedrockServerSession
import ru.gamefriendsteam.inventory.PlayerInventory
import ru.gamefriendsteam.network.protocol.InventoryContentPacket
import ru.gamefriendsteam.network.protocol.ItemStackResponsePacket
import ru.gamefriendsteam.network.protocol.PlayerHotbarPacket
import ru.gamefriendsteam.network.protocol.send

class PlayerInventorySync(
    private val session: BedrockServerSession,
    private val inventory: PlayerInventory,
    private val mapper: ItemDataMapper,
) {
    fun sendAll() {
        session.send(InventoryContentPacket(inventory, mapper))
        session.send(PlayerHotbarPacket(inventory.heldSlot))
    }

    fun select(slot: Int) {
        if (!inventory.select(slot)) sendAll()
    }

    fun reject(requestIds: Collection<Int>) {
        if (requestIds.isNotEmpty()) session.send(ItemStackResponsePacket.rejected(requestIds))
    }
}
