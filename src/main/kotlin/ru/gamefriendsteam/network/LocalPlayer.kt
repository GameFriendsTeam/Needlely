package ru.gamefriendsteam.network

import org.cloudburstmc.math.vector.Vector3f
import ru.gamefriendsteam.level.generator.PlatformGenerator

object LocalPlayer {
    const val ID = 1L
    const val EYE_HEIGHT = 1.62f

    val spawnPosition: Vector3f = Vector3f.from(0.5f, PlatformGenerator.PLATFORM_Y + 1 + EYE_HEIGHT, 0.5f)
}
