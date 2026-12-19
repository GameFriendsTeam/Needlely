package ru.gft.needlely.network

import org.cloudburstmc.protocol.bedrock.BedrockServerSession
import org.cloudburstmc.protocol.bedrock.packet.BedrockPacket
import org.cloudburstmc.protocol.bedrock.packet.BedrockPacketHandler
import org.cloudburstmc.protocol.bedrock.packet.InventoryTransactionPacket
import org.cloudburstmc.protocol.bedrock.packet.ItemStackRequestPacket
import org.cloudburstmc.protocol.bedrock.packet.LoginPacket
import org.cloudburstmc.protocol.bedrock.packet.MobEquipmentPacket
import org.cloudburstmc.protocol.bedrock.packet.PlayerAuthInputPacket
import org.cloudburstmc.protocol.bedrock.packet.RequestChunkRadiusPacket
import org.cloudburstmc.protocol.bedrock.packet.RequestNetworkSettingsPacket
import org.cloudburstmc.protocol.bedrock.packet.ResourcePackClientResponsePacket
import org.cloudburstmc.protocol.bedrock.packet.SetLocalPlayerAsInitializedPacket
import org.cloudburstmc.protocol.common.PacketSignal
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import ru.gft.needlely.Needlely
import ru.gft.needlely.entity.Player
import ru.gft.needlely.entity.Skins
import ru.gft.needlely.inventory.PlayerInventory
import ru.gft.needlely.network.nethernet.NetherNetPeer
import ru.gft.needlely.network.protocol.AnimatePacket
import ru.gft.needlely.network.protocol.Packet
import ru.gft.needlely.network.protocol.send

class PlayerConnection(
    internal val server: Needlely,
    internal val session: BedrockServerSession,
): BedrockPacketHandler, PlayerSession {
    internal val peer = NetherNetPeer(session)
    internal val chunks = PlayerChunks(
        session,
        server.level,
        server.registries.biomes.id("plains"),
        server.config.maxViewDistance,
    )

    override val player = Player(
        server.players.nextEntityId(),
        server.level,
        server.registries.blocks,
        PlayerInventory.starter(server.registries.blocks),
    )
    internal val inventory = PlayerInventorySync(session, player.inventory, server.itemData)

    internal val blocks = PlayerBlocks(session, server.level, chunks, player, inventory, ::swingArm)

    internal var state = ConnectionState.NEW
    internal var joined = false
    internal var visible = false
    internal var spawned = false

    private val loginHandler = LoginPacketHandler(this)
    private val playHandler = PlayPacketHandler(this)

    override fun send(packet: Packet) = session.send(packet)

    internal fun swingArm() {
        session.send(AnimatePacket.swingArm(player.id))
        if (visible) server.visibility.swingArm(this)
    }

    init {
        player.moveToEye(SpawnPoint.eyePosition)
    }

    override fun handle(packet: RequestNetworkSettingsPacket): PacketSignal {
        return loginHandler.handle(packet)
    }

    override fun handle(packet: LoginPacket): PacketSignal {
        return loginHandler.handle(packet)
    }

    override fun handle(packet: ResourcePackClientResponsePacket): PacketSignal {
        return loginHandler.handle(packet)
    }

    override fun handle(packet: RequestChunkRadiusPacket): PacketSignal {
        return playHandler.handle(packet)
    }

    override fun handle(packet: PlayerAuthInputPacket): PacketSignal {
        return playHandler.handle(packet)
    }

    override fun handle(packet: MobEquipmentPacket): PacketSignal {
        return playHandler.handle(packet)
    }

    override fun handle(packet: InventoryTransactionPacket): PacketSignal {
        return playHandler.handle(packet)
    }

    override fun handle(packet: ItemStackRequestPacket): PacketSignal {
        return playHandler.handle(packet)
    }

    override fun handle(packet: SetLocalPlayerAsInitializedPacket): PacketSignal {
        return playHandler.handle(packet)
    }

    override fun handlePacket(packet: BedrockPacket): PacketSignal {
        return super.handlePacket(packet)
    }

    override fun onDisconnect(reason: CharSequence) {
        if (visible) server.visibility.hide(this)
        if (spawned) blocks.unregister()
        if (joined) {
            joined = false
            server.players.remove()
            log.info("{} disconnected: {}", player.name, reason)
        }
    }

    internal fun kick(reason: String): PacketSignal {
        log.info("Disconnecting {} ({}): {}", player.name, peer.address, reason)
        peer.disconnect(reason)
        return PacketSignal.HANDLED
    }

    private companion object {
        val log: Logger = LoggerFactory.getLogger(PlayerConnection::class.java)
    }
}
