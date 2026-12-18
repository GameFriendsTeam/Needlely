package ru.gamefriendsteam.network.protocol

import org.cloudburstmc.protocol.bedrock.data.inventory.itemstack.response.ItemStackResponse
import org.cloudburstmc.protocol.bedrock.data.inventory.itemstack.response.ItemStackResponseStatus
import org.cloudburstmc.protocol.bedrock.packet.ItemStackResponsePacket as BedrockItemStackResponsePacket

class ItemStackResponsePacket private constructor(private val responses: List<ItemStackResponse>) : Packet {
    override fun toBedrock() = BedrockItemStackResponsePacket().also { it.entries.addAll(responses) }

    companion object {
        fun rejected(requestIds: Collection<Int>) = ItemStackResponsePacket(
            requestIds.map { ItemStackResponse(ItemStackResponseStatus.ERROR, it, emptyList()) },
        )
    }
}
