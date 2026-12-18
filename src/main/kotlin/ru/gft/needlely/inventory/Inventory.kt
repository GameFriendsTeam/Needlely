package ru.gft.needlely.inventory

import ru.gft.needlely.item.ItemStack

interface Inventory {
    val size: Int

    operator fun get(slot: Int): ItemStack?

    operator fun set(slot: Int, stack: ItemStack?)

    fun contents(): List<ItemStack?>
}
