package ru.gamefriendsteam.server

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
import ru.gamefriendsteam.config.ServerConfig
import ru.gamefriendsteam.level.generator.PlatformGenerator
import java.util.concurrent.atomic.AtomicInteger

const val GAME_VERSION = "1.26.65"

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
        if (!config.onlineMode) log.warn("Xbox authentication is disabled (--offline): player names are not verified")
    }

    private fun loadMojangKeys() {
        try {
            EncryptionUtils.getMojangPublicKey()
        } catch (e: LinkageError) {
            group.shutdownGracefully()
            throw IllegalStateException("Cannot reach Mojang servers. Use --offline to run without internet", e)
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
