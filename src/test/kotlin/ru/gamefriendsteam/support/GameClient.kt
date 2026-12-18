package ru.gamefriendsteam.support

import io.netty.bootstrap.Bootstrap
import io.netty.channel.Channel
import io.netty.channel.nio.NioEventLoopGroup
import org.cloudburstmc.netty.channel.nethernet.NetherNetChannelFactory
import org.cloudburstmc.netty.channel.nethernet.config.NetherChannelOption
import org.cloudburstmc.netty.channel.nethernet.signaling.NetherNetHTTPClientSignaling
import org.cloudburstmc.netty.util.nethernet.OperatorIdentity
import org.cloudburstmc.protocol.bedrock.BedrockClientSession
import org.cloudburstmc.protocol.bedrock.PacketDirection
import org.cloudburstmc.protocol.bedrock.codec.v2225.Bedrock_v2225
import org.cloudburstmc.protocol.bedrock.data.EncodingSettings
import org.cloudburstmc.protocol.bedrock.data.auth.AuthType
import org.cloudburstmc.protocol.bedrock.data.auth.CertificateChainPayload
import org.cloudburstmc.protocol.bedrock.netty.codec.compression.SimpleCompressionStrategy
import org.cloudburstmc.protocol.bedrock.netty.codec.compression.ZlibCompression
import org.cloudburstmc.protocol.bedrock.netty.codec.packet.BedrockPacketCodec
import org.cloudburstmc.protocol.bedrock.netty.codec.packet.BedrockPacketCodec_v3
import org.cloudburstmc.protocol.bedrock.netty.initializer.BedrockClientInitializer
import org.cloudburstmc.math.vector.Vector2f
import org.cloudburstmc.math.vector.Vector3f
import org.cloudburstmc.math.vector.Vector3i
import org.cloudburstmc.protocol.bedrock.data.ClientPlayMode
import org.cloudburstmc.protocol.bedrock.data.InputInteractionModel
import org.cloudburstmc.protocol.bedrock.data.InputMode
import org.cloudburstmc.protocol.bedrock.data.PlayerActionType
import org.cloudburstmc.protocol.bedrock.data.PlayerAuthInputData
import org.cloudburstmc.protocol.bedrock.data.PlayerBlockActionData
import org.cloudburstmc.protocol.bedrock.data.inventory.ItemData
import org.cloudburstmc.protocol.bedrock.data.inventory.transaction.InventoryTransactionType
import org.cloudburstmc.protocol.bedrock.data.inventory.transaction.ItemUseTransaction
import org.cloudburstmc.protocol.bedrock.packet.BedrockPacket
import org.cloudburstmc.protocol.bedrock.packet.InventoryTransactionPacket
import org.cloudburstmc.protocol.bedrock.packet.PlayerAuthInputPacket
import org.cloudburstmc.protocol.bedrock.packet.BedrockPacketHandler
import org.cloudburstmc.protocol.bedrock.packet.LevelChunkPacket
import org.cloudburstmc.protocol.bedrock.packet.LoginPacket
import org.cloudburstmc.protocol.bedrock.packet.NetworkSettingsPacket
import org.cloudburstmc.protocol.bedrock.packet.PlayStatusPacket
import org.cloudburstmc.protocol.bedrock.packet.RequestChunkRadiusPacket
import org.cloudburstmc.protocol.bedrock.packet.RequestNetworkSettingsPacket
import org.cloudburstmc.protocol.bedrock.packet.ResourcePackClientResponsePacket
import org.cloudburstmc.protocol.bedrock.packet.ResourcePackStackPacket
import org.cloudburstmc.protocol.bedrock.packet.ResourcePacksInfoPacket
import org.cloudburstmc.protocol.bedrock.packet.SetLocalPlayerAsInitializedPacket
import org.cloudburstmc.protocol.bedrock.packet.StartGamePacket
import org.cloudburstmc.protocol.bedrock.packet.UpdateBlockPacket
import org.cloudburstmc.protocol.common.PacketSignal
import org.cloudburstmc.protocol.common.util.Zlib
import org.jose4j.json.JsonUtil
import org.jose4j.jws.JsonWebSignature
import ru.gamefriendsteam.TestData
import ru.gamefriendsteam.blocks.Blocks
import ru.gamefriendsteam.network.LocalPlayer
import ru.gamefriendsteam.network.nethernet.addNetherNetFraming
import ru.gamefriendsteam.readBlocks
import java.net.InetSocketAddress
import java.security.KeyPairGenerator
import java.security.spec.ECGenParameterSpec
import java.util.Base64
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit

