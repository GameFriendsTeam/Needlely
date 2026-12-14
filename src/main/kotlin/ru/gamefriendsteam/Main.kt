package ru.gamefriendsteam

import org.slf4j.LoggerFactory
import ru.gamefriendsteam.config.ConfigLoader
import ru.gamefriendsteam.config.ServerConfig
import ru.gamefriendsteam.registry.Registries
import ru.gamefriendsteam.server.BuildInfo
import ru.gamefriendsteam.server.GAME_VERSION
import ru.gamefriendsteam.server.NeedlelyServer
import java.io.File
import java.util.Locale
import kotlin.system.exitProcess

private val log = LoggerFactory.getLogger("Main")
private val configFile = File("needlely.toml")

fun main(args: Array<String>) {
    val startedAt = System.nanoTime()
    printBanner(BuildInfo.load())
    try {
        val config = applyArguments(ConfigLoader.load(configFile), args)
        log.info("Config: {}", configFile.path)
        log.info("Port: {} (TCP and UDP), transport: NetherNet", config.port)
        log.info("Loading registries...")
        val server = NeedlelyServer(config, Registries.load())
        server.start()
        Runtime.getRuntime().addShutdownHook(Thread(server::close))
        log.info("Done! ({} s)", "%.2f".format(Locale.ROOT, (System.nanoTime() - startedAt) / 1e9))
        server.awaitClose()
    } catch (e: Exception) {
        log.error("Failed to start", e)
        exitProcess(1)
    }
}

private fun printBanner(build: BuildInfo) {
    log.info("=== Needlely ===")
    log.info("Version: {} (build {})", build.version, build.buildNumber)
    log.info("Git: {}/{}, commit {}", build.branch, build.tag, build.commit)
    log.info("Built: {}", build.buildTime)
    log.info("Minecraft: {}, protocol {}", GAME_VERSION, NeedlelyServer.CODEC.protocolVersion)
}

private fun applyArguments(config: ServerConfig, args: Array<String>): ServerConfig =
    args.fold(config) { current, arg ->
        when {
            arg == "--offline" -> current.copy(onlineMode = false)
            arg.startsWith("--port=") -> current.copy(port = arg.substringAfter('=').toInt())
            else -> current.also { log.warn("Unknown argument: {}", arg) }
        }
    }
