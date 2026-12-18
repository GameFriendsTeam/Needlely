package ru.gamefriendsteam.level

import ru.gamefriendsteam.blocks.Block

fun interface BlockChangeListener {
    fun onBlockChange(x: Int, y: Int, z: Int, old: Block, new: Block)
}
