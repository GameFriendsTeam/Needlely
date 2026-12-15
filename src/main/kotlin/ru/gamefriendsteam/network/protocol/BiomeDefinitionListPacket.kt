package ru.gamefriendsteam.network.protocol

import ru.gamefriendsteam.registry.BiomeRegistry
import org.cloudburstmc.protocol.bedrock.packet.BiomeDefinitionListPacket as BedrockBiomeDefinitionListPacket

class BiomeDefinitionListPacket(private val biomes: BiomeRegistry) : Packet {
    override fun toBedrock() = BedrockBiomeDefinitionListPacket().also { it.biomes = biomes.definitions() }
}
