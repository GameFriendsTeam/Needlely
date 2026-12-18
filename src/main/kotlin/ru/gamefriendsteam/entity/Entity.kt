package ru.gamefriendsteam.entity

import org.cloudburstmc.math.vector.Vector3f
import ru.gamefriendsteam.level.Level

interface Entity {
    val id: Long
    val level: Level
    val width: Float
    val height: Float
    val eyeHeight: Float
    var position: Vector3f

    val eyePosition: Vector3f
        get() = Vector3f.from(position.x, position.y + eyeHeight, position.z)

    fun distanceSquaredTo(x: Int, y: Int, z: Int): Double {
        val eye = eyePosition
        val dx = x + 0.5 - eye.x
        val dy = y + 0.5 - eye.y
        val dz = z + 0.5 - eye.z
        return dx * dx + dy * dy + dz * dz
    }

    fun collidesWith(x: Int, y: Int, z: Int): Boolean {
        val half = width / 2
        return overlaps(position.x - half, position.x + half, x.toFloat(), x + 1f) &&
            overlaps(position.y, position.y + height, y.toFloat(), y + 1f) &&
            overlaps(position.z - half, position.z + half, z.toFloat(), z + 1f)
    }
}

private const val EPSILON = 1e-4f

private fun overlaps(minA: Float, maxA: Float, minB: Float, maxB: Float): Boolean =
    minA < maxB - EPSILON && maxA > minB + EPSILON
