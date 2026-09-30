import de.florianreuth.baseproject.integration.configureJarInJar
import de.florianreuth.baseproject.integration.includeTransitiveJijDependencies
import de.florianreuth.baseproject.integration.setupFabric
import de.florianreuth.baseproject.setupProject
import de.florianreuth.baseproject.setupViaPublishing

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
