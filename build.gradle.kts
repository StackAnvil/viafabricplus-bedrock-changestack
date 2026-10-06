import java.security.MessageDigest
import java.util.HexFormat

plugins {
    id("base.java")
    id("base.fabric")
    id("configuration.transitive_jar_in_jar")
    id("via.maven_publish")
}

val stackAnvilMavenRepo = providers.gradleProperty("stackanvilMavenRepo")
val viaFabricPlusDependency = if (stackAnvilMavenRepo.isPresent) {
    "com.viaversion:viafabricplus:${providers.gradleProperty("stackanvilViaFabricPlusVersion").get()}"
} else {
    libs.viafabricplus.get().toString()
}
val viaBedrockDependency = if (stackAnvilMavenRepo.isPresent) {
    "net.raphimc:ViaBedrock:0.0.31-StackAnvil"
} else {
    libs.viabedrock.get().toString()
}

tasks.withType<Jar>().configureEach {
    manifest.attributes["Implementation-Vendor"] = "StackAnvil"
}

dependencies {
    implementation(viaFabricPlusDependency)
    testImplementation("org.junit.jupiter:junit-jupiter:5.12.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    jarInJar("org.redlance.mochafloats:runtime:6.1.0") {
        exclude(group = "io.netty")
    }

    jarInJar(viaBedrockDependency) {
        exclude(group = "com.mojang", module = "brigadier")
        exclude(group = "at.yawk.lz4", module = "lz4-java")
        exclude(group = "io.netty")
    }
    jarInJar(libs.minecraftauth) {
        exclude(group = "com.google.code.gson", module = "gson")
    }
    jarInJar(libs.netty.transport.raknet) {
        exclude(group = "io.netty")
    }
    jarInJar(libs.netty.transport.nethernet) {
        exclude(group = "io.netty")
        exclude(group = "org.bouncycastle")
        exclude(group = "dev.opencollab", module = "libdatachannel-java")
    }
    jarInJar(libs.libdatachannel.java.arch.detect)
    jarInJar("com.microsoft.signalr.messagepack:signalr-messagepack:9.0.4")
    // SignalR still requests MessagePack 0.8.20 and Jackson 2.9 transitively.
    // Keep the embedded adapter and Jackson 2 jars compatible with Jackson 3 hosts.
    jarInJar("org.msgpack:jackson-dataformat-msgpack:0.9.12")
    jarInJar("com.fasterxml.jackson.core:jackson-annotations:2.22")
    jarInJar("com.fasterxml.jackson.core:jackson-core:2.22.3")
    jarInJar("com.fasterxml.jackson.core:jackson-databind:2.22.3")
}

tasks.test {
    useJUnitPlatform()
    // Licensed cache tests retain two complete libraries to verify readback and reuse.
    if (listOf("STACKANVIL_OFFICIAL_PERSONA", "STACKANVIL_PACKAGE_REQUEST")
            .any { providers.environmentVariable(it).isPresent }) {
        maxHeapSize = "2G"
    }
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
val helperResources = layout.buildDirectory.dir("persona-helper-resources")
val buildPersonaHelper = tasks.register<Exec>("buildPersonaHelper") {
    onlyIf { !prebuiltPersonaHelpers.isPresent }
    workingDir(nativeRoot)
    commandLine("cargo", "+1.98.1", "build", "--release", "--locked")
    inputs.files(nativeRoot.file("Cargo.toml"), nativeRoot.file("Cargo.lock"))
    inputs.dir(nativeRoot.dir("src"))
    outputs.file(nativeRoot.file("target/release/$helperName"))
}
val embedPersonaHelper = tasks.register("embedPersonaHelper") {
    if (prebuiltPersonaHelpers.isPresent) {
        inputs.dir(prebuiltPersonaHelpers)
    } else {
        dependsOn(buildPersonaHelper)
        inputs.file(nativeRoot.file("target/release/$helperName"))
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
            val source = nativeRoot.file("target/release/$helperName").asFile
            source.copyTo(directory.resolve(helperName), overwrite = true)
            val digest = MessageDigest.getInstance("SHA-256").digest(source.readBytes())
            directory.resolve("$helperName.sha256").writeText(HexFormat.of().formatHex(digest) + "\n")
        }
        val notices = root.resolve("assets/viafabricplus-bedrock/native")
        nativeRoot.file("LICENSE").asFile.copyTo(notices.resolve("LICENSE"), overwrite = true)
        nativeRoot.file("NOTICE").asFile.copyTo(notices.resolve("NOTICE"), overwrite = true)
    }
}
sourceSets.main { resources.srcDir(embedPersonaHelper) }
tasks.processResources { dependsOn(embedPersonaHelper) }
