package ru.gft.needlely.network

import org.cloudburstmc.protocol.bedrock.BedrockServerSession
import org.cloudburstmc.protocol.bedrock.data.BuildPlatform
import org.cloudburstmc.protocol.bedrock.data.PlayerAuthInputData
import org.cloudburstmc.protocol.bedrock.data.inventory.transaction.InventoryTransactionType
import org.cloudburstmc.protocol.bedrock.data.definitions.ItemDefinition
import org.cloudburstmc.protocol.bedrock.data.inventory.transaction.ItemUseTransaction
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
import org.cloudburstmc.protocol.common.SimpleDefinitionRegistry
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import ru.gft.needlely.Needlely
import ru.gft.needlely.entity.Player
import ru.gft.needlely.entity.Skins
import ru.gft.needlely.inventory.PlayerInventory
import ru.gft.needlely.network.nethernet.NetherNetPeer
import ru.gft.needlely.network.protocol.MovePlayerPacket
import ru.gft.needlely.network.protocol.Packet
import ru.gft.needlely.network.protocol.NetworkSettingsPacket
import ru.gft.needlely.network.protocol.PlayStatusPacket
import ru.gft.needlely.network.protocol.ResourcePackStackPacket
import ru.gft.needlely.network.protocol.ResourcePacksInfoPacket
import ru.gft.needlely.network.protocol.SetEntityDataPacket
import ru.gft.needlely.network.protocol.UpdateAbilitiesPacket
import ru.gft.needlely.network.protocol.send
import ru.gft.needlely.network.protocol.sendImmediately

class PlayerConnection(
    private val server: Needlely,
    private val session: BedrockServerSession,
): BedrockPacketHandler, PlayerSession {
    private val peer = NetherNetPeer(session)
    private val chunks = PlayerChunks(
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
    private val inventory = PlayerInventorySync(session, player.inventory, server.itemData)

    private val blocks = PlayerBlocks(session, server.level, chunks, player, inventory)

    private var state = ConnectionState.NEW
    private var joined = false
    private var visible = false
    private var spawned = false

    override fun send(packet: Packet) = session.send(packet)

    init {
        player.moveToEye(SpawnPoint.eyePosition)
    }

    override fun handle(packet: RequestNetworkSettingsPacket): PacketSignal {
        if (state != ConnectionState.NEW) return kick("Unexpected packet")
        val expected = server.codec.protocolVersion
        session.codec = server.codec
        if (packet.protocolVersion != expected) {
            session.sendImmediately(PlayStatusPacket.unsupportedProtocol(packet.protocolVersion, expected))
            return kick("Unsupported protocol ${packet.protocolVersion}, expected $expected")
        }
        session.sendImmediately(NetworkSettingsPacket())
        peer.enableCompression()
        state = ConnectionState.LOGIN
        return PacketSignal.HANDLED
    }

    override fun handle(packet: LoginPacket): PacketSignal {
        if (state != ConnectionState.LOGIN) return kick("Unexpected packet")
        try {
            val identity = Authenticator.authenticate(packet.authPayload, packet.clientJwt, server.config.onlineMode)
            player.name = identity.name
            player.uuid = identity.uuid
            player.xuid = identity.xuid
            player.skin = Skins.fromClientData(identity.clientData)
            player.buildPlatform = BuildPlatform.from((identity.clientData["DeviceOS"] as? Number)?.toInt() ?: -1)
            player.deviceId = identity.clientData["DeviceId"] as? String ?: ""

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
        session.send(PlayStatusPacket.loginSuccess())
        session.send(ResourcePacksInfoPacket)
    }

    override fun handle(packet: ResourcePackClientResponsePacket): PacketSignal {
        if (state != ConnectionState.RESOURCE_PACKS) return kick("Unexpected packet")
        when (packet.status) {
            ResourcePackClientResponsePacket.Status.HAVE_ALL_PACKS ->
                session.send(ResourcePackStackPacket)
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
        JoinSequence.packets(server.config, server.registries, player).forEach(session::send)
    }

    override fun handle(packet: RequestChunkRadiusPacket): PacketSignal {
        if (state != ConnectionState.PLAYING) return kick("Unexpected packet")
        chunks.setViewDistance(packet.radius)
        chunks.sendAroundCenter()
        if (!spawned) {
            spawned = true
            blocks.register()
            session.send(PlayStatusPacket.playerSpawn())
        }
        return PacketSignal.HANDLED
    }

    override fun handle(packet: PlayerAuthInputPacket): PacketSignal {
        if (!spawned) return PacketSignal.HANDLED
        if (PlayerAuthInputData.START_FLYING in packet.inputData) {
            player.isFlying = true
            session.send(UpdateAbilitiesPacket(player.id, flying = true))
        }
        if (PlayerAuthInputData.STOP_FLYING in packet.inputData) {
            player.isFlying = false
            session.send(UpdateAbilitiesPacket(player.id, flying = false))
        }
        if (PlayerAuthInputData.PERFORM_ITEM_STACK_REQUEST in packet.inputData) {
            packet.itemStackRequest?.let { inventory.reject(listOf(it.requestId)) }
        }
        val position = packet.position
        val moved = player.updateLocation(position, packet.rotation)
        if (PlayerAuthInputData.PERFORM_BLOCK_ACTIONS in packet.inputData) {
            blocks.handleActions(packet.playerActions)
        }
        if (PlayerAuthInputData.PERFORM_ITEM_INTERACTION in packet.inputData) {
            packet.itemUseTransaction?.let {
                if (it.triggerType == ItemUseTransaction.TriggerType.PLAYER_INPUT) {
                    blocks.handleItemUse(it.actionType, it.blockPosition, it.blockFace, it.hotbarSlot)
                }
            }
        }

        if (position.y < FALL_LIMIT) {
            session.send(MovePlayerPacket.teleportToSpawn(player.id, packet.rotation, packet.tick))
            return PacketSignal.HANDLED
        }
        chunks.moveTo(position.x, position.z)
        if (moved && visible) server.visibility.move(this, packet.tick)
        return PacketSignal.HANDLED
    }

    override fun handle(packet: MobEquipmentPacket): PacketSignal {
        if (spawned) inventory.select(packet.hotbarSlot)
        return PacketSignal.HANDLED
    }

    override fun handle(packet: InventoryTransactionPacket): PacketSignal {
        if (spawned && packet.transactionType == InventoryTransactionType.ITEM_USE && packet.triggerType == ItemUseTransaction.TriggerType.PLAYER_INPUT) {
            blocks.handleItemUse(packet)
        }
        return PacketSignal.HANDLED
    }

    override fun handle(packet: ItemStackRequestPacket): PacketSignal {
        inventory.reject(packet.requests.map { it.requestId })
        return PacketSignal.HANDLED
    }

    override fun handle(packet: SetLocalPlayerAsInitializedPacket): PacketSignal {
        session.send(SetEntityDataPacket.forPlayer(player.id))
        inventory.sendAll()
        visible = true
        server.visibility.show(this)
        log.info("{} joined the server", player.name)
        return PacketSignal.HANDLED
    }

    override fun handlePacket(packet: BedrockPacket): PacketSignal {
        val signal = super.handlePacket(packet)
        return if (signal == PacketSignal.UNHANDLED) PacketSignal.HANDLED else signal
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

    private fun kick(reason: String): PacketSignal {
        log.info("Disconnecting {} ({}): {}", player.name, peer.address, reason)
        peer.disconnect(reason)
        return PacketSignal.HANDLED
    }

    private companion object {
        val log: Logger = LoggerFactory.getLogger(PlayerConnection::class.java)
        const val FALL_LIMIT = -40f
    }
}
