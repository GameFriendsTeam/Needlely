package ru.gamefriendsteam.entity

import org.cloudburstmc.protocol.bedrock.data.GameType

enum class GameMode(
    val bedrockType: GameType,
    val canBuild: Boolean,
    val instantBreak: Boolean,
    val infiniteItems: Boolean,
) {
    SURVIVAL(GameType.SURVIVAL, canBuild = true, instantBreak = false, infiniteItems = false),
    CREATIVE(GameType.CREATIVE, canBuild = true, instantBreak = true, infiniteItems = true),
    ADVENTURE(GameType.ADVENTURE, canBuild = false, instantBreak = false, infiniteItems = false),
    SPECTATOR(GameType.SPECTATOR, canBuild = false, instantBreak = false, infiniteItems = true),
}
