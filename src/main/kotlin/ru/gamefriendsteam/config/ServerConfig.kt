package ru.gamefriendsteam.config

import java.io.File

data class ServerConfig(
    val host: String = "0.0.0.0",
    val port: Int = 19132,
    val motd: String = "Needlely",
    val maxPlayers: Int = 20,
    val onlineMode: Boolean = true,
    val maxViewDistance: Int = 4,
    val identityFile: File = File("identity.pem"),
)
