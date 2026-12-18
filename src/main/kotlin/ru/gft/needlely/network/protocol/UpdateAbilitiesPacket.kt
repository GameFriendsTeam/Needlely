package ru.gft.needlely.network.protocol

import org.cloudburstmc.protocol.bedrock.data.Ability
import org.cloudburstmc.protocol.bedrock.data.AbilityLayer
import org.cloudburstmc.protocol.bedrock.data.PlayerPermission
import org.cloudburstmc.protocol.bedrock.data.command.CommandPermission
import org.cloudburstmc.protocol.bedrock.packet.UpdateAbilitiesPacket as BedrockUpdateAbilitiesPacket

class UpdateAbilitiesPacket(private val entityId: Long, private val flying: Boolean) : Packet {
    override fun toBedrock() = BedrockUpdateAbilitiesPacket().also { packet ->
        packet.uniqueEntityId = entityId
        packet.playerPermission = PlayerPermission.MEMBER
        packet.commandPermission = CommandPermission.ANY
        packet.abilityLayers.add(layer(flying))
    }

    companion object {
        private val GRANTED = listOf(
            Ability.MAY_FLY,
            Ability.INVULNERABLE,
            Ability.WALK_SPEED,
            Ability.FLY_SPEED,
            Ability.VERTICAL_FLY_SPEED,
            Ability.MINE,
            Ability.BUILD,
        )

        fun layer(flying: Boolean) = AbilityLayer().apply {
            layerType = AbilityLayer.Type.BASE
            abilitiesSet.addAll(Ability.entries)
            abilityValues.addAll(GRANTED)
            if (flying) abilityValues.add(Ability.FLYING)
            flySpeed = 0.05f
            verticalFlySpeed = 1f
            walkSpeed = 0.1f
        }
    }
}
