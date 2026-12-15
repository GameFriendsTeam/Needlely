package ru.gamefriendsteam.network.protocol

import ru.gamefriendsteam.registry.EntityRegistry
import org.cloudburstmc.protocol.bedrock.packet.AvailableEntityIdentifiersPacket as BedrockAvailableEntityIdentifiersPacket

class AvailableEntityIdentifiersPacket(private val entities: EntityRegistry) : Packet {
    override fun toBedrock() = BedrockAvailableEntityIdentifiersPacket().also { it.identifiers = entities.identifiers }
}
