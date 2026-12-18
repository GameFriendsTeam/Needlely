package ru.gamefriendsteam.entity

import org.cloudburstmc.math.vector.Vector3f
import ru.gamefriendsteam.inventory.PlayerInventory
import ru.gamefriendsteam.level.Level

class Player(
    override val id: Long,
    override val level: Level,
    val inventory: PlayerInventory,
    var gameMode: GameMode = GameMode.CREATIVE,
) : Entity {
    var name = "?"

    override val width = WIDTH
    override val height = HEIGHT
    override val eyeHeight = EYE_HEIGHT
    override var position: Vector3f = Vector3f.ZERO

    fun moveToEye(eye: Vector3f) {
        position = Vector3f.from(eye.x, eye.y - eyeHeight, eye.z)
    }

    companion object {
        const val WIDTH = 0.6f
        const val HEIGHT = 1.8f
        const val EYE_HEIGHT = 1.62f
    }
}
