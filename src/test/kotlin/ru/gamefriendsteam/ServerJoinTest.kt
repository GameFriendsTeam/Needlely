package ru.gamefriendsteam

import io.netty.bootstrap.Bootstrap
import io.netty.channel.Channel
import org.cloudburstmc.netty.channel.nethernet.NetherNetChannelFactory
import org.cloudburstmc.netty.channel.nethernet.config.NetherChannelOption
import org.cloudburstmc.netty.channel.nethernet.signaling.NetherNetHTTPClientSignaling
import org.cloudburstmc.netty.util.nethernet.OperatorIdentity
import org.cloudburstmc.protocol.bedrock.PacketDirection
import org.cloudburstmc.protocol.bedrock.netty.codec.compression.SimpleCompressionStrategy
import org.cloudburstmc.protocol.bedrock.netty.codec.compression.ZlibCompression
import org.cloudburstmc.protocol.bedrock.netty.codec.packet.BedrockPacketCodec
import org.cloudburstmc.protocol.bedrock.netty.codec.packet.BedrockPacketCodec_v3
import org.cloudburstmc.protocol.common.util.Zlib
import ru.gamefriendsteam.network.addNetherNetFraming
import java.io.File
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.security.KeyPair
import io.netty.channel.nio.NioEventLoopGroup
import org.cloudburstmc.protocol.bedrock.data.EncodingSettings
import org.cloudburstmc.protocol.bedrock.BedrockClientSession
import org.cloudburstmc.protocol.bedrock.codec.v2225.Bedrock_v2225
import org.cloudburstmc.protocol.bedrock.data.auth.AuthType
import org.cloudburstmc.protocol.bedrock.data.auth.CertificateChainPayload
import org.cloudburstmc.protocol.bedrock.netty.initializer.BedrockClientInitializer
import org.cloudburstmc.protocol.bedrock.packet.*
import org.cloudburstmc.protocol.common.PacketSignal
import org.jose4j.json.JsonUtil
import org.jose4j.jws.JsonWebSignature
import ru.gamefriendsteam.network.Authenticator
import ru.gamefriendsteam.network.LoginRejected
import ru.gamefriendsteam.server.NeedlelyServer
import ru.gamefriendsteam.blocks.Blocks
import ru.gamefriendsteam.config.ServerConfig
import java.security.KeyPairGenerator
import java.security.spec.ECGenParameterSpec
import java.util.Base64
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ServerJoinTest {
    @Test
    fun `player joins and receives the platform`() {
        val result = join(protocol = Bedrock_v2225.CODEC.protocolVersion)
        assertEquals("spawned", result.outcome)
        val grass = Blocks.GRASS_BLOCK.networkId
        assertEquals(441, result.blocks.size)
        assertTrue(result.blocks.all { (pos, id) -> pos.second == 0 && id == grass })
    }

    @Test
    fun `unsigned login is rejected in online mode`() {
        val payload = CertificateChainPayload(listOf("a.b.c"), AuthType.SELF_SIGNED)
        assertFailsWith<LoginRejected> { Authenticator.authenticate(payload, "", onlineMode = true) }
    }

    @Test
    fun `outdated client is rejected`() {
        val result = join(protocol = 1000)
        assertTrue(result.outcome != "spawned", result.outcome)
    }

    private fun freePort(): Int = ServerSocket(0).use { it.localPort }

    private class JoinResult(val outcome: String, val blocks: Map<Triple<Int, Int, Int>, Int>)

    private fun join(protocol: Int): JoinResult {
        val identityFile = File.createTempFile("identity", ".pem").apply { delete() }
        val config = ServerConfig(host = "127.0.0.1", port = freePort(), onlineMode = false, identityFile = identityFile)
        val server = NeedlelyServer(config, TestData.registries)
        val keys = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp384r1")) }.generateKeyPair()
        val group = NioEventLoopGroup()
        val done = CompletableFuture<String>()
        val blocks = HashMap<Triple<Int, Int, Int>, Int>()
        val ready = CompletableFuture<BedrockClientSession>()
        try {
            server.start()
            val player = OperatorIdentity(keys.private, keys.public, null, "test").forPlayer("1", "Tester")
            val channel = Bootstrap()
                .channelFactory(NetherNetChannelFactory.client(::NetherNetHTTPClientSignaling))
                .group(group)
                .option(NetherChannelOption.NETHER_CLIENT_IDENTITY, player)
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
                        session.peer.codecHelper.encodingSettings = EncodingSettings.CLIENT
                        session.packetHandler = TestClient(session, keys, done, blocks)
                        ready.complete(session)
                    }
                })
                .connect(InetSocketAddress("127.0.0.1", config.port))
                .syncUninterruptibly()
                .channel()
            ready.get(10, TimeUnit.SECONDS).sendPacketImmediately(RequestNetworkSettingsPacket().apply { protocolVersion = protocol })
            val outcome = done.get(20, TimeUnit.SECONDS)
            channel.close().syncUninterruptibly()
            return JoinResult(outcome, blocks)
        } finally {
            group.shutdownGracefully().syncUninterruptibly()
            server.close()
            identityFile.delete()
        }
    }

    private class TestClient(
        private val session: BedrockClientSession,
        private val keys: KeyPair,
        private val done: CompletableFuture<String>,
        private val blocks: MutableMap<Triple<Int, Int, Int>, Int>,
    ) : BedrockPacketHandler {
        override fun handle(packet: NetworkSettingsPacket): PacketSignal {
            session.peer.setCompression(SimpleCompressionStrategy(ZlibCompression(Zlib.RAW)))
            session.sendPacket(login())
            return PacketSignal.HANDLED
        }

        override fun handle(packet: ResourcePacksInfoPacket): PacketSignal =
            respond(ResourcePackClientResponsePacket.Status.HAVE_ALL_PACKS)

        override fun handle(packet: ResourcePackStackPacket): PacketSignal =
            respond(ResourcePackClientResponsePacket.Status.COMPLETED)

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

        override fun handle(packet: PlayStatusPacket): PacketSignal {
            if (packet.status == PlayStatusPacket.Status.PLAYER_SPAWN) done.complete("spawned")
            return PacketSignal.HANDLED
        }

        override fun onDisconnect(reason: CharSequence) {
            done.complete("disconnect: $reason")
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
                protocolVersion = Bedrock_v2225.CODEC.protocolVersion
                authPayload = CertificateChainPayload(listOf(chain), AuthType.SELF_SIGNED)
                clientJwt = sign(mapOf("GameVersion" to "1.26.65"))
            }
        }
    }
}
