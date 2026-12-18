import com.github.jengelman.gradle.plugins.shadow.transformers.Log4j2PluginsCacheFileTransformer
import java.time.Instant
import java.time.temporal.ChronoUnit

plugins {
    alias(libs.plugins.kotlin.jvm)
    application
    alias(libs.plugins.shadow)
}

group = "ru.gft.needlely"
version = "0.0.2-ALPHA"

fun gitCommand(vararg args: String): String {
    return providers.exec {
        commandLine("git", *args)
        isIgnoreExitValue = true
    }.standardOutput.asText.map { it.trim() }.getOrElse("unknown").ifEmpty { "unknown" }
}

val gitCommit = gitCommand("rev-parse", "--short", "HEAD")
val gitBranch = gitCommand("rev-parse", "--abbrev-ref", "HEAD")
val gitTag = gitCommand("describe", "--tags", "--abbrev=0")
val buildNumber = System.getenv("BUILD_NUMBER")
    ?: System.getenv("GITHUB_RUN_NUMBER")
    ?: gitCommand("rev-list", "--count", "HEAD").takeIf { it != "unknown" }
    ?: "0"

dependencies {
    implementation(platform(libs.netty.bom))
    implementation(libs.cloudburst.protocol)
    implementation(libs.cloudburst.nethernet)
    runtimeOnly(libs.libdatachannel)
    implementation(libs.cloudburst.nbt)
    implementation(libs.leveldb)
    implementation(libs.nimbus.jwt)
    implementation(libs.fastutil)
    implementation(libs.caffeine)
    implementation(libs.jctools)
    implementation(libs.joml)
    implementation(libs.kotlinx.coroutines)
    implementation(libs.bundles.adventure)
    implementation(libs.gson)
    implementation(libs.bundles.log4j)
    implementation(libs.night.config.toml)
}

kotlin {
    jvmToolchain(25)
    compilerOptions {
        freeCompilerArgs.add("-Xjvm-default=all")
        progressiveMode.set(true)
    }
}

application {
    mainClass.set("ru.gft.needlely.NeedlelyKt")
    applicationDefaultJvmArgs = listOf(
        "--enable-native-access=ALL-UNNAMED",
        "--sun-misc-unsafe-memory-access=allow"
    )
}

tasks.withType<Jar>().configureEach {
    manifest {
        attributes(
            "Main-Class" to application.mainClass.get(),
            "Multi-Release" to "true",
            "Enable-Native-Access" to "ALL-UNNAMED",
            "Implementation-Title" to project.name,
            "Implementation-Version" to project.version,
            "Build-Number" to buildNumber,
            "Git-Branch" to gitBranch,
            "Git-Tag" to gitTag,
            "Git-Commit" to gitCommit
        )
    }
    doFirst {
        (this as Jar).manifest.attributes(
            mapOf("Build-Time" to Instant.now().truncatedTo(ChronoUnit.SECONDS).toString())
        )
    }
}

tasks.named<JavaExec>("run") {
    classpath = files(tasks.jar, configurations.runtimeClasspath)
}

tasks.shadowJar {
    archiveClassifier.set("")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE

    mergeServiceFiles()
    transform<Log4j2PluginsCacheFileTransformer>()

    filesMatching(
        listOf(
            "META-INF/services/**",
            "META-INF/org/apache/logging/log4j/core/config/plugins/Log4j2Plugins.dat"
        )
    ) {
        duplicatesStrategy = DuplicatesStrategy.INCLUDE
    }

    exclude(
        "macos-x86_64/**",
        "macos-arm64/**",
        "linux-musl-x86_64/**",
        "linux-musl-aarch64/**",
        "windows-aarch64/**",
        "DebugProbesKt.bin",
        "META-INF/com.android.tools/**",
        "META-INF/proguard/**",
        "META-INF/native-image/**",
        "META-INF/maven/**",
        "META-INF/*.kotlin_module",
        "META-INF/*.version",
        "META-INF/LICENSE*",
        "META-INF/NOTICE*",
        "META-INF/DEPENDENCIES*",
        "META-INF/*.SF",
        "META-INF/*.DSA",
        "META-INF/*.RSA"
    )

    minimize {
        exclude(dependency("org.apache.logging.log4j:.*:.*"))
        exclude(dependency("org.cloudburstmc.netty:.*:.*"))
        exclude(dependency("org.cloudburstmc.protocol:.*:.*"))
        exclude(dependency("it.unimi.dsi:fastutil:.*"))
    }
}

tasks.distZip { enabled = false }
tasks.distTar { enabled = false }
tasks.named("shadowDistZip") { enabled = false }
tasks.named("shadowDistTar") { enabled = false }
tasks.startScripts { dependsOn(tasks.shadowJar) }
tasks.named("startShadowScripts") { dependsOn(tasks.jar) }