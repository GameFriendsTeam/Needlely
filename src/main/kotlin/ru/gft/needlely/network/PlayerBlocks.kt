package ru.gft.needlely.network

import org.cloudburstmc.math.vector.Vector3i
import org.cloudburstmc.protocol.bedrock.BedrockServerSession
import org.cloudburstmc.protocol.bedrock.data.PlayerActionType
import org.cloudburstmc.protocol.bedrock.data.PlayerBlockActionData
import org.cloudburstmc.protocol.bedrock.packet.InventoryTransactionPacket
import ru.gft.needlely.blocks.Block
import ru.gft.needlely.blocks.Blocks
import ru.gft.needlely.entity.Player
import ru.gft.needlely.level.BlockChangeListener
import ru.gft.needlely.level.Level
import ru.gft.needlely.math.BlockFace
import ru.gft.needlely.network.protocol.LevelEventPacket
import ru.gft.needlely.network.protocol.LevelSoundEventPacket
import ru.gft.needlely.network.protocol.UpdateBlockPacket
import ru.gft.needlely.network.protocol.send

class PlayerBlocks(
    private val session: BedrockServerSession,
    private val level: Level,
    private val chunks: PlayerChunks,
    private val player: Player,
    private val inventory: PlayerInventorySync,
    private val onSwing: () -> Unit,
) : BlockChangeListener {
    private var breaking: Vector3i? = null

    fun register() = level.addListener(this)

    fun unregister() = level.removeListener(this)

    fun handleActions(actions: List<PlayerBlockActionData>) {
        for (action in actions) {
            val position = action.blockPosition
            when (action.action) {
                PlayerActionType.START_BREAK -> breaking = position
                PlayerActionType.ABORT_BREAK -> breaking = null
                PlayerActionType.BLOCK_PREDICT_DESTROY,
                PlayerActionType.DIMENSION_CHANGE_REQUEST_OR_CREATIVE_DESTROY_BLOCK -> breakAt(position)
                PlayerActionType.STOP_BREAK -> breakAt(breaking ?: position)
                else -> Unit
            }
        }
    }

    fun handleItemUse(transaction: InventoryTransactionPacket) {
        handleItemUse(transaction.actionType, transaction.blockPosition, transaction.blockFace, transaction.hotbarSlot)
        inventory.sendAll()
    }

    fun handleItemUse(actionId: Int, position: Vector3i?, faceId: Int, hotbarSlot: Int) {
        if (position == null) return
        when (ItemUseAction.fromId(actionId)) {
            ItemUseAction.CLICK_BLOCK -> placeAt(position, faceId, hotbarSlot)
            ItemUseAction.BREAK_BLOCK -> breakAt(position)
            else -> Unit
        }
    }

    override fun onBlockChange(x: Int, y: Int, z: Int, old: Block, new: Block) {
        if (!chunks.isLoaded(x shr 4, z shr 4)) return
        session.send(UpdateBlockPacket(x, y, z, new))
        if (new.networkId == Blocks.AIR.networkId) {
            session.send(LevelEventPacket.blockDestroyed(x, y, z, old))
        } else {
            session.send(LevelSoundEventPacket.blockPlaced(x, y, z, new))
        }
    }

    private fun breakAt(position: Vector3i?) {
        if (position == null) return
        breaking = null
        if (player.breakBlock(position.x, position.y, position.z)) {
            onSwing()
        } else {
            resync(position)
        }
    }

    private fun placeAt(clicked: Vector3i, faceId: Int, hotbarSlot: Int) {
        val face = BlockFace.fromId(faceId)
        if (face != null && player.placeBlock(clicked.x, clicked.y, clicked.z, face, hotbarSlot) != null) {
            onSwing()
            return
        }
        resync(clicked)
        face?.let { resync(Vector3i.from(clicked.x + it.offsetX, clicked.y + it.offsetY, clicked.z + it.offsetZ)) }
    }

    private fun resync(position: Vector3i) {
        session.send(UpdateBlockPacket(position.x, position.y, position.z, level.getBlock(position.x, position.y, position.z)))
    }
}
