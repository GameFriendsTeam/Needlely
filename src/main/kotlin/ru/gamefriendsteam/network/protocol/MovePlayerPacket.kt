package ru.gamefriendsteam.network.protocol

import org.cloudburstmc.math.vector.Vector3f
import ru.gamefriendsteam.entity.Player
import ru.gamefriendsteam.network.SpawnPoint
import org.cloudburstmc.protocol.bedrock.packet.MovePlayerPacket as BedrockMovePlayerPacket

class MovePlayerPacket private constructor(
    private val entityId: Long,
    private val position: Vector3f,
    private val rotation: Vector3f,
    private val tick: Long,
    private val mode: BedrockMovePlayerPacket.Mode,
    private val onGround: Boolean,
) : Packet {
    override fun toBedrock() = BedrockMovePlayerPacket().also {
        it.runtimeEntityId = entityId
        it.position = position
        it.rotation = rotation
        it.mode = mode
        it.teleportationCause = BedrockMovePlayerPacket.TeleportationCause.BEHAVIOR
        it.isOnGround = onGround
        it.tick = tick
    }

    companion object {
        fun teleportToSpawn(entityId: Long, rotation: Vector3f, tick: Long) = MovePlayerPacket(
            entityId,
            SpawnPoint.eyePosition,
            rotation,
            tick,
            BedrockMovePlayerPacket.Mode.TELEPORT,
            onGround = true,
        )

        fun moved(player: Player, tick: Long) = MovePlayerPacket(
            player.id,
            player.eyePosition,
            player.rotation,
            tick,
            BedrockMovePlayerPacket.Mode.NORMAL,
            player.onGround,
        )
    }
}
