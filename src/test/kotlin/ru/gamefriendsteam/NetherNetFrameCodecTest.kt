package ru.gamefriendsteam

import io.netty.buffer.ByteBuf
import io.netty.buffer.Unpooled
import io.netty.channel.embedded.EmbeddedChannel
import org.cloudburstmc.protocol.bedrock.netty.BedrockBatchWrapper
import ru.gamefriendsteam.network.nethernet.NetherNetFrameCodec
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NetherNetFrameCodecTest {
    private val payload = byteArrayOf(1, 2, 3, 4)

    private fun bytes(buffer: ByteBuf) = ByteArray(buffer.readableBytes()).also { buffer.getBytes(buffer.readerIndex(), it) }

    @Test
    fun `an incoming message becomes one batch`() {
        val channel = EmbeddedChannel(NetherNetFrameCodec())
        channel.writeInbound(Unpooled.wrappedBuffer(payload))
        val batch = channel.readInbound<BedrockBatchWrapper>()
        assertContentEquals(payload, bytes(batch.compressed))
        assertNull(channel.readInbound<BedrockBatchWrapper>())
    }

    @Test
    fun `an empty message is ignored`() {
        val channel = EmbeddedChannel(NetherNetFrameCodec())
        channel.writeInbound(Unpooled.EMPTY_BUFFER)
        assertNull(channel.readInbound<BedrockBatchWrapper>())
    }

    @Test
    fun `an outgoing batch is written as is without a frame byte`() {
        val channel = EmbeddedChannel(NetherNetFrameCodec())
        channel.writeOutbound(BedrockBatchWrapper.newInstance(Unpooled.wrappedBuffer(payload), null))
        val message = channel.readOutbound<ByteBuf>()
        assertEquals(payload.size, message.readableBytes())
        assertContentEquals(payload, bytes(message))
    }
}
