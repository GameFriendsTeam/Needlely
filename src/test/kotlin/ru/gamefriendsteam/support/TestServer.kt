package ru.gamefriendsteam.support

import ru.gamefriendsteam.NeedlelyServer
import ru.gamefriendsteam.ServerConfig
import ru.gamefriendsteam.TestData
import java.io.File
import java.net.ServerSocket

class TestServer(onlineMode: Boolean = false) : AutoCloseable {
    private val identityFile = File.createTempFile("identity", ".pem").apply { delete() }
    val config = ServerConfig(
        host = "127.0.0.1",
        port = ServerSocket(0).use { it.localPort },
        onlineMode = onlineMode,
        identityFile = identityFile,
    )
    val server = NeedlelyServer(config, TestData.registries).also { it.start() }
    val port: Int get() = config.port

    override fun close() {
        server.close()
        identityFile.delete()
    }
}
