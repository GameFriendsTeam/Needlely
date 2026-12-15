package ru.gamefriendsteam.network.nethernet

import org.cloudburstmc.netty.util.nethernet.TransportIdentityBinding
import org.cloudburstmc.protocol.bedrock.BedrockServerSession
import org.cloudburstmc.protocol.bedrock.netty.codec.compression.SimpleCompressionStrategy
import org.cloudburstmc.protocol.bedrock.netty.codec.compression.ZlibCompression
import org.cloudburstmc.protocol.common.util.Zlib
import java.net.SocketAddress
import java.security.PublicKey

class NetherNetPeer(private val session: BedrockServerSession) {
    val address: SocketAddress get() = session.socketAddress

    fun enableCompression() {
        session.peer.setCompression(SimpleCompressionStrategy(ZlibCompression(Zlib.RAW)))
    }

    fun identityMismatch(loginKey: PublicKey): String? =
        TransportIdentityBinding.mismatch(session.peer.channel, loginKey)

    fun disconnect(reason: String) = session.disconnect(reason)
}
