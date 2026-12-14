package ru.gamefriendsteam.network

import org.cloudburstmc.protocol.bedrock.data.auth.AuthPayload
import org.cloudburstmc.protocol.bedrock.data.auth.AuthType
import org.cloudburstmc.protocol.bedrock.data.auth.CertificateChainPayload
import org.cloudburstmc.protocol.bedrock.data.auth.TokenPayload
import org.cloudburstmc.protocol.bedrock.util.EncryptionUtils
import org.jose4j.json.JsonUtil
import org.jose4j.jws.JsonWebSignature
import java.security.PublicKey

class LoginRejected(message: String) : Exception(message)

class Identity(val name: String, val key: PublicKey?)

object Authenticator {
    fun authenticate(payload: AuthPayload, clientJwt: String, onlineMode: Boolean): Identity =
        if (onlineMode) online(payload, clientJwt) else offline(payload)

    private fun online(payload: AuthPayload, clientJwt: String): Identity {
        if (payload.authType == AuthType.SELF_SIGNED) throw LoginRejected("You must sign in to Xbox")
        val result = EncryptionUtils.validatePayload(payload)
        if (!result.signed()) throw LoginRejected("You must sign in to Xbox")
        val claims = result.identityClaims()
        val key = claims.parsedIdentityPublicKey()
        EncryptionUtils.verifyClientData(clientJwt, key) ?: throw LoginRejected("Invalid client data signature")
        return Identity(clean(claims.extraData.displayName), key)
    }

    private fun offline(payload: AuthPayload): Identity {
        val name = when (payload) {
            is TokenPayload -> claims(payload.token)["xname"]
            is CertificateChainPayload -> (claims(payload.chain.last())["extraData"] as? Map<*, *>)?.get("displayName")
            else -> null
        } as? String
        return Identity(clean(name ?: throw LoginRejected("Login data has no player name")), null)
    }

    private fun claims(jwt: String): Map<String, Any> {
        val jws = JsonWebSignature()
        jws.compactSerialization = jwt
        return JsonUtil.parseJson(jws.unverifiedPayload)
    }

    private fun clean(name: String): String = name.filterNot { it.isISOControl() }.take(32)
}
