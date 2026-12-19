package ru.gft.needlely.network

import org.cloudburstmc.protocol.bedrock.data.PlayerAuthInputData
import org.cloudburstmc.protocol.bedrock.data.inventory.transaction.InventoryTransactionType
import org.cloudburstmc.protocol.bedrock.data.inventory.transaction.ItemUseTransaction
import org.cloudburstmc.protocol.bedrock.packet.InventoryTransactionPacket
import org.cloudburstmc.protocol.bedrock.packet.ItemStackRequestPacket
import org.cloudburstmc.protocol.bedrock.packet.MobEquipmentPacket
import org.cloudburstmc.protocol.bedrock.packet.PlayerAuthInputPacket
import org.cloudburstmc.protocol.bedrock.packet.RequestChunkRadiusPacket
import org.cloudburstmc.protocol.bedrock.packet.SetLocalPlayerAsInitializedPacket
import org.cloudburstmc.protocol.common.PacketSignal
import ru.gft.needlely.network.protocol.MovePlayerPacket
import ru.gft.needlely.network.protocol.PlayStatusPacket
import ru.gft.needlely.network.protocol.SetEntityDataPacket
import ru.gft.needlely.network.protocol.UpdateAbilitiesPacket
import ru.gft.needlely.network.protocol.send

internal class PlayPacketHandler(
    private val connection: PlayerConnection,
) {
    private val server get() = connection.server
    private val session get() = connection.session
    private val player get() = connection.player
    private val chunks get() = connection.chunks
    private val inventory get() = connection.inventory
    private val blocks get() = connection.blocks

    fun handle(packet: RequestChunkRadiusPacket): PacketSignal {
        if (connection.state != ConnectionState.PLAYING) return connection.kick("Unexpected packet")
        chunks.setViewDistance(packet.radius)
        chunks.sendAroundCenter()
        if (!connection.spawned) {
            connection.spawned = true
            blocks.register()
            session.send(PlayStatusPacket.playerSpawn())
        }
        return PacketSignal.HANDLED
    }

    fun handle(packet: PlayerAuthInputPacket): PacketSignal {
        if (!connection.spawned) return PacketSignal.HANDLED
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
        if (moved && connection.visible) server.visibility.move(connection, packet.tick)
        return PacketSignal.HANDLED
    }

    fun handle(packet: MobEquipmentPacket): PacketSignal {
        if (connection.spawned) inventory.select(packet.hotbarSlot)
        return PacketSignal.HANDLED
    }

    fun handle(packet: InventoryTransactionPacket): PacketSignal {
        if (connection.spawned && packet.transactionType == InventoryTransactionType.ITEM_USE && packet.triggerType == ItemUseTransaction.TriggerType.PLAYER_INPUT) {
            blocks.handleItemUse(packet)
        }
        return PacketSignal.HANDLED
    }

    fun handle(packet: ItemStackRequestPacket): PacketSignal {
        inventory.reject(packet.requests.map { it.requestId })
        return PacketSignal.HANDLED
    }

    fun handle(packet: SetLocalPlayerAsInitializedPacket): PacketSignal {
        if (connection.visible) return PacketSignal.HANDLED
        session.send(SetEntityDataPacket.forPlayer(player.id))
        inventory.sendAll()
        connection.visible = true
        server.visibility.show(connection)
        log.info("{} joined the server", player.name)
        return PacketSignal.HANDLED
    }

    private companion object {
        val log = org.slf4j.LoggerFactory.getLogger(PlayPacketHandler::class.java)
        const val FALL_LIMIT = -40f
    }
}
