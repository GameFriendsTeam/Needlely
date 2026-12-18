package ru.gamefriendsteam.inventory

import ru.gamefriendsteam.item.ItemStack
import ru.gamefriendsteam.registry.BlockRegistry

class PlayerInventory : Inventory {
    private val slots = arrayOfNulls<ItemStack>(SIZE)
    private var nextNetworkId = 1

    override val size: Int get() = SIZE

    var heldSlot = 0
        private set

    val heldItem: ItemStack? get() = slots[heldSlot]

    override operator fun get(slot: Int): ItemStack? = slots[checkSlot(slot)]

    override operator fun set(slot: Int, stack: ItemStack?) {
        slots[checkSlot(slot)] = stack?.copy(networkId = nextNetworkId++)
    }

    override fun contents(): List<ItemStack?> = slots.toList()

    fun consumeHeld() {
        val stack = heldItem ?: return
        slots[heldSlot] = if (stack.count > 1) stack.copy(count = stack.count - 1, networkId = nextNetworkId++) else null
    }

    fun select(slot: Int): Boolean {
        if (slot !in 0 until HOTBAR_SIZE) return false
        heldSlot = slot
        return true
    }

    private fun checkSlot(slot: Int): Int {
        require(slot in 0 until SIZE) { "Invalid inventory slot: $slot" }
        return slot
    }

    companion object {
        const val SIZE = 36
        const val HOTBAR_SIZE = 9

        fun starter(blocks: BlockRegistry): PlayerInventory {
            val inventory = PlayerInventory()
            blocks.all()
                .mapNotNull { it.itemIdentifier }
                .take(HOTBAR_SIZE)
                .forEachIndexed { slot, item -> inventory[slot] = ItemStack(item, ItemStack.MAX_COUNT) }
            return inventory
        }
    }
}
