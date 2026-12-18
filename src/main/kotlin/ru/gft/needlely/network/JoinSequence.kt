package ru.gft.needlely.network

import ru.gft.needlely.ServerConfig
import ru.gft.needlely.entity.Player
import ru.gft.needlely.network.protocol.*
import ru.gft.needlely.registry.Registries

object JoinSequence {
    fun packets(config: ServerConfig, registries: Registries, player: Player): List<Packet> = listOf(
        JigsawStructureDataPacket,
        VoxelShapesPacket,
        StartGamePacket(config, player),
        ItemComponentPacket(registries.items),
        BiomeDefinitionListPacket(registries.biomes),
        AvailableEntityIdentifiersPacket(registries.entities),
        CreativeContentPacket,
        UpdateAttributesPacket.forPlayer(player.id),
        UpdateAbilitiesPacket(player.id, flying = false),
        SetEntityDataPacket.forPlayer(player.id),
    )
}
