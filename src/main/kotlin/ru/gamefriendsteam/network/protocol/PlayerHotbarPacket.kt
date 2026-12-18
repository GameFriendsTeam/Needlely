package ru.gamefriendsteam.network.protocol

import org.cloudburstmc.protocol.bedrock.data.inventory.ContainerId
import org.cloudburstmc.protocol.bedrock.packet.PlayerHotbarPacket as BedrockPlayerHotbarPacket

class PlayerHotbarPacket(private val slot: Int) : Packet {
    override fun toBedrock() = BedrockPlayerHotbarPacket().also {
        it.selectedHotbarSlot = slot
        it.containerId = ContainerId.INVENTORY
        it.isSelectHotbarSlot = true
    }
}
