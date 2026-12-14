package ru.gamefriendsteam.network

import org.cloudburstmc.math.vector.Vector3i
import org.cloudburstmc.protocol.common.util.Zlib
import org.cloudburstmc.netty.util.nethernet.TransportIdentityBinding
import org.cloudburstmc.protocol.bedrock.netty.codec.compression.SimpleCompressionStrategy
import org.cloudburstmc.protocol.bedrock.netty.codec.compression.ZlibCompression
import org.cloudburstmc.protocol.bedrock.BedrockServerSession
import org.cloudburstmc.protocol.bedrock.data.PacketCompressionAlgorithm
import org.cloudburstmc.protocol.bedrock.data.PlayerAuthInputData
import org.cloudburstmc.protocol.bedrock.packet.*
import org.cloudburstmc.protocol.common.PacketSignal
import org.slf4j.LoggerFactory
import org.slf4j.Logger
import ru.gamefriendsteam.server.NeedlelyServer
import kotlin.math.floor

class PlayerConnection(
    private val server: NeedlelyServer,
    private val session: BedrockServerSession,
) : BedrockPacketHandler {
    private enum class State { NEW, LOGIN, RESOURCE_PACKS, PLAYING }

    private var state = State.NEW
    private var name = "?"
    private var joined = false
    private var spawned = false
    private var viewDistance = 0
    private var center: Pair<Int, Int>? = null
    private val sentChunks = HashSet<Pair<Int, Int>>()

    override fun handle(packet: RequestNetworkSettingsPacket): PacketSignal {
        if (state != State.NEW) return kick("Unexpected packet")
        val expected = server.codec.protocolVersion
        if (packet.protocolVersion != expected) {
            session.codec = server.codec
            session.sendPacketImmediately(PlayStatusPacket().apply {
                status = if (packet.protocolVersion < expected) {
                    PlayStatusPacket.Status.LOGIN_FAILED_CLIENT_OLD
                } else {
                    PlayStatusPacket.Status.LOGIN_FAILED_SERVER_OLD
                }
            })
            return kick("Unsupported protocol ${packet.protocolVersion}, expected $expected")
        }
        session.codec = server.codec
        session.sendPacketImmediately(NetworkSettingsPacket().apply {
            compressionThreshold = 1
            compressionAlgorithm = PacketCompressionAlgorithm.ZLIB
        })
        session.peer.setCompression(SimpleCompressionStrategy(ZlibCompression(Zlib.RAW)))
        state = State.LOGIN
        return PacketSignal.HANDLED
    }

    override fun handle(packet: LoginPacket): PacketSignal {
        if (state != State.LOGIN) return kick("Unexpected packet")
        try {
            val identity = Authenticator.authenticate(packet.authPayload, packet.clientJwt, server.config.onlineMode)
            name = identity.name

            val key = identity.key
            if (key != null) {
                TransportIdentityBinding.mismatch(session.peer.channel, key)
                    ?.let { return kick("Login does not match the connection: $it") }
            }

            if (!server.tryJoin()) return kick("Server is full")
            joined = true

            startResourcePacks()
        } catch (e: LoginRejected) {
            return kick(e.message!!)
        } catch (e: Exception) {
            log.warn("Login rejected for {}", session.socketAddress, e)
            return kick("Could not verify login")
        }
        return PacketSignal.HANDLED
    }

    private fun startResourcePacks() {
        state = State.RESOURCE_PACKS
        session.sendPacket(PlayStatusPacket().apply { status = PlayStatusPacket.Status.LOGIN_SUCCESS })
        session.sendPacket(ResourcePacksInfoPacket().apply {
            worldTemplateId = java.util.UUID(0, 0)
            worldTemplateVersion = ""
        })
    }

    override fun handle(packet: ResourcePackClientResponsePacket): PacketSignal {
        if (state != State.RESOURCE_PACKS) return kick("Unexpected packet")
        when (packet.status) {
            ResourcePackClientResponsePacket.Status.HAVE_ALL_PACKS ->
                session.sendPacket(ResourcePackStackPacket().apply { gameVersion = "*" })
            ResourcePackClientResponsePacket.Status.COMPLETED -> startGame()
            else -> return kick("Resource packs refused")
        }
        return PacketSignal.HANDLED
    }

    private fun startGame() {
        state = State.PLAYING
        val helper = session.peer.codecHelper
        helper.blockDefinitions = server.registries.blockPalette.definitionRegistry()
        helper.itemDefinitions = org.cloudburstmc.protocol.common.SimpleDefinitionRegistry
            .builder<org.cloudburstmc.protocol.bedrock.data.definitions.ItemDefinition>()
            .addAll(server.registries.items.definitions)
            .build()
        SpawnPackets.all(server.config, server.registries).forEach(session::sendPacket)
    }

    override fun handle(packet: RequestChunkRadiusPacket): PacketSignal {
        if (state != State.PLAYING) return kick("Unexpected packet")
        viewDistance = packet.radius.coerceIn(1, server.config.maxViewDistance)
        session.sendPacket(ChunkRadiusUpdatedPacket().apply { radius = viewDistance })
        val (x, z) = center ?: (0 to 0)
        sendChunks(x, z)
        if (!spawned) {
            spawned = true
            session.sendPacket(PlayStatusPacket().apply { status = PlayStatusPacket.Status.PLAYER_SPAWN })
        }
        return PacketSignal.HANDLED
    }

    private fun sendChunks(centerX: Int, centerZ: Int) {
        center = centerX to centerZ
        session.sendPacket(NetworkChunkPublisherUpdatePacket().apply {
            position = Vector3i.from(centerX shl 4, 0, centerZ shl 4)
            radius = viewDistance shl 4
        })
        val wanted = HashSet<Pair<Int, Int>>()
        for (dx in -viewDistance..viewDistance) {
            for (dz in -viewDistance..viewDistance) {
                wanted += (centerX + dx) to (centerZ + dz)
            }
        }
        sentChunks.retainAll(wanted)
        val biome = server.registries.biomes.id("plains")
        for ((x, z) in wanted) {
            if (!sentChunks.add(x to z)) continue
            val chunk = server.generator.generate(x, z)
            session.sendPacket(LevelChunkPacket().apply {
                chunkX = x
                chunkZ = z
                dimension = 0
                subChunksLength = chunk.sectionsToSend
                data = chunk.serialize(biome)
            })
        }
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
        val x = floor(position.x).toInt() shr 4
        val z = floor(position.z).toInt() shr 4
        if (center != x to z) sendChunks(x, z)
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
            server.leave()
            log.info("{} disconnected: {}", name, reason)
        }
    }

    private fun kick(reason: String): PacketSignal {
        log.info("Disconnecting {} ({}): {}", name, session.socketAddress, reason)
        session.disconnect(reason)
        return PacketSignal.HANDLED
    }

    private companion object {
        val log: Logger = LoggerFactory.getLogger(PlayerConnection::class.java)
        const val FALL_LIMIT = -40f
    }
}
