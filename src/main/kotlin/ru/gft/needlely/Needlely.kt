package ru.gft.needlely

import org.cloudburstmc.protocol.bedrock.codec.BedrockCodec
import org.cloudburstmc.protocol.bedrock.codec.v2225.Bedrock_v2225
import org.slf4j.LoggerFactory
import ru.gft.needlely.level.Level
import ru.gft.needlely.level.generator.PlatformGenerator
import ru.gft.needlely.network.ItemDataMapper
import ru.gft.needlely.network.PlayerConnection
import ru.gft.needlely.network.PlayerVisibility
import ru.gft.needlely.network.nethernet.NetherNetServer
import ru.gft.needlely.registry.Registries
import java.io.File
import java.util.Locale
import kotlin.system.exitProcess

const val GAME_VERSION = "1.26.65"

private val CONFIG_FILE = File("needlely.toml")
private val mainLog = LoggerFactory.getLogger("Main")

class Needlely(val config: ServerConfig, val registries: Registries) : AutoCloseable {
    private val log = LoggerFactory.getLogger(Needlely::class.java)

    val codec: BedrockCodec = CODEC
    val level = Level(
        PlatformGenerator(),
        registries.blocks
    )
    val players = PlayerList(config.maxPlayers)
    val visibility = PlayerVisibility(players)
    val itemData = ItemDataMapper(registries.items, registries.blocks)

    private val network = NetherNetServer(
        config,
        players,
        codec.protocolVersion
    ) { session ->
        session.packetHandler = PlayerConnection(this, session)
    }

    fun start() {
        network.start()
        if (!config.onlineMode) {
            log.warn("Xbox authentication is disabled (online-mode = false): player names are not verified")
        }
    }

    fun awaitClose() = network.awaitClose()

    override fun close() = network.close()

    companion object {
        val CODEC: BedrockCodec = Bedrock_v2225.CODEC
    }
}

fun main() {
    val startedAt = System.nanoTime()
    printBanner(BuildInfo.load())
    try {
        val config = ConfigLoader.load(CONFIG_FILE)
        mainLog.info("Config: {}", CONFIG_FILE.path)
        mainLog.info("Port: {} (TCP and UDP), transport: NetherNet", config.port)
        mainLog.info("Loading registries...")
        val server = Needlely(config, Registries.load())
        server.start()
        Runtime.getRuntime().addShutdownHook(Thread(server::close))
        mainLog.info("Done! ({} s)", "%.2f".format(Locale.ROOT, (System.nanoTime() - startedAt) / 1e9))
        server.awaitClose()
    } catch (e: Exception) {
        mainLog.error("Failed to start", e)
        exitProcess(1)
    }
}

private fun printBanner(build: BuildInfo) {
    mainLog.info("=== Needlely ===")
    mainLog.info("Version: {} (build {})", build.version, build.buildNumber)
    mainLog.info("Git: {}/{}, commit {}", build.branch, build.tag, build.commit)
    mainLog.info("Built: {}", build.buildTime)
    mainLog.info("Minecraft: {}, protocol {}", GAME_VERSION, Needlely.CODEC.protocolVersion)
}
