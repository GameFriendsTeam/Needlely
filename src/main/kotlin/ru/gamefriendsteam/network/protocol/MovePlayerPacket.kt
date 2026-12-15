package ru.gamefriendsteam.network.protocol

import org.cloudburstmc.math.vector.Vector3f
import ru.gamefriendsteam.network.LocalPlayer
import org.cloudburstmc.protocol.bedrock.packet.MovePlayerPacket as BedrockMovePlayerPacket

class MovePlayerPacket private constructor(
    private val position: Vector3f,
    private val rotation: Vector3f,
    private val tick: Long,
) : Packet {
    override fun toBedrock() = BedrockMovePlayerPacket().also {
        it.runtimeEntityId = LocalPlayer.ID
        it.position = position
        it.rotation = rotation
        it.mode = BedrockMovePlayerPacket.Mode.TELEPORT
        it.teleportationCause = BedrockMovePlayerPacket.TeleportationCause.BEHAVIOR
        it.isOnGround = true
        it.tick = tick
    }

    companion object {
        fun teleportToSpawn(rotation: Vector3f, tick: Long) = MovePlayerPacket(LocalPlayer.spawnPosition, rotation, tick)
    }
}
