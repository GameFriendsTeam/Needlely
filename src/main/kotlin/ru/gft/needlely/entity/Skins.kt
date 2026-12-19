package ru.gft.needlely.entity

import org.cloudburstmc.protocol.bedrock.data.skin.AnimatedTextureType
import org.cloudburstmc.protocol.bedrock.data.skin.AnimationData
import org.cloudburstmc.protocol.bedrock.data.skin.ImageData
import org.cloudburstmc.protocol.bedrock.data.skin.PersonaPieceData
import org.cloudburstmc.protocol.bedrock.data.skin.PersonaPieceTintData
import org.cloudburstmc.protocol.bedrock.data.skin.SerializedSkin
import java.awt.Color
import java.util.Base64

object Skins {
    private const val DEFAULT_ID = "needlely:default"
    private const val DEFAULT_PATCH = """{"geometry":{"default":"geometry.humanoid.custom"}}"""
    private const val MAX_SIDE = 512
    private const val PIXEL = 4
    private const val DEFAULT_COLOR = 0xFFB37D5A.toInt()

    fun default(): SerializedSkin = SerializedSkin.builder()
        .skinId(DEFAULT_ID)
        .skinResourcePatch(DEFAULT_PATCH)
        .skinData(solidImage(64, 64, DEFAULT_COLOR))
        .geometryData("")
        .fullSkinId(DEFAULT_ID)
        .primaryUser(true)
        .build()

    fun fromClientData(data: Map<String, Any>): SerializedSkin {
        val image = image(data, "SkinData", "SkinImageWidth", "SkinImageHeight") ?: return default()
        val skinId = data.text("SkinId").ifEmpty { DEFAULT_ID }
        val capeId = data.text("CapeId")
        return SerializedSkin.builder()
            .skinId(skinId)
            .playFabId(data.text("PlayFabId"))
            .skinResourcePatch(decode(data.text("SkinResourcePatch")).ifEmpty { DEFAULT_PATCH })
            .skinData(image)
            .animations(animations(data))
            .capeData(image(data, "CapeData", "CapeImageWidth", "CapeImageHeight") ?: ImageData.EMPTY)
            .geometryData(decode(data.text("SkinGeometryData")))
            .geometryDataEngineVersion(decode(data.text("SkinGeometryDataEngineVersion")).ifEmpty { "0.0.0" })
            .animationData(data.text("SkinAnimationData"))
            .premium(data.flag("PremiumSkin"))
            .persona(data.flag("PersonaSkin"))
            .capeOnClassic(data.flag("CapeOnClassicSkin"))
            .primaryUser(true)
            .capeId(capeId)
            .fullSkinId(skinId + capeId)
            .armSize(data.text("ArmSize").ifEmpty { "wide" })
            .color(color(data.text("SkinColor")))
            .personaPieces(personaPieces(data))
            .tintColors(tintColors(data))
            .build()
    }

    private fun animations(data: Map<String, Any>): List<AnimationData> =
        list(data, "AnimatedImageData").mapNotNull { entry ->
            val image = image(entry, "Image", "ImageWidth", "ImageHeight") ?: return@mapNotNull null
            val typeId = (entry["Type"] as? Number)?.toInt() ?: return@mapNotNull null
            val frames = (entry["Frames"] as? Number)?.toFloat() ?: return@mapNotNull null
            val type = AnimatedTextureType.values().getOrNull(typeId) ?: return@mapNotNull null
            AnimationData(image, type, frames)
        }

    private fun personaPieces(data: Map<String, Any>): List<PersonaPieceData> =
        list(data, "PersonaPieces").mapNotNull { piece ->
            PersonaPieceData(
                piece.text("PieceId"),
                piece.text("PieceType"),
                piece.text("PackId"),
                piece.flag("IsDefault"),
                piece.text("ProductId"),
            )
        }

    private fun tintColors(data: Map<String, Any>): List<PersonaPieceTintData> =
        list(data, "PieceTintColors").mapNotNull { tint ->
            val values = tint["Colors"] as? List<*> ?: return@mapNotNull null
            if (values.size != 4 || values.any { it !is String }) return@mapNotNull null
            PersonaPieceTintData(tint.text("PieceType"), values.filterIsInstance<String>())
        }

    private fun image(data: Map<String, Any>, dataKey: String, widthKey: String, heightKey: String): ImageData? {
        val bytes = decodeBase64(data.text(dataKey)) ?: return null
        val width = (data[widthKey] as? Number)?.toInt() ?: return null
        val height = (data[heightKey] as? Number)?.toInt() ?: return null
        if (width !in 1..MAX_SIDE || height !in 1..MAX_SIDE || bytes.size != width * height * PIXEL) return null
        return ImageData.of(width, height, bytes)
    }

    private fun solidImage(width: Int, height: Int, argb: Int): ImageData {
        val bytes = ByteArray(width * height * PIXEL)
        for (i in bytes.indices step PIXEL) {
            bytes[i] = (argb shr 16).toByte()
            bytes[i + 1] = (argb shr 8).toByte()
            bytes[i + 2] = argb.toByte()
            bytes[i + 3] = (argb ushr 24).toByte()
        }
        return ImageData.of(width, height, bytes)
    }

    private fun color(hex: String): Color {
        val value = hex.removePrefix("#").toLongOrNull(16) ?: return Color(0, true)
        return Color(0xFF000000.toInt() or value.toInt(), true)
    }

    private fun decode(value: String): String = decodeBase64(value)?.let(::String) ?: ""

    private fun list(data: Map<String, Any>, key: String): List<Map<String, Any>> =
        (data[key] as? List<*>)?.mapNotNull { value ->
            val map = value as? Map<*, *> ?: return@mapNotNull null
            map.entries.mapNotNull { (key, value) ->
                val stringKey = key as? String ?: return@mapNotNull null
                val entryValue = value ?: return@mapNotNull null
                stringKey to entryValue
            }.toMap()
        } ?: emptyList()

    private fun decodeBase64(value: String): ByteArray? = try {
        Base64.getDecoder().decode(value)
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun Map<String, Any>.text(key: String): String = this[key] as? String ?: ""

    private fun Map<String, Any>.flag(key: String): Boolean = this[key] as? Boolean ?: false
}
