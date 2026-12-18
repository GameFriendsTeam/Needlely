package ru.gamefriendsteam.entity

import org.cloudburstmc.math.vector.Vector3f
import org.cloudburstmc.math.vector.Vector3i
import org.cloudburstmc.protocol.bedrock.data.BuildPlatform
import org.cloudburstmc.protocol.bedrock.data.skin.SerializedSkin
import ru.gamefriendsteam.blocks.Blocks
import ru.gamefriendsteam.inventory.PlayerInventory
import ru.gamefriendsteam.level.Level
import ru.gamefriendsteam.math.BlockFace
import ru.gamefriendsteam.registry.BlockRegistry
import java.util.UUID
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.round

class Player(
    override val id: Long,
    override val level: Level,
    private val blocks: BlockRegistry,
    val inventory: PlayerInventory,
    var gameMode: GameMode = GameMode.CREATIVE,
) : Entity {
    var name = "?"
    var uuid: UUID = UUID(0, 0)
    var xuid = ""
    var skin: SerializedSkin = Skins.default()
    var buildPlatform = BuildPlatform.UNKNOWN
    var deviceId = ""
    var isFlying = false
    var rotation: Vector3f = Vector3f.ZERO

    override val width = WIDTH
    override val height = HEIGHT
    override val eyeHeight = EYE_HEIGHT
    override var position: Vector3f = Vector3f.ZERO

    val onGround: Boolean
        get() {
            if (abs(position.y - round(position.y)) > GROUND_TOLERANCE) return false
            return level.getBlock(floor(position.x).toInt(), round(position.y).toInt() - 1, floor(position.z).toInt()).isSolid
        }

    fun updateLocation(eye: Vector3f, newRotation: Vector3f): Boolean {
        val changed = eye != eyePosition || newRotation != rotation
        moveToEye(eye)
        rotation = newRotation
        return changed
    }

    fun moveToEye(eye: Vector3f) {
        position = Vector3f.from(eye.x, eye.y - eyeHeight, eye.z)
    }

    fun breakBlock(x: Int, y: Int, z: Int): Boolean {
        if (!gameMode.instantBreak || !level.isInside(y) || !canReach(x, y, z)) return false
        if (level.getBlock(x, y, z).networkId == Blocks.AIR.networkId) return false
        return level.setBlock(x, y, z, Blocks.AIR)
    }

    fun placeBlock(clickedX: Int, clickedY: Int, clickedZ: Int, face: BlockFace, hotbarSlot: Int): Vector3i? {
        if (!gameMode.canBuild || !inventory.select(hotbarSlot)) return null
        val held = inventory.heldItem ?: return null
        val block = blocks.byItem(held.identifier) ?: return null
        if (level.getBlock(clickedX, clickedY, clickedZ).isReplaceable) return null

        val x = clickedX + face.offsetX
        val y = clickedY + face.offsetY
        val z = clickedZ + face.offsetZ
        if (!level.isInside(y) || !level.getBlock(x, y, z).isReplaceable) return null
        if (!canReach(x, y, z) || collidesWith(x, y, z)) return null
        if (!level.setBlock(x, y, z, block)) return null

        if (!gameMode.infiniteItems) inventory.consumeHeld()
        return Vector3i.from(x, y, z)
    }

    private fun canReach(x: Int, y: Int, z: Int): Boolean = distanceSquaredTo(x, y, z) <= MAX_REACH * MAX_REACH

    companion object {
        const val WIDTH = 0.6f
        const val HEIGHT = 1.8f
        const val EYE_HEIGHT = 1.62f
        const val MAX_REACH = 12.0
        private const val GROUND_TOLERANCE = 0.001f
    }
}
