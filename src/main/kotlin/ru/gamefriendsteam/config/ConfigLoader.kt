package ru.gamefriendsteam.config

import com.electronwill.nightconfig.core.Config
import com.electronwill.nightconfig.toml.TomlParser
import java.io.File

object ConfigLoader {
    private val DEFAULT_TOML = """
        [server]
        motd = "Needlely"
        max-players = 20
        view-distance = 4

        [network]
        host = "0.0.0.0"
        port = 19132
        online-mode = true
    """.trimIndent() + "\n"

    fun load(file: File): ServerConfig {
        if (!file.exists()) file.writeText(DEFAULT_TOML)
        val toml = file.reader().use { TomlParser().parse(it) }
        val defaults = ServerConfig()
        return ServerConfig(
            host = toml.value("network.host", defaults.host),
            port = toml.number("network.port", defaults.port, 1..65535),
            motd = toml.value("server.motd", defaults.motd),
            maxPlayers = toml.number("server.max-players", defaults.maxPlayers, 1..10_000),
            onlineMode = toml.value("network.online-mode", defaults.onlineMode),
            maxViewDistance = toml.number("server.view-distance", defaults.maxViewDistance, 1..32),
        )
    }

    private inline fun <reified T : Any> Config.value(path: String, default: T): T {
        val value = get<Any?>(path) ?: return default
        return requireNotNull(value as? T) { "Config value '$path' must be a ${T::class.simpleName}" }
    }

    private fun Config.number(path: String, default: Int, range: IntRange): Int {
        val value = get<Any?>(path) ?: return default
        require((value is Int || value is Long) && (value as Number).toLong() in range.first..range.last) {
            "Config value '$path' must be a whole number from ${range.first} to ${range.last}"
        }
        return value.toInt()
    }
}
