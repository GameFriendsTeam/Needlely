package ru.gamefriendsteam.network.protocol

import org.cloudburstmc.math.vector.Vector3f
import ru.gamefriendsteam.network.SpawnPoint
import org.cloudburstmc.protocol.bedrock.packet.MovePlayerPacket as BedrockMovePlayerPacket

class MovePlayerPacket private constructor(
    private val entityId: Long,
    private val position: Vector3f,
    private val rotation: Vector3f,
    private val tick: Long,
) : Packet {
    override fun toBedrock() = BedrockMovePlayerPacket().also {
        it.runtimeEntityId = entityId
        it.position = position
        it.rotation = rotation
        it.mode = BedrockMovePlayerPacket.Mode.TELEPORT
        it.teleportationCause = BedrockMovePlayerPacket.TeleportationCause.BEHAVIOR
        it.isOnGround = true
        it.tick = tick
    }

    companion object {
        fun teleportToSpawn(entityId: Long, rotation: Vector3f, tick: Long) =
            MovePlayerPacket(entityId, SpawnPoint.eyePosition, rotation, tick)
    }
}
