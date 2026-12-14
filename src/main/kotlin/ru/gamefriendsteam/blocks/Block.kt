package ru.gamefriendsteam.blocks

import org.cloudburstmc.nbt.NbtMap
import ru.gamefriendsteam.registry.BlockPalette

abstract class Block(val identifier: String) {
    open val states: NbtMap get() = NbtMap.EMPTY

    open val hardness: Float get() = 0f
    open val explosionResistance: Float get() = 0f
    open val friction: Float get() = 0.6f
    open val lightEmission: Int get() = 0
    open val lightDampening: Int get() = 15
    open val isSolid: Boolean get() = true
    open val isReplaceable: Boolean get() = false
    open val toolType: ToolType get() = ToolType.NONE

    open fun drops(): List<String> = listOf(identifier)

    val networkId: Int by lazy { BlockPalette.hash(identifier, states) }
}
