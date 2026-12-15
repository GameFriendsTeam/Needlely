package ru.gamefriendsteam.network.protocol

import org.cloudburstmc.protocol.bedrock.data.Ability
import org.cloudburstmc.protocol.bedrock.data.AbilityLayer
import org.cloudburstmc.protocol.bedrock.data.PlayerPermission
import org.cloudburstmc.protocol.bedrock.data.command.CommandPermission
import ru.gamefriendsteam.network.LocalPlayer
import org.cloudburstmc.protocol.bedrock.packet.UpdateAbilitiesPacket as BedrockUpdateAbilitiesPacket

class UpdateAbilitiesPacket(private val flying: Boolean) : Packet {
    override fun toBedrock() = BedrockUpdateAbilitiesPacket().also { packet ->
        packet.uniqueEntityId = LocalPlayer.ID
        packet.playerPermission = PlayerPermission.MEMBER
        packet.commandPermission = CommandPermission.ANY
        packet.abilityLayers.add(
            AbilityLayer().apply {
                layerType = AbilityLayer.Type.BASE
                abilitiesSet.addAll(Ability.entries)
                abilityValues.addAll(GRANTED)
                if (flying) abilityValues.add(Ability.FLYING)
                flySpeed = 0.05f
                verticalFlySpeed = 1f
                walkSpeed = 0.1f
            },
        )
    }

    private companion object {
        val GRANTED = listOf(
            Ability.MAY_FLY,
            Ability.INVULNERABLE,
            Ability.WALK_SPEED,
            Ability.FLY_SPEED,
            Ability.VERTICAL_FLY_SPEED,
        )
    }
}
