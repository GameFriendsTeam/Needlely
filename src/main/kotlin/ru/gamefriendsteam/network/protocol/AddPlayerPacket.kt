package ru.gamefriendsteam.network.protocol

import org.cloudburstmc.math.vector.Vector3f
import org.cloudburstmc.protocol.bedrock.data.PlayerPermission
import org.cloudburstmc.protocol.bedrock.data.command.CommandPermission
import org.cloudburstmc.protocol.bedrock.data.entity.EntityFlag
import org.cloudburstmc.protocol.bedrock.data.inventory.ItemData
import ru.gamefriendsteam.entity.Player
import org.cloudburstmc.protocol.bedrock.packet.AddPlayerPacket as BedrockAddPlayerPacket

class AddPlayerPacket(private val player: Player) : Packet {
    override fun toBedrock() = BedrockAddPlayerPacket().also { packet ->
        packet.uuid = player.uuid
        packet.username = player.name
        packet.uniqueEntityId = player.id
        packet.runtimeEntityId = player.id
        packet.platformChatId = ""
        packet.position = player.eyePosition
        packet.motion = Vector3f.ZERO
        packet.rotation = player.rotation
        packet.hand = ItemData.AIR
        packet.gameType = player.gameMode.bedrockType
        packet.deviceId = player.deviceId
        packet.buildPlatform = player.buildPlatform
        packet.adventureSettings.playerPermission = PlayerPermission.MEMBER
        packet.adventureSettings.commandPermission = CommandPermission.ANY
        packet.adventureSettings.uniqueEntityId = player.id
        packet.abilityLayers.add(UpdateAbilitiesPacket.layer(player.isFlying))
        packet.metadata.setFlag(EntityFlag.HAS_GRAVITY, true)
        packet.metadata.setFlag(EntityFlag.HAS_COLLISION, true)
        packet.metadata.setFlag(EntityFlag.BREATHING, true)
    }
}
