package ru.gamefriendsteam.network

import ru.gamefriendsteam.ServerConfig
import ru.gamefriendsteam.entity.GameMode
import ru.gamefriendsteam.network.protocol.*
import ru.gamefriendsteam.registry.Registries

object JoinSequence {
    fun packets(config: ServerConfig, registries: Registries, gameMode: GameMode): List<Packet> = listOf(
        JigsawStructureDataPacket,
        VoxelShapesPacket,
        StartGamePacket(config, gameMode),
        ItemComponentPacket(registries.items),
        BiomeDefinitionListPacket(registries.biomes),
        AvailableEntityIdentifiersPacket(registries.entities),
        CreativeContentPacket,
        UpdateAttributesPacket.localPlayer(),
        UpdateAbilitiesPacket(flying = false),
        SetEntityDataPacket.localPlayer(),
    )
}
