package ru.gamefriendsteam.network.nethernet

import io.netty.channel.Channel
import org.cloudburstmc.protocol.bedrock.BedrockServerSession
import org.cloudburstmc.protocol.bedrock.PacketDirection
import org.cloudburstmc.protocol.bedrock.netty.codec.packet.BedrockPacketCodec
import org.cloudburstmc.protocol.bedrock.netty.codec.packet.BedrockPacketCodec_v3
import org.cloudburstmc.protocol.bedrock.netty.initializer.BedrockServerInitializer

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
