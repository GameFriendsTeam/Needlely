package ru.gft.needlely.network.protocol

import ru.gft.needlely.registry.BiomeRegistry
import org.cloudburstmc.protocol.bedrock.packet.BiomeDefinitionListPacket as BedrockBiomeDefinitionListPacket

class BiomeDefinitionListPacket(private val biomes: BiomeRegistry) : Packet {
    override fun toBedrock() = BedrockBiomeDefinitionListPacket().also { it.biomes = biomes.definitions() }
}
