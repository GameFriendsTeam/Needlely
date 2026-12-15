package ru.gamefriendsteam.network.nethernet

import io.netty.bootstrap.ServerBootstrap
import io.netty.channel.Channel
import io.netty.channel.nio.NioEventLoopGroup
import org.cloudburstmc.netty.channel.nethernet.NetherNetChannelFactory
import org.cloudburstmc.netty.channel.nethernet.signaling.NetherNetHTTPServerSignaling
import org.cloudburstmc.netty.channel.nethernet.signaling.PongData
import org.cloudburstmc.netty.util.nethernet.OperatorIdentity
import org.cloudburstmc.netty.util.nethernet.TokenTrust
import org.cloudburstmc.protocol.bedrock.BedrockServerSession
import org.cloudburstmc.protocol.bedrock.util.EncryptionUtils
import org.slf4j.LoggerFactory
import ru.gamefriendsteam.GAME_VERSION
import ru.gamefriendsteam.PlayerList
import ru.gamefriendsteam.ServerConfig

class NetherNetServer(
    private val config: ServerConfig,
    private val players: PlayerList,
    private val protocolVersion: Int,
    private val onSession: (BedrockServerSession) -> Unit,
) : AutoCloseable {
    private val log = LoggerFactory.getLogger(NetherNetServer::class.java)
    private val group = NioEventLoopGroup()
    private var channel: Channel? = null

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
            .childHandler(NetherNetInitializer(onSession))
            .bind(config.host, config.port)
            .syncUninterruptibly()
            .channel()

        log.info("Network started on {}:{}", config.host, config.port)
    }

    fun awaitClose() {
        channel?.closeFuture()?.syncUninterruptibly()
    }

    override fun close() {
        channel?.close()?.syncUninterruptibly()
        group.shutdownGracefully().syncUninterruptibly()
    }

    private fun loadMojangKeys() {
        try {
            EncryptionUtils.getMojangPublicKey()
        } catch (e: LinkageError) {
            group.shutdownGracefully()
            throw IllegalStateException(
                "Cannot reach Mojang servers. Set online-mode = false in needlely.toml to run without internet",
                e,
            )
        }
    }

    private fun status(): PongData = PongData.Builder()
        .setServerName(config.motd)
        .setLevelName("Needlely")
        .setProtocol(protocolVersion)
        .setVersion(GAME_VERSION)
        .setGameType(1)
        .setPlayerCount(players.size)
        .setMaxPlayerCount(config.maxPlayers)
        .setOnlineAuth(config.onlineMode)
        .setSelfSignedAuth(!config.onlineMode)
        .build()
}
