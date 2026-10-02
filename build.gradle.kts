import de.florianreuth.baseproject.integration.configureJarInJar
import de.florianreuth.baseproject.integration.includeTransitiveJijDependencies
import de.florianreuth.baseproject.integration.setupFabric
import de.florianreuth.baseproject.setupProject
import de.florianreuth.baseproject.setupViaPublishing
import java.security.MessageDigest
import java.util.HexFormat

plugins {
    id("net.fabricmc.fabric-loom")
    id("de.florianreuth.baseproject")
}

setupProject()
setupFabric()
setupViaPublishing()

val stackAnvilMavenRepo = providers.gradleProperty("stackanvilMavenRepo")
val viaFabricPlusDependency = if (stackAnvilMavenRepo.isPresent) {
    "com.viaversion:viafabricplus:${providers.gradleProperty("stackanvilViaFabricPlusVersion").get()}"
} else {
    "com.viaversion:viafabricplus:5.1.0"
}
val viaBedrockDependency = if (stackAnvilMavenRepo.isPresent) {
    "net.raphimc:ViaBedrock:0.0.31-StackAnvil"
} else {
    "net.raphimc:ViaBedrock:0.0.31-SNAPSHOT"
}

repositories {
    if (stackAnvilMavenRepo.isPresent) {
        maven(stackAnvilMavenRepo.get()) {
            name = "StackAnvilLocal"
        }
    }
    maven("https://repo.viaversion.com")
    maven("https://maven.lenni0451.net/everything")
    maven("https://repo.opencollab.dev/maven-snapshots") {
        content {
            includeGroupByRegex("org\\.cloudburstmc\\..+")
            includeGroup("dev.opencollab")
        }
    }
    maven("https://jitpack.io") {
        content {
            includeGroup("com.github.oryxel1")
        }
    }
}

val shade = configureJarInJar()

dependencies {
    implementation(viaFabricPlusDependency)
    testImplementation("org.junit.jupiter:junit-jupiter:5.12.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    shade("team.unnamed:mocha:3.0.1")

    shade(viaBedrockDependency) {
        exclude(group = "com.mojang", module = "brigadier")
        exclude(group = "at.yawk.lz4", module = "lz4-java")
        exclude(group = "io.netty")
    }
    shade("net.raphimc:MinecraftAuth:5.0.3-SNAPSHOT") {
        exclude(group = "com.google.code.gson", module = "gson")
    }
    shade("dev.kastle.netty:netty-transport-raknet:1.7.0") {
        exclude(group = "io.netty")
    }
    shade("org.cloudburstmc.netty:netty-transport-nethernet:2.0.0.CR4-20260922.202324-5") {
        exclude(group = "io.netty")
        exclude(group = "org.bouncycastle")
        exclude(group = "dev.opencollab", module = "libdatachannel-java")
    }
    shade("dev.opencollab:libdatachannel-java-arch-detect:0.24.5.0-20260921.140330-12")
    shade("com.microsoft.signalr.messagepack:signalr-messagepack:9.0.4")
    // SignalR still requests MessagePack 0.8.20 and Jackson 2.9 transitively.
    // Keep the embedded adapter and Jackson 2 jars compatible with Jackson 3 hosts.
    shade("org.msgpack:jackson-dataformat-msgpack:0.9.12")
    shade("com.fasterxml.jackson.core:jackson-annotations:2.22")
    shade("com.fasterxml.jackson.core:jackson-core:2.22.3")
    shade("com.fasterxml.jackson.core:jackson-databind:2.22.3")
}

includeTransitiveJijDependencies()

tasks.withType<Jar>().configureEach {
    manifest.attributes["Implementation-Vendor"] = "StackAnvil"
}

tasks.test {
    useJUnitPlatform()
}

// Releases assemble the helpers built on each OS into one resource directory.
// Local builds embed the helper for the build host.
val prebuiltPersonaHelpers = providers.environmentVariable("STACKANVIL_NATIVE_ASSETS")
val nativeRoot = layout.projectDirectory.dir("native/persona-assets")
val hostOs = System.getProperty("os.name").lowercase().let {
    when { it.contains("win") -> "windows"; it.contains("mac") -> "macos"; else -> "linux" }
}
val hostArch = System.getProperty("os.arch").lowercase().let {
    when (it) { "amd64", "x86_64" -> "x86_64"; "arm64", "aarch64" -> "aarch64"; else -> error("Unsupported package helper architecture: $it") }
}
val helperName = "persona-assets" + if (hostOs == "windows") ".exe" else ""
val headlessHelperName = "persona-assets-headless" + if (hostOs == "windows") ".exe" else ""
val helperResources = layout.buildDirectory.dir("persona-helper-resources")
val buildPersonaHelper = tasks.register<Exec>("buildPersonaHelper") {
    onlyIf { !prebuiltPersonaHelpers.isPresent }
    workingDir(nativeRoot)
    commandLine("cargo", "+1.98.1", "build", "--release", "--locked")
    inputs.files(nativeRoot.file("Cargo.toml"), nativeRoot.file("Cargo.lock"))
    inputs.dir(nativeRoot.dir("src"))
    outputs.file(nativeRoot.file("target/release/$helperName"))
}
val buildHeadlessPersonaHelper = tasks.register<Exec>("buildHeadlessPersonaHelper") {
    onlyIf { !prebuiltPersonaHelpers.isPresent }
    workingDir(nativeRoot)
    commandLine("cargo", "+1.98.1", "build", "--release", "--locked", "--no-default-features", "--target-dir", "target/headless")
    inputs.files(nativeRoot.file("Cargo.toml"), nativeRoot.file("Cargo.lock"))
    inputs.dir(nativeRoot.dir("src"))
    outputs.file(nativeRoot.file("target/headless/release/$helperName"))
}
val embedPersonaHelper = tasks.register("embedPersonaHelper") {
    if (prebuiltPersonaHelpers.isPresent) {
        inputs.dir(prebuiltPersonaHelpers)
    } else {
        dependsOn(buildPersonaHelper, buildHeadlessPersonaHelper)
        inputs.file(nativeRoot.file("target/release/$helperName"))
        inputs.file(nativeRoot.file("target/headless/release/$helperName"))
    }
    inputs.files(nativeRoot.file("LICENSE"), nativeRoot.file("NOTICE"))
    outputs.dir(helperResources)
    doLast {
        val root = helperResources.get().asFile
        root.deleteRecursively()
        if (prebuiltPersonaHelpers.isPresent) {
            copy { from(prebuiltPersonaHelpers); into(root.resolve("assets/viafabricplus-bedrock/native")) }
        } else {
            val directory = root.resolve("assets/viafabricplus-bedrock/native/$hostOs-$hostArch")
            directory.mkdirs()
            for ((name, source) in listOf(
                helperName to nativeRoot.file("target/release/$helperName").asFile,
                headlessHelperName to nativeRoot.file("target/headless/release/$helperName").asFile,
            )) {
                source.copyTo(directory.resolve(name), overwrite = true)
                val digest = MessageDigest.getInstance("SHA-256").digest(source.readBytes())
                directory.resolve("$name.sha256").writeText(HexFormat.of().formatHex(digest) + "\n")
            }
        }
        val notices = root.resolve("assets/viafabricplus-bedrock/native")
        nativeRoot.file("LICENSE").asFile.copyTo(notices.resolve("LICENSE"), overwrite = true)
        nativeRoot.file("NOTICE").asFile.copyTo(notices.resolve("NOTICE"), overwrite = true)
    }
}
sourceSets.main { resources.srcDir(embedPersonaHelper) }
tasks.processResources { dependsOn(embedPersonaHelper) }
