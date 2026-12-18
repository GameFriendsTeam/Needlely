package ru.gamefriendsteam.entity

import org.cloudburstmc.protocol.bedrock.data.GameType

enum class GameMode(val bedrockType: GameType) {
    SURVIVAL(GameType.SURVIVAL),
    CREATIVE(GameType.CREATIVE),
    ADVENTURE(GameType.ADVENTURE),
    SPECTATOR(GameType.SPECTATOR),
}
