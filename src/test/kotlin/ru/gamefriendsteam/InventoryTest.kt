package ru.gamefriendsteam

import io.netty.buffer.Unpooled
import org.cloudburstmc.protocol.bedrock.codec.v2225.Bedrock_v2225
import org.cloudburstmc.protocol.bedrock.data.EncodingSettings
import org.cloudburstmc.protocol.bedrock.data.definitions.ItemDefinition
import org.cloudburstmc.protocol.bedrock.data.inventory.ContainerId
import org.cloudburstmc.protocol.bedrock.data.inventory.itemstack.response.ItemStackResponseStatus
import org.cloudburstmc.protocol.bedrock.packet.InventoryContentPacket as BedrockInventoryContentPacket
import org.cloudburstmc.protocol.common.SimpleDefinitionRegistry
import ru.gamefriendsteam.blocks.Blocks
import ru.gamefriendsteam.item.ItemStack
import ru.gamefriendsteam.inventory.Inventory
import ru.gamefriendsteam.inventory.PlayerInventory
import ru.gamefriendsteam.network.ItemDataMapper
import ru.gamefriendsteam.network.protocol.InventoryContentPacket
import ru.gamefriendsteam.network.protocol.ItemStackResponsePacket
import ru.gamefriendsteam.network.protocol.PlayerHotbarPacket
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InventoryTest {
    private val registries = TestData.registries
    private val mapper = ItemDataMapper(registries.items, registries.blocks)

    @Test
    fun `starter inventory holds the placeable blocks in the hotbar`() {
        val inventory = PlayerInventory.starter(registries.blocks)
        assertEquals("minecraft:grass_block", inventory[0]?.identifier)
        assertEquals(ItemStack.MAX_COUNT, inventory[0]?.count)
        assertNull(inventory[1])
        assertEquals(PlayerInventory.SIZE, inventory.contents().size)
    }

    @Test
    fun `every stored stack gets a new network id`() {
        val inventory = PlayerInventory()
        inventory[0] = ItemStack("minecraft:grass_block")
        inventory[1] = ItemStack("minecraft:grass_block")
        val first = inventory[0]!!.networkId
        assertTrue(first > 0)
        assertNotEquals(first, inventory[1]!!.networkId)
        inventory[0] = ItemStack("minecraft:grass_block")
        assertNotEquals(first, inventory[0]!!.networkId)
    }

    @Test
    fun `only hotbar slots can be selected`() {
        val inventory = PlayerInventory()
        assertTrue(inventory.select(4))
        assertEquals(4, inventory.heldSlot)
        assertFalse(inventory.select(9))
        assertFalse(inventory.select(-1))
        assertEquals(4, inventory.heldSlot)
    }

    @Test
    fun `the player inventory is an inventory`() {
        val inventory: Inventory = PlayerInventory()
        assertEquals(36, inventory.size)
        inventory[3] = ItemStack("minecraft:grass_block", 5)
        assertEquals(5, inventory[3]?.count)
        assertEquals(36, inventory.contents().size)
    }

    @Test
    fun `invalid slots and stack sizes are rejected`() {
        assertFailsWith<IllegalArgumentException> { PlayerInventory()[36] }
        assertFailsWith<IllegalArgumentException> { ItemStack("minecraft:grass_block", 65) }
        assertFailsWith<IllegalArgumentException> { ItemStack("minecraft:grass_block", 0) }
    }

    @Test
    fun `a block item carries its block definition`() {
        val data = mapper.toItemData(ItemStack("minecraft:grass_block", 12, networkId = 7))
        assertEquals("minecraft:grass_block", data.definition.identifier)
        assertEquals(12, data.count)
        assertEquals(Blocks.GRASS_BLOCK.networkId, data.blockDefinition!!.runtimeId)
        assertTrue(data.isUsingNetId)
        assertEquals(7, data.netId)
    }

    @Test
    fun `an empty slot becomes air`() {
        assertTrue(mapper.toItemData(null).isNull)
    }

    @Test
    fun `air has no item and grass maps back from its item`() {
        assertNull(Blocks.AIR.itemIdentifier)
        assertEquals(Blocks.GRASS_BLOCK, registries.blocks.byItem("minecraft:grass_block"))
        assertNull(registries.blocks.byItem("minecraft:air"))
    }

    @Test
    fun `inventory content survives encoding`() {
        val codec = Bedrock_v2225.CODEC
        val helper = codec.createHelper()
        helper.encodingSettings = EncodingSettings.CLIENT
        helper.blockDefinitions = registries.blockPalette.definitionRegistry()
        helper.itemDefinitions = SimpleDefinitionRegistry.builder<ItemDefinition>().addAll(registries.items.definitions).build()

        val packet = InventoryContentPacket(PlayerInventory.starter(registries.blocks), mapper).toBedrock()
        assertEquals(ContainerId.INVENTORY, packet.containerId)
        val buffer = Unpooled.buffer()
        codec.tryEncode(helper, buffer, packet)
        val decoded = codec.tryDecode(helper, buffer, codec.getPacketDefinition(packet.javaClass).id) as BedrockInventoryContentPacket

        assertEquals(PlayerInventory.SIZE, decoded.contents.size)
        assertEquals("minecraft:grass_block", decoded.contents[0].definition.identifier)
        assertTrue(decoded.contents[1].isNull)
        assertEquals(0, buffer.readableBytes())
    }

    @Test
    fun `hotbar packet selects the slot`() {
        val packet = PlayerHotbarPacket(3).toBedrock()
        assertEquals(3, packet.selectedHotbarSlot)
        assertTrue(packet.isSelectHotbarSlot)
        assertEquals(ContainerId.INVENTORY, packet.containerId)
    }

    @Test
    fun `rejected requests are answered with an error`() {
        val entries = ItemStackResponsePacket.rejected(listOf(5, 6)).toBedrock().entries
        assertEquals(listOf(5, 6), entries.map { it.requestId })
        assertTrue(entries.all { it.result == ItemStackResponseStatus.ERROR && it.containers.isEmpty() })
    }
}
