package ru.gamefriendsteam.network

import org.cloudburstmc.protocol.bedrock.data.auth.AuthPayload
import org.cloudburstmc.protocol.bedrock.data.auth.AuthType
import org.cloudburstmc.protocol.bedrock.data.auth.CertificateChainPayload
import org.cloudburstmc.protocol.bedrock.data.auth.TokenPayload
import org.cloudburstmc.protocol.bedrock.util.EncryptionUtils
import org.jose4j.json.JsonUtil
import org.jose4j.jws.JsonWebSignature
import java.util.UUID

object Authenticator {
    fun authenticate(payload: AuthPayload, clientJwt: String, onlineMode: Boolean): Identity =
        if (onlineMode) online(payload, clientJwt) else offline(payload, clientJwt)

    @Suppress("DEPRECATION")
    private fun online(payload: AuthPayload, clientJwt: String): Identity {
        if (payload.authType == AuthType.SELF_SIGNED) throw LoginRejected("You must sign in to Xbox")
        val result = EncryptionUtils.validatePayload(payload)
        if (!result.signed()) throw LoginRejected("You must sign in to Xbox")
        val claims = result.identityClaims()
        val key = claims.parsedIdentityPublicKey()
        val clientData = EncryptionUtils.verifyClientData(clientJwt, key)
            ?: throw LoginRejected("Invalid client data signature")
        val data = claims.extraData
        return Identity(
            name = clean(data.displayName),
            uuid = data.identity ?: UUID.nameUUIDFromBytes("xuid:${data.xuid}".toByteArray()),
            xuid = data.xuid,
            key = key,
            clientData = JsonUtil.parseJson(String(clientData)),
        )
    }

    private fun offline(payload: AuthPayload, clientJwt: String): Identity {
        val (name, uuid, xuid) = when (payload) {
            is TokenPayload -> {
                val claims = claims(payload.token)
                Triple(claims["xname"], claims["mid"], claims["xid"])
            }
            is CertificateChainPayload -> {
                val extra = claims(payload.chain.last())["extraData"] as? Map<*, *>
                Triple(extra?.get("displayName"), extra?.get("identity"), extra?.get("XUID"))
            }
            else -> Triple(null, null, null)
        }
        val playerName = clean(name as? String ?: throw LoginRejected("Login data has no player name"))
        return Identity(
            name = playerName,
            uuid = parseUuid(uuid as? String) ?: UUID.nameUUIDFromBytes("OfflinePlayer:$playerName".toByteArray()),
            xuid = xuid as? String ?: "",
            key = null,
            clientData = claims(clientJwt),
        )
    }

    private fun parseUuid(value: String?): UUID? = value?.let { runCatching { UUID.fromString(it) }.getOrNull() }

    private fun claims(jwt: String): Map<String, Any> {
        val jws = JsonWebSignature()
        jws.compactSerialization = jwt
        return JsonUtil.parseJson(jws.unverifiedPayload)
    }

    private fun clean(name: String): String = name.filterNot { it.isISOControl() }.take(32)
}
