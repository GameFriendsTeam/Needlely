package ru.gamefriendsteam.network

import org.cloudburstmc.math.vector.Vector3f
import ru.gamefriendsteam.entity.Player
import ru.gamefriendsteam.level.generator.PlatformGenerator

object SpawnPoint {
    val eyePosition: Vector3f = Vector3f.from(0.5f, PlatformGenerator.PLATFORM_Y + 1 + Player.EYE_HEIGHT, 0.5f)
}
