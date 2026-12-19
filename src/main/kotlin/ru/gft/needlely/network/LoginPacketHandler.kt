package ru.gft.needlely.network

import org.cloudburstmc.protocol.bedrock.BedrockServerSession
import org.cloudburstmc.protocol.bedrock.data.BuildPlatform
import org.cloudburstmc.protocol.bedrock.data.definitions.ItemDefinition
import org.cloudburstmc.protocol.bedrock.packet.LoginPacket
import org.cloudburstmc.protocol.bedrock.packet.RequestNetworkSettingsPacket
import org.cloudburstmc.protocol.bedrock.packet.ResourcePackClientResponsePacket
import org.cloudburstmc.protocol.common.PacketSignal
import org.cloudburstmc.protocol.common.SimpleDefinitionRegistry
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import ru.gft.needlely.Needlely
import ru.gft.needlely.entity.Player
import ru.gft.needlely.entity.Skins
import ru.gft.needlely.network.nethernet.NetherNetPeer
import ru.gft.needlely.network.protocol.NetworkSettingsPacket
import ru.gft.needlely.network.protocol.PlayStatusPacket
import ru.gft.needlely.network.protocol.ResourcePackStackPacket
import ru.gft.needlely.network.protocol.ResourcePacksInfoPacket
import ru.gft.needlely.network.protocol.send
import ru.gft.needlely.network.protocol.sendImmediately

internal class LoginPacketHandler(
    private val connection: PlayerConnection,
) {
    private val server: Needlely get() = connection.server
    private val session: BedrockServerSession get() = connection.session
    private val peer: NetherNetPeer get() = connection.peer
    private val player: Player get() = connection.player

    fun handle(packet: RequestNetworkSettingsPacket): PacketSignal {
        if (connection.state != ConnectionState.NEW) return connection.kick("Unexpected packet")
        val expected = server.codec.protocolVersion
        session.codec = server.codec
        if (packet.protocolVersion != expected) {
            session.sendImmediately(PlayStatusPacket.unsupportedProtocol(packet.protocolVersion, expected))
            return connection.kick("Unsupported protocol ${packet.protocolVersion}, expected $expected")
        }
        session.sendImmediately(NetworkSettingsPacket())
        peer.enableCompression()
        connection.state = ConnectionState.LOGIN
        return PacketSignal.HANDLED
    }

    fun handle(packet: LoginPacket): PacketSignal {
        if (connection.state != ConnectionState.LOGIN) return connection.kick("Unexpected packet")
        try {
            val identity = Authenticator.authenticate(packet.authPayload, packet.clientJwt, server.config.onlineMode)
            player.name = identity.name
            player.uuid = identity.uuid
            player.xuid = identity.xuid
            player.skin = Skins.fromClientData(identity.clientData)
            player.buildPlatform = BuildPlatform.from((identity.clientData["DeviceOS"] as? Number)?.toInt() ?: -1)
            player.deviceId = identity.clientData["DeviceId"] as? String ?: ""

            identity.key?.let { key ->
                peer.identityMismatch(key)?.let { return connection.kick("Login does not match the connection: $it") }
            }

            if (!server.players.tryAdd()) return connection.kick("Server is full")
            connection.joined = true

            startResourcePacks()
        } catch (e: LoginRejected) {
            return connection.kick(e.message!!)
        } catch (e: Exception) {
            log.warn("Login rejected for {}", peer.address, e)
            return connection.kick("Could not verify login")
        }
        return PacketSignal.HANDLED
    }

    fun handle(packet: ResourcePackClientResponsePacket): PacketSignal {
        if (connection.state != ConnectionState.RESOURCE_PACKS) return connection.kick("Unexpected packet")
        when (packet.status) {
            ResourcePackClientResponsePacket.Status.HAVE_ALL_PACKS ->
                session.send(ResourcePackStackPacket)
            ResourcePackClientResponsePacket.Status.COMPLETED -> startGame()
            else -> return connection.kick("Resource packs refused")
        }
        return PacketSignal.HANDLED
    }

    private fun startResourcePacks() {
        connection.state = ConnectionState.RESOURCE_PACKS
        session.send(PlayStatusPacket.loginSuccess())
        session.send(ResourcePacksInfoPacket)
    }

    private fun startGame() {
        connection.state = ConnectionState.PLAYING
        val helper = session.peer.codecHelper
        helper.blockDefinitions = server.registries.blockPalette.definitionRegistry()
        helper.itemDefinitions = SimpleDefinitionRegistry.builder<ItemDefinition>()
            .addAll(server.registries.items.definitions)
            .build()
        JoinSequence.packets(server.config, server.registries, player).forEach(session::send)
    }

    private companion object {
        val log: Logger = LoggerFactory.getLogger(LoginPacketHandler::class.java)
    }
}
