package ru.gamefriendsteam.network

import java.security.PublicKey
import java.util.UUID

class Identity(
    val name: String,
    val uuid: UUID,
    val xuid: String,
    val key: PublicKey?,
    val clientData: Map<String, Any>,
)
