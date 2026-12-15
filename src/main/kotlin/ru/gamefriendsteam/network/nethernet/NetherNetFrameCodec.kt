package ru.gamefriendsteam.network.nethernet

import io.netty.buffer.ByteBuf
import io.netty.channel.Channel
import io.netty.channel.ChannelHandlerContext
import io.netty.handler.codec.MessageToMessageCodec
import org.cloudburstmc.protocol.bedrock.netty.BedrockBatchWrapper
import org.cloudburstmc.protocol.bedrock.netty.codec.FrameIdCodec
import org.cloudburstmc.protocol.bedrock.netty.codec.compression.CompressionCodec
import org.cloudburstmc.protocol.bedrock.netty.codec.compression.NoopCompression
import org.cloudburstmc.protocol.bedrock.netty.codec.compression.SimpleCompressionStrategy

fun addNetherNetFraming(channel: Channel) {
    channel.pipeline()
        .addLast(FrameIdCodec.NAME, NetherNetFrameCodec())
        .addLast(CompressionCodec.NAME, CompressionCodec(SimpleCompressionStrategy(NoopCompression()), false))
}

class NetherNetFrameCodec : MessageToMessageCodec<ByteBuf, BedrockBatchWrapper>() {
    override fun encode(ctx: ChannelHandlerContext, msg: BedrockBatchWrapper, out: MutableList<Any>) {
        out.add(checkNotNull(msg.compressed) { "Batch is not prepared" }.retainedSlice())
    }

    override fun decode(ctx: ChannelHandlerContext, msg: ByteBuf, out: MutableList<Any>) {
        if (msg.isReadable) out.add(BedrockBatchWrapper.newInstance(msg.retainedSlice(), null))
    }
}
