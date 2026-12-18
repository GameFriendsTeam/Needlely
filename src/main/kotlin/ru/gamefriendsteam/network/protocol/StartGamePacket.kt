@file:Suppress("DEPRECATION")

package ru.gamefriendsteam.network.protocol

import org.cloudburstmc.math.vector.Vector2f
import org.cloudburstmc.math.vector.Vector3i
import org.cloudburstmc.nbt.NbtMap
import org.cloudburstmc.protocol.bedrock.data.*
import org.cloudburstmc.protocol.common.util.OptionalBoolean
import ru.gamefriendsteam.ServerConfig
import ru.gamefriendsteam.entity.GameMode
import ru.gamefriendsteam.level.generator.PlatformGenerator
import ru.gamefriendsteam.network.LocalPlayer
import java.util.UUID
import org.cloudburstmc.protocol.bedrock.packet.StartGamePacket as BedrockStartGamePacket

class StartGamePacket(private val config: ServerConfig, private val gameMode: GameMode) : Packet {
    override fun toBedrock() = BedrockStartGamePacket().apply {
        uniqueEntityId = LocalPlayer.ID
        runtimeEntityId = LocalPlayer.ID
        playerGameType = gameMode.bedrockType
        playerPosition = LocalPlayer.spawnPosition
        rotation = Vector2f.ZERO
        seed = 0
        spawnBiomeType = SpawnBiomeType.DEFAULT
        customBiomeName = ""
        dimensionId = 0
        generatorId = 2
        levelGameType = gameMode.bedrockType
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
}
