package ru.gamefriendsteam

import io.netty.bootstrap.ServerBootstrap
import io.netty.channel.Channel
import io.netty.channel.nio.NioEventLoopGroup
import org.cloudburstmc.netty.channel.nethernet.NetherNetChannelFactory
import org.cloudburstmc.netty.channel.nethernet.signaling.NetherNetHTTPServerSignaling
import org.cloudburstmc.netty.channel.nethernet.signaling.PongData
import org.cloudburstmc.netty.util.nethernet.OperatorIdentity
import org.cloudburstmc.netty.util.nethernet.TokenTrust
import org.cloudburstmc.protocol.bedrock.codec.v2225.Bedrock_v2225
import org.cloudburstmc.protocol.bedrock.codec.BedrockCodec
import org.cloudburstmc.protocol.bedrock.util.EncryptionUtils
import org.slf4j.LoggerFactory
import ru.gamefriendsteam.network.NetherNetInitializer
import ru.gamefriendsteam.network.PlayerConnection
import ru.gamefriendsteam.registry.Registries
import ru.gamefriendsteam.level.generator.PlatformGenerator
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import kotlin.system.exitProcess

const val GAME_VERSION = "1.26.65"

private val CONFIG_FILE = File("needlely.toml")
private val mainLog = LoggerFactory.getLogger("Main")

class NeedlelyServer(val config: ServerConfig, val registries: Registries) : AutoCloseable {
    private val log = LoggerFactory.getLogger(NeedlelyServer::class.java)
    private val group = NioEventLoopGroup()
    private val players = AtomicInteger()
    private var channel: Channel? = null

    val codec: BedrockCodec = CODEC
    val generator = PlatformGenerator()

    fun start() {
        if (config.onlineMode) loadMojangKeys()

        val signaling = NetherNetHTTPServerSignaling.Builder()
            .setIdentity(OperatorIdentity.fromPemOrCreate(config.identityFile, config.motd))
            .setTokenTrust(if (config.onlineMode) TokenTrust.MINECRAFT_AUTH else TokenTrust.ANY)
            .setMotdProvider { _, _, _ -> status() }
            .build()

        channel = ServerBootstrap()
            .group(group)
            .channelFactory(NetherNetChannelFactory.server(signaling))
            .childHandler(NetherNetInitializer { session ->
                session.packetHandler = PlayerConnection(this, session)
            })
            .bind(config.host, config.port)
            .syncUninterruptibly()
            .channel()

        log.info("Network started on {}:{}", config.host, config.port)
        if (!config.onlineMode) log.warn("Xbox authentication is disabled (online-mode = false): player names are not verified")
    }

    private fun loadMojangKeys() {
        try {
            EncryptionUtils.getMojangPublicKey()
        } catch (e: LinkageError) {
            group.shutdownGracefully()
            throw IllegalStateException("Cannot reach Mojang servers. Set online-mode = false in needlely.toml to run without internet", e)
        }
    }

    fun tryJoin(): Boolean {
        if (players.incrementAndGet() > config.maxPlayers) {
            players.decrementAndGet()
            return false
        }
        return true
    }

    fun leave() {
        players.decrementAndGet()
    }

    private fun status(): PongData = PongData.Builder()
        .setServerName(config.motd)
        .setLevelName("Needlely")
        .setProtocol(codec.protocolVersion)
        .setVersion(GAME_VERSION)
        .setGameType(1)
        .setPlayerCount(players.get())
        .setMaxPlayerCount(config.maxPlayers)
        .setOnlineAuth(config.onlineMode)
        .setSelfSignedAuth(!config.onlineMode)
        .build()

    fun awaitClose() {
        channel?.closeFuture()?.syncUninterruptibly()
    }

    override fun close() {
        channel?.close()?.syncUninterruptibly()
        group.shutdownGracefully().syncUninterruptibly()
    }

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
        val server = NeedlelyServer(config, Registries.load())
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
    mainLog.info("Minecraft: {}, protocol {}", GAME_VERSION, NeedlelyServer.CODEC.protocolVersion)
}
