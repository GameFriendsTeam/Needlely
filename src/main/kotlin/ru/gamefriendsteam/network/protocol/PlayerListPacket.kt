package ru.gamefriendsteam.network.protocol

import ru.gamefriendsteam.entity.Player
import java.awt.Color
import java.util.UUID
import org.cloudburstmc.protocol.bedrock.packet.PlayerListPacket as BedrockPlayerListPacket

class PlayerListPacket private constructor(
    private val added: List<Player>,
    private val removed: List<UUID>,
) : Packet {
    override fun toBedrock() = BedrockPlayerListPacket().also { packet ->
        added.forEach { packet.entries += entry(it) }
        removed.forEach {
            packet.entries += BedrockPlayerListPacket.Entry(it).also { entry ->
                entry.action = BedrockPlayerListPacket.Action.REMOVE
            }
        }
    }

    private fun entry(player: Player) = BedrockPlayerListPacket.Entry(player.uuid).also {
        it.action = BedrockPlayerListPacket.Action.ADD
        it.entityId = player.id
        @Suppress("UsePropertyAccessSyntax")
        it.setName(player.name)
        it.xuid = player.xuid
        it.platformChatId = ""
        it.buildPlatform = player.buildPlatform
        it.skin = player.skin
        it.isTeacher = false
        it.isHost = false
        it.isSubClient = false
        it.color = Color.WHITE
    }

    companion object {
        fun add(players: List<Player>) = PlayerListPacket(players, emptyList())

        fun remove(uuids: List<UUID>) = PlayerListPacket(emptyList(), uuids)
    }
}
