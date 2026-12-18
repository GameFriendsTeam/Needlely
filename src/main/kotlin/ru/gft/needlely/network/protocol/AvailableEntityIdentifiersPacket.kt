package ru.gft.needlely.network.protocol

import ru.gft.needlely.registry.EntityRegistry
import org.cloudburstmc.protocol.bedrock.packet.AvailableEntityIdentifiersPacket as BedrockAvailableEntityIdentifiersPacket

class AvailableEntityIdentifiersPacket(private val entities: EntityRegistry) : Packet {
    override fun toBedrock() = BedrockAvailableEntityIdentifiersPacket().also { it.identifiers = entities.identifiers }
}
