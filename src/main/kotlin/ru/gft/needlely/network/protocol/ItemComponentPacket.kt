package ru.gft.needlely.network.protocol

import ru.gft.needlely.registry.ItemRegistry
import org.cloudburstmc.protocol.bedrock.packet.ItemComponentPacket as BedrockItemComponentPacket

class ItemComponentPacket(private val items: ItemRegistry) : Packet {
    override fun toBedrock() = BedrockItemComponentPacket().also { it.items.addAll(items.definitions) }
}
