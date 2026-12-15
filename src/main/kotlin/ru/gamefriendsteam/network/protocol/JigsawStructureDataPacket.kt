package ru.gamefriendsteam.network.protocol

import org.cloudburstmc.nbt.NbtMap
import org.cloudburstmc.nbt.NbtType
import org.cloudburstmc.protocol.bedrock.packet.JigsawStructureDataPacket as BedrockJigsawStructureDataPacket

object JigsawStructureDataPacket : Packet {
    override fun toBedrock() = BedrockJigsawStructureDataPacket().also {
        it.jigsawStructureDataTag = NbtMap.builder()
            .putList("processors", NbtType.COMPOUND, emptyList())
            .putList("template_pools", NbtType.COMPOUND, emptyList())
            .putList("jigsaws", NbtType.COMPOUND, emptyList())
            .putList("structure_sets", NbtType.COMPOUND, emptyList())
            .build()
    }
}
