@file:Suppress("DEPRECATION")

package ru.gamefriendsteam.network

import org.cloudburstmc.math.vector.Vector2f
import org.cloudburstmc.math.vector.Vector3f
import org.cloudburstmc.math.vector.Vector3i
import org.cloudburstmc.nbt.NbtMap
import org.cloudburstmc.nbt.NbtType
import org.cloudburstmc.protocol.bedrock.data.*
import org.cloudburstmc.protocol.bedrock.data.command.CommandPermission
import org.cloudburstmc.protocol.bedrock.data.entity.EntityFlag
import org.cloudburstmc.protocol.bedrock.packet.*
import org.cloudburstmc.protocol.common.util.OptionalBoolean
import ru.gamefriendsteam.registry.Registries
import ru.gamefriendsteam.config.ServerConfig
import ru.gamefriendsteam.level.generator.PlatformGenerator
import java.util.UUID

object SpawnPackets {
    const val PLAYER_ID = 1L
    const val EYE_HEIGHT = 1.62f

    val spawnPosition: Vector3f = Vector3f.from(0.5f, PlatformGenerator.PLATFORM_Y + 1 + EYE_HEIGHT, 0.5f)

    fun all(config: ServerConfig, registries: Registries): List<BedrockPacket> = listOf(
        jigsawStructures(),
        VoxelShapesPacket().apply {
            shapes = emptyList()
            nameMap = emptyMap()
        },
        startGame(config),
        ItemComponentPacket().also { it.items.addAll(registries.items.definitions) },
        BiomeDefinitionListPacket().also { it.biomes = registries.biomes.definitions() },
        AvailableEntityIdentifiersPacket().also { it.identifiers = registries.entities.identifiers },
        CreativeContentPacket(),
        attributes(),
        abilities(flying = false),
        entityData(),
    )

    private fun jigsawStructures() = JigsawStructureDataPacket().apply {
        jigsawStructureDataTag = NbtMap.builder()
            .putList("processors", NbtType.COMPOUND, emptyList())
            .putList("template_pools", NbtType.COMPOUND, emptyList())
            .putList("jigsaws", NbtType.COMPOUND, emptyList())
            .putList("structure_sets", NbtType.COMPOUND, emptyList())
            .build()
    }

    fun startGame(config: ServerConfig) = StartGamePacket().apply {
        uniqueEntityId = PLAYER_ID
        runtimeEntityId = PLAYER_ID
        playerGameType = GameType.CREATIVE
        playerPosition = spawnPosition
        rotation = Vector2f.ZERO
        seed = 0
        spawnBiomeType = SpawnBiomeType.DEFAULT
        customBiomeName = ""
        dimensionId = 0
        generatorId = 2
        levelGameType = GameType.CREATIVE
        difficulty = 0
        defaultSpawn = Vector3i.from(0, PlatformGenerator.PLATFORM_Y + 1, 0)
        isAchievementsDisabled = true
        dayCycleStopTime = 6000
        gamerules.add(GameRuleData("dodaylightcycle", false))
        educationProductionId = ""
        isMultiplayerGame = true
        isBroadcastingToLan = true
        xblBroadcastMode = GamePublishSetting.PUBLIC
        platformBroadcastMode = GamePublishSetting.PUBLIC
        isCommandsEnabled = false
        defaultPlayerPermission = PlayerPermission.MEMBER
        serverChunkTickRange = config.maxViewDistance
        vanillaVersion = "*"
        forceExperimentalGameplay = OptionalBoolean.empty()
        chatRestrictionLevel = ChatRestrictionLevel.NONE
        levelId = "needlely"
        @Suppress("UsePropertyAccessSyntax")
        setLevelName(config.motd)
        premiumWorldTemplateId = ""
        authoritativeMovementMode = AuthoritativeMovementMode.SERVER_WITH_REWIND
        rewindHistorySize = 40
        isServerAuthoritativeBlockBreaking = true
        multiplayerCorrelationId = ""
        isInventoriesServerAuthoritative = true
        serverEngine = "Needlely"
        playerPropertyData = NbtMap.EMPTY
        worldTemplateId = UUID(0, 0)
        isBlockNetworkIdsHashed = true
        serverId = ""
        worldId = ""
        scenarioId = ""
        ownerId = ""
    }

    private fun attributes() = UpdateAttributesPacket().apply {
        runtimeEntityId = PLAYER_ID
        attributes = listOf(
            AttributeData("minecraft:health", 0f, 20f, 20f, 20f),
            AttributeData("minecraft:movement", 0f, Float.MAX_VALUE, 0.1f, 0.1f),
            AttributeData("minecraft:player.hunger", 0f, 20f, 20f, 20f),
        )
    }

    fun entityData() = SetEntityDataPacket().apply {
        runtimeEntityId = PLAYER_ID
        metadata.setFlag(EntityFlag.HAS_GRAVITY, true)
        metadata.setFlag(EntityFlag.HAS_COLLISION, true)
        metadata.setFlag(EntityFlag.BREATHING, true)
    }

    fun abilities(flying: Boolean) = UpdateAbilitiesPacket().apply {
        uniqueEntityId = PLAYER_ID
        playerPermission = PlayerPermission.MEMBER
        commandPermission = CommandPermission.ANY
        abilityLayers.add(
            AbilityLayer().apply {
                layerType = AbilityLayer.Type.BASE
                abilitiesSet.addAll(Ability.entries)
                abilityValues.addAll(
                    listOf(
                        Ability.MAY_FLY,
                        Ability.INVULNERABLE,
                        Ability.WALK_SPEED,
                        Ability.FLY_SPEED,
                        Ability.VERTICAL_FLY_SPEED,
                    ),
                )
                if (flying) abilityValues.add(Ability.FLYING)
                flySpeed = 0.05f
                verticalFlySpeed = 1f
                walkSpeed = 0.1f
            },
        )
    }
}
