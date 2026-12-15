package ru.gamefriendsteam.network

import org.cloudburstmc.protocol.bedrock.BedrockServerSession
import org.cloudburstmc.protocol.bedrock.data.PacketCompressionAlgorithm
import org.cloudburstmc.protocol.bedrock.data.PlayerAuthInputData
import org.cloudburstmc.protocol.bedrock.data.definitions.ItemDefinition
import org.cloudburstmc.protocol.bedrock.packet.*
import org.cloudburstmc.protocol.common.PacketSignal
import org.cloudburstmc.protocol.common.SimpleDefinitionRegistry
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import ru.gamefriendsteam.NeedlelyServer
import ru.gamefriendsteam.network.nethernet.NetherNetPeer
import java.util.UUID

class PlayerConnection(
    private val server: NeedlelyServer,
    private val session: BedrockServerSession,
) : BedrockPacketHandler {
    private val peer = NetherNetPeer(session)
    private val chunks = PlayerChunks(
        session,
        server.generator,
        server.registries.biomes.id("plains"),
        server.config.maxViewDistance,
    )

    private var state = ConnectionState.NEW
    private var name = "?"
    private var joined = false
    private var spawned = false

    override fun handle(packet: RequestNetworkSettingsPacket): PacketSignal {
        if (state != ConnectionState.NEW) return kick("Unexpected packet")
        val expected = server.codec.protocolVersion
        session.codec = server.codec
        if (packet.protocolVersion != expected) {
            session.sendPacketImmediately(PlayStatusPacket().apply {
                status = if (packet.protocolVersion < expected) {
                    PlayStatusPacket.Status.LOGIN_FAILED_CLIENT_OLD
                } else {
                    PlayStatusPacket.Status.LOGIN_FAILED_SERVER_OLD
                }
            })
            return kick("Unsupported protocol ${packet.protocolVersion}, expected $expected")
        }
        session.sendPacketImmediately(NetworkSettingsPacket().apply {
            compressionThreshold = 1
            compressionAlgorithm = PacketCompressionAlgorithm.ZLIB
        })
        peer.enableCompression()
        state = ConnectionState.LOGIN
        return PacketSignal.HANDLED
    }

    override fun handle(packet: LoginPacket): PacketSignal {
        if (state != ConnectionState.LOGIN) return kick("Unexpected packet")
        try {
            val identity = Authenticator.authenticate(packet.authPayload, packet.clientJwt, server.config.onlineMode)
            name = identity.name

            identity.key?.let { key ->
                peer.identityMismatch(key)?.let { return kick("Login does not match the connection: $it") }
            }

            if (!server.players.tryAdd()) return kick("Server is full")
            joined = true

            startResourcePacks()
        } catch (e: LoginRejected) {
            return kick(e.message!!)
        } catch (e: Exception) {
            log.warn("Login rejected for {}", peer.address, e)
            return kick("Could not verify login")
        }
        return PacketSignal.HANDLED
    }

    private fun startResourcePacks() {
        state = ConnectionState.RESOURCE_PACKS
        session.sendPacket(PlayStatusPacket().apply { status = PlayStatusPacket.Status.LOGIN_SUCCESS })
        session.sendPacket(ResourcePacksInfoPacket().apply {
            worldTemplateId = UUID(0, 0)
            worldTemplateVersion = ""
        })
    }

    override fun handle(packet: ResourcePackClientResponsePacket): PacketSignal {
        if (state != ConnectionState.RESOURCE_PACKS) return kick("Unexpected packet")
        when (packet.status) {
            ResourcePackClientResponsePacket.Status.HAVE_ALL_PACKS ->
                session.sendPacket(ResourcePackStackPacket().apply { gameVersion = "*" })
            ResourcePackClientResponsePacket.Status.COMPLETED -> startGame()
            else -> return kick("Resource packs refused")
        }
        return PacketSignal.HANDLED
    }

    private fun startGame() {
        state = ConnectionState.PLAYING
        val helper = session.peer.codecHelper
        helper.blockDefinitions = server.registries.blockPalette.definitionRegistry()
        helper.itemDefinitions = SimpleDefinitionRegistry.builder<ItemDefinition>()
            .addAll(server.registries.items.definitions)
            .build()
        SpawnPackets.all(server.config, server.registries).forEach(session::sendPacket)
    }

    override fun handle(packet: RequestChunkRadiusPacket): PacketSignal {
        if (state != ConnectionState.PLAYING) return kick("Unexpected packet")
        chunks.setViewDistance(packet.radius)
        chunks.sendAroundCenter()
        if (!spawned) {
            spawned = true
            session.sendPacket(PlayStatusPacket().apply { status = PlayStatusPacket.Status.PLAYER_SPAWN })
        }
        return PacketSignal.HANDLED
    }

    override fun handle(packet: PlayerAuthInputPacket): PacketSignal {
        if (!spawned) return PacketSignal.HANDLED
        if (PlayerAuthInputData.START_FLYING in packet.inputData) {
            session.sendPacket(SpawnPackets.abilities(flying = true))
        }
        if (PlayerAuthInputData.STOP_FLYING in packet.inputData) {
            session.sendPacket(SpawnPackets.abilities(flying = false))
        }
        val position = packet.position
        if (position.y < FALL_LIMIT) {
            session.sendPacket(MovePlayerPacket().apply {
                runtimeEntityId = SpawnPackets.PLAYER_ID
                this.position = SpawnPackets.spawnPosition
                rotation = packet.rotation
                mode = MovePlayerPacket.Mode.TELEPORT
                teleportationCause = MovePlayerPacket.TeleportationCause.BEHAVIOR
                isOnGround = true
                tick = packet.tick
            })
            return PacketSignal.HANDLED
        }
        chunks.moveTo(position.x, position.z)
        return PacketSignal.HANDLED
    }

    override fun handle(packet: SetLocalPlayerAsInitializedPacket): PacketSignal {
        session.sendPacket(SpawnPackets.entityData())
        log.info("{} joined the server", name)
        return PacketSignal.HANDLED
    }

    override fun handlePacket(packet: BedrockPacket): PacketSignal {
        val signal = super.handlePacket(packet)
        return if (signal == PacketSignal.UNHANDLED) PacketSignal.HANDLED else signal
    }

    override fun onDisconnect(reason: CharSequence) {
        if (joined) {
            joined = false
            server.players.remove()
            log.info("{} disconnected: {}", name, reason)
        }
    }

    private fun kick(reason: String): PacketSignal {
        log.info("Disconnecting {} ({}): {}", name, peer.address, reason)
        peer.disconnect(reason)
        return PacketSignal.HANDLED
    }

    private companion object {
        val log: Logger = LoggerFactory.getLogger(PlayerConnection::class.java)
        const val FALL_LIMIT = -40f
    }
}
