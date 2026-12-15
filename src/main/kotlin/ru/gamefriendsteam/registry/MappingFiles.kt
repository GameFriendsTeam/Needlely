package ru.gamefriendsteam.registry

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.InputStream

internal fun openMapping(file: String): InputStream =
    requireNotNull(Registries::class.java.getResourceAsStream("/mapings/$file")) { "Missing mapping /mapings/$file" }

internal fun readJsonMapping(file: String): JsonObject =
    openMapping(file).bufferedReader().use { JsonParser.parseReader(it).asJsonObject }
