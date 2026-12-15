package ru.gamefriendsteam.network.protocol

import ru.gamefriendsteam.registry.ItemRegistry
import org.cloudburstmc.protocol.bedrock.packet.ItemComponentPacket as BedrockItemComponentPacket

class ItemComponentPacket(private val items: ItemRegistry) : Packet {
    override fun toBedrock() = BedrockItemComponentPacket().also { it.items.addAll(items.definitions) }
}
