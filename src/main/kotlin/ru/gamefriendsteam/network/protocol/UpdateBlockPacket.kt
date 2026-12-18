package ru.gamefriendsteam.network.protocol

import org.cloudburstmc.math.vector.Vector3i
import ru.gamefriendsteam.blocks.Block
import org.cloudburstmc.protocol.bedrock.packet.UpdateBlockPacket as BedrockUpdateBlockPacket

class UpdateBlockPacket(
    private val x: Int,
    private val y: Int,
    private val z: Int,
    private val block: Block,
) : Packet {
    override fun toBedrock() = BedrockUpdateBlockPacket().also {
        it.blockPosition = Vector3i.from(x, y, z)
        it.definition = block.definition
        it.dataLayer = 0
        it.flags.addAll(BedrockUpdateBlockPacket.FLAG_ALL)
    }
}
