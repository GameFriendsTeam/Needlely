package ru.gamefriendsteam.network

import io.netty.buffer.ByteBuf
import io.netty.channel.Channel
import io.netty.channel.ChannelHandlerContext
import io.netty.handler.codec.MessageToMessageCodec
import org.cloudburstmc.protocol.bedrock.BedrockServerSession
import org.cloudburstmc.protocol.bedrock.PacketDirection
import org.cloudburstmc.protocol.bedrock.netty.BedrockBatchWrapper
import org.cloudburstmc.protocol.bedrock.netty.codec.FrameIdCodec
import org.cloudburstmc.protocol.bedrock.netty.codec.compression.CompressionCodec
import org.cloudburstmc.protocol.bedrock.netty.codec.compression.NoopCompression
import org.cloudburstmc.protocol.bedrock.netty.codec.compression.SimpleCompressionStrategy
import org.cloudburstmc.protocol.bedrock.netty.codec.packet.BedrockPacketCodec
import org.cloudburstmc.protocol.bedrock.netty.codec.packet.BedrockPacketCodec_v3
import org.cloudburstmc.protocol.bedrock.netty.initializer.BedrockServerInitializer

fun addNetherNetFraming(channel: Channel) {
    channel.pipeline()
        .addLast(FrameIdCodec.NAME, MessageCodec())
        .addLast(CompressionCodec.NAME, CompressionCodec(SimpleCompressionStrategy(NoopCompression()), false))
}

class NetherNetInitializer(private val onSession: (BedrockServerSession) -> Unit) : BedrockServerInitializer() {
    override fun preInitChannel(channel: Channel) {
        channel.attr(PacketDirection.ATTRIBUTE).set(PacketDirection.CLIENT_BOUND)
        addNetherNetFraming(channel)
    }

    override fun initPacketCodec(channel: Channel) {
        channel.pipeline().addLast(BedrockPacketCodec.NAME, BedrockPacketCodec_v3())
    }

    override fun initSession(session: BedrockServerSession) = onSession(session)
}

private class MessageCodec : MessageToMessageCodec<ByteBuf, BedrockBatchWrapper>() {
    override fun encode(ctx: ChannelHandlerContext, msg: BedrockBatchWrapper, out: MutableList<Any>) {
        out.add(checkNotNull(msg.compressed) { "Batch is not prepared" }.retainedSlice())
    }

    override fun decode(ctx: ChannelHandlerContext, msg: ByteBuf, out: MutableList<Any>) {
        if (msg.isReadable) out.add(BedrockBatchWrapper.newInstance(msg.retainedSlice(), null))
    }
}
