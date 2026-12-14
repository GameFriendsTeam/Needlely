package ru.gamefriendsteam

import ru.gamefriendsteam.config.ConfigLoader
import ru.gamefriendsteam.config.ServerConfig
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ConfigTest {
    private fun tempFile(content: String? = null): File {
        val file = File.createTempFile("needlely", ".toml")
        file.deleteOnExit()
        if (content == null) file.delete() else file.writeText(content)
        return file
    }

    @Test
    fun `default config is created and loaded`() {
        val file = tempFile()
        assertEquals(ServerConfig(), ConfigLoader.load(file))
        assertEquals(ServerConfig(), ConfigLoader.load(file))
    }

    @Test
    fun `values are read and missing ones use defaults`() {
        val config = ConfigLoader.load(tempFile("[network]\nport = 25000\nonline-mode = false\n"))
        assertEquals(ServerConfig(port = 25000, onlineMode = false), config)
    }

    @Test
    fun `invalid values are rejected`() {
        assertFailsWith<IllegalArgumentException> { ConfigLoader.load(tempFile("[network]\nport = 70000\n")) }
        assertFailsWith<IllegalArgumentException> { ConfigLoader.load(tempFile("[network]\nonline-mode = \"no\"\n")) }
    }
}
