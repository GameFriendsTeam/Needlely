package ru.gamefriendsteam.blocks

import org.cloudburstmc.nbt.NbtMap
import org.cloudburstmc.protocol.bedrock.data.definitions.BlockDefinition
import org.cloudburstmc.protocol.bedrock.data.definitions.SimpleBlockDefinition
import ru.gamefriendsteam.registry.BlockPalette

abstract class Block(val identifier: String) {
    abstract val descriptionId: String
    open val itemIdentifier: String? get() = identifier

    open val states: NbtMap get() = NbtMap.EMPTY
    open val tags: Set<String> get() = emptySet()

    open val hardness: Float get() = 0f
    open val explosionResistance: Float get() = 0f
    open val friction: Float get() = 0.6f

    open val flameOdds: Int get() = 0
    open val burnOdds: Int get() = 0

    open val lightEmission: Int get() = 0
    open val lightDampening: Int get() = 15
    open val translucency: Float get() = 0f
    open val mapColor: MapColor get() = MapColor.NONE

    open val isSolid: Boolean get() = true
    open val isReplaceable: Boolean get() = false
    open val canContainLiquid: Boolean get() = false

    open val toolType: ToolType get() = ToolType.NONE
    open val requiresCorrectTool: Boolean get() = false
    open val destroySpeeds: Map<String, Float> get() = toolType.destroySpeeds()
    open val harvestedBy: Set<String> get() = destroySpeeds.keys

    open fun drops(): List<BlockDrop> = listOf(BlockDrop(identifier))

    val networkId: Int by lazy { BlockPalette.hash(identifier, states) }

    val definition: BlockDefinition by lazy { SimpleBlockDefinition(identifier, networkId, states) }
}
