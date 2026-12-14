package ru.gamefriendsteam.server

import java.io.File
import java.util.jar.Attributes
import java.util.jar.JarFile

data class BuildInfo(
    val version: String,
    val buildNumber: String,
    val branch: String,
    val tag: String,
    val commit: String,
    val buildTime: String,
) {
    companion object {
        private const val UNKNOWN = "unknown"

        fun load(): BuildInfo = from(
            runCatching {
                val jar = File(BuildInfo::class.java.protectionDomain.codeSource.location.toURI())
                JarFile(jar).use { it.manifest.mainAttributes }
            }.getOrNull(),
        )

        fun from(attributes: Attributes?): BuildInfo {
            fun read(name: String) = attributes?.getValue(name) ?: UNKNOWN
            return BuildInfo(
                version = read("Implementation-Version"),
                buildNumber = read("Build-Number"),
                branch = read("Git-Branch"),
                tag = read("Git-Tag"),
                commit = read("Git-Commit"),
                buildTime = read("Build-Time"),
            )
        }
    }
}
