package ru.gft.needlely.network

import org.cloudburstmc.math.vector.Vector3f
import ru.gft.needlely.entity.Player
import ru.gft.needlely.level.generator.PlatformGenerator

object SpawnPoint {
    val eyePosition: Vector3f = Vector3f.from(0.5f, PlatformGenerator.PLATFORM_Y + 1 + Player.EYE_HEIGHT, 0.5f)
}
