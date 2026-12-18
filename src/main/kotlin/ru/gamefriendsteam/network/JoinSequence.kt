package ru.gamefriendsteam.network

import ru.gamefriendsteam.ServerConfig
import ru.gamefriendsteam.entity.Player
import ru.gamefriendsteam.network.protocol.*
import ru.gamefriendsteam.registry.Registries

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