class GameClient(
    private val port: Int,
    private val protocol: Int = Bedrock_v2225.CODEC.protocolVersion,
) : AutoCloseable {
    private val keys = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp384r1")) }.generateKeyPair()
    private val group = NioEventLoopGroup()
    private val received = CopyOnWriteArrayList<BedrockPacket>()
    private val outcome = CompletableFuture<String>()
    private val ready = CompletableFuture<BedrockClientSession>()
    private var channel: Channel? = null

    val blocks = ConcurrentHashMap<Triple<Int, Int, Int>, Int>()

    @Volatile
    private var position: Vector3f = LocalPlayer.spawnPosition

    fun connect(): String {
        val identity = OperatorIdentity(keys.private, keys.public, null, "test").forPlayer("1", "Tester")
        channel = Bootstrap()
            .channelFactory(NetherNetChannelFactory.client(::NetherNetHTTPClientSignaling))
            .group(group)
            .option(NetherChannelOption.NETHER_CLIENT_IDENTITY, identity)
            .handler(object : BedrockClientInitializer() {
                override fun preInitChannel(channel: Channel) {
                    channel.attr(PacketDirection.ATTRIBUTE).set(PacketDirection.SERVER_BOUND)
                    addNetherNetFraming(channel)
                }

                override fun initPacketCodec(channel: Channel) {
                    channel.pipeline().addLast(BedrockPacketCodec.NAME, BedrockPacketCodec_v3())
                }

                override fun initSession(session: BedrockClientSession) {
                    session.codec = Bedrock_v2225.CODEC
                    val helper = session.peer.codecHelper
                    helper.encodingSettings = EncodingSettings.CLIENT
                    helper.blockDefinitions = TestData.registries.blockPalette.definitionRegistry()
                    helper.itemDefinitions = org.cloudburstmc.protocol.common.SimpleDefinitionRegistry
                        .builder<org.cloudburstmc.protocol.bedrock.data.definitions.ItemDefinition>()
                        .addAll(TestData.registries.items.definitions)
                        .build()
                    session.packetHandler = Handler(session)
                    ready.complete(session)
                }
            })
            .connect(InetSocketAddress("127.0.0.1", port))
            .syncUninterruptibly()
            .channel()
        session().sendPacketImmediately(RequestNetworkSettingsPacket().apply { protocolVersion = protocol })
        return outcome.get(20, TimeUnit.SECONDS)
    }

    fun send(packet: BedrockPacket) = session().sendPacket(packet)

    fun sendBlockAction(action: PlayerActionType, x: Int, y: Int, z: Int, face: Int = 1) {
        send(authInput(PlayerAuthInputData.PERFORM_BLOCK_ACTIONS).also {
            it.playerActions.add(PlayerBlockActionData().apply {
                this.action = action
                blockPosition = Vector3i.from(x, y, z)
                this.face = face
            })
        })
    }

    fun sendMove(position: Vector3f) {
        this.position = position
        send(authInput())
    }

    fun placeBlock(x: Int, y: Int, z: Int, face: Int, hotbarSlot: Int = 0) {
        send(InventoryTransactionPacket().apply {
            transactionType = InventoryTransactionType.ITEM_USE
            actionType = 0
            blockPosition = Vector3i.from(x, y, z)
            blockFace = face
            this.hotbarSlot = hotbarSlot
            itemInHand = ItemData.AIR
            playerPosition = LocalPlayer.spawnPosition
            clickPosition = Vector3f.from(0.5f, 1f, 0.5f)
            blockDefinition = Blocks.GRASS_BLOCK.definition
            triggerType = ItemUseTransaction.TriggerType.PLAYER_INPUT
            clientInteractPrediction = ItemUseTransaction.PredictedResult.SUCCESS
        })
    }

    private fun authInput(vararg flags: PlayerAuthInputData) = PlayerAuthInputPacket().apply {
        rotation = Vector3f.ZERO
        position = this@GameClient.position
        motion = Vector2f.ZERO
        inputData.addAll(flags)
        inputMode = InputMode.MOUSE
        playMode = ClientPlayMode.SCREEN
        inputInteractionModel = InputInteractionModel.CLASSIC
        interactRotation = Vector2f.ZERO
        tick = 1
        delta = Vector3f.ZERO
        analogMoveVector = Vector2f.ZERO
        cameraOrientation = Vector3f.ZERO
        rawMoveVector = Vector2f.ZERO
    }

    fun <T : BedrockPacket> await(type: Class<T>, timeoutSeconds: Long = 10, test: (T) -> Boolean = { true }): T {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(timeoutSeconds)
        while (System.nanoTime() < deadline) {
            received.filterIsInstance(type).firstOrNull(test)?.let { return it }
            Thread.sleep(20)
        }
        throw AssertionError("Timed out waiting for ${type.simpleName}")
    }

    fun <T : BedrockPacket> all(type: Class<T>): List<T> = received.filterIsInstance(type)

    fun blockAt(x: Int, y: Int, z: Int): Int = blocks[Triple(x, y, z)] ?: Blocks.AIR.networkId

    override fun close() {
        channel?.close()?.syncUninterruptibly()
        group.shutdownGracefully().syncUninterruptibly()
    }

    private fun record(packet: BedrockPacket) {
        received += packet
    }

    private fun session(): BedrockClientSession = ready.get(10, TimeUnit.SECONDS)

    private inner class Handler(private val session: BedrockClientSession) : BedrockPacketHandler {
        override fun handlePacket(packet: BedrockPacket): PacketSignal {
            record(packet)
            super.handlePacket(packet)
            return PacketSignal.HANDLED
        }

        override fun handle(packet: NetworkSettingsPacket): PacketSignal {
            session.peer.setCompression(SimpleCompressionStrategy(ZlibCompression(Zlib.RAW)))
            session.sendPacket(login())
            return PacketSignal.HANDLED
        }

        override fun handle(packet: ResourcePacksInfoPacket): PacketSignal {
            return respond(ResourcePackClientResponsePacket.Status.HAVE_ALL_PACKS)
        }

        override fun handle(packet: ResourcePackStackPacket): PacketSignal {
            return respond(ResourcePackClientResponsePacket.Status.COMPLETED)
        }

        override fun handle(packet: StartGamePacket): PacketSignal {
            session.sendPacket(RequestChunkRadiusPacket().apply {
                radius = 4
                maxRadius = 4
            })
            return PacketSignal.HANDLED
        }

        override fun handle(packet: LevelChunkPacket): PacketSignal {
            val air = Blocks.AIR.networkId
            readBlocks(packet.data.duplicate(), packet.subChunksLength, air).forEach { (pos, id) ->
                blocks[Triple(packet.chunkX * 16 + pos.first, pos.second, packet.chunkZ * 16 + pos.third)] = id
            }
            return PacketSignal.HANDLED
        }

        override fun handle(packet: UpdateBlockPacket): PacketSignal {
            val position = packet.blockPosition
            val key = Triple(position.x, position.y, position.z)
            val id = packet.definition.runtimeId
            if (id == Blocks.AIR.networkId) blocks.remove(key) else blocks[key] = id
            return PacketSignal.HANDLED
        }

        override fun handle(packet: PlayStatusPacket): PacketSignal {
            if (packet.status == PlayStatusPacket.Status.PLAYER_SPAWN) {
                session.sendPacket(SetLocalPlayerAsInitializedPacket().apply { runtimeEntityId = 1 })
                outcome.complete("spawned")
            }
            return PacketSignal.HANDLED
        }

        override fun onDisconnect(reason: CharSequence) {
            outcome.complete("disconnect: $reason")
        }

        private fun respond(value: ResourcePackClientResponsePacket.Status): PacketSignal {
            session.sendPacket(ResourcePackClientResponsePacket().apply { status = value })
            return PacketSignal.HANDLED
        }

        private fun login(): LoginPacket {
            val publicKey = Base64.getEncoder().encodeToString(keys.public.encoded)
            fun sign(claims: Map<String, Any>): String {
                val jws = JsonWebSignature()
                jws.algorithmHeaderValue = "ES384"
                jws.setHeader("x5u", publicKey)
                jws.key = keys.private
                jws.payload = JsonUtil.toJson(claims)
                return jws.compactSerialization
            }
            val extraData = mapOf("displayName" to "Tester", "identity" to UUID.randomUUID().toString(), "XUID" to "")
            val chain = sign(mapOf("identityPublicKey" to publicKey, "extraData" to extraData))
            return LoginPacket().apply {
                protocolVersion = this@GameClient.protocol
                authPayload = CertificateChainPayload(listOf(chain), AuthType.SELF_SIGNED)
                clientJwt = sign(mapOf("GameVersion" to "1.26.65"))
            }
        }
    }
}
