package ru.gft.needlely.level

import ru.gft.needlely.blocks.Block

fun interface BlockChangeListener {
    fun onBlockChange(x: Int, y: Int, z: Int, old: Block, new: Block)
}
