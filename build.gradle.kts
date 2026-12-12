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
    "net.raphimc:ViaBedrock:0.0.32-StackAnvil"
} else {
    libs.viabedrock.get().toString()
}

// StackAnvil builds bundle the natives of its pinned libdatachannel-java fork release
val stackAnvilLibDataChannelVersion = providers.gradleProperty("stackanvilLibDataChannelVersion")
if (stackAnvilLibDataChannelVersion.isPresent) {
    configurations.configureEach {
        resolutionStrategy.eachDependency {
            if (requested.group == "dev.opencollab" && requested.name.startsWith("libdatachannel-java")) {
                useVersion(stackAnvilLibDataChannelVersion.get())
            }
        }
    }
}

tasks.withType<Jar>().configureEach {
    manifest.attributes["Implementation-Vendor"] = "StackAnvil"
}

val bedrockOreUiShaper = providers.gradleProperty("bedrockOreUiShaper")
if (bedrockOreUiShaper.isPresent) {
    sourceSets.main { resources.srcDir(bedrockOreUiShaper) }
    sourceSets.test { resources.srcDir(bedrockOreUiShaper) }
    tasks.withType<Test>().configureEach {
        jvmArgs("--enable-native-access=ALL-UNNAMED")
    }
}

dependencies {
    compileOnly("dev.kastle.netty:netty-transport-raknet:1.7.0")
    // Optional integration only. EntityCulling supplies the public whitelist API.
    compileOnly("maven.modrinth:entityculling:YuGJTeFm")
    implementation(viaFabricPlusDependency)
    // Optional integration only. Iris supplies these classes when installed.
    compileOnly("maven.modrinth:iris:vTN4NRGW")
    compileOnly("io.github.douira:glsl-transformer:3.0.0-pre3")
    testImplementation("maven.modrinth:iris:vTN4NRGW")
    testImplementation("io.github.douira:glsl-transformer:3.0.0-pre3")
    testImplementation("org.lwjgl:lwjgl-egl:3.4.3")
    testImplementation("org.mockito:mockito-core:5.24.0")

    jarInJar("org.redlance.mochafloats:runtime:6.1.0") {
        exclude(group = "io.netty")
    }
    // Reads the bundled resource archives, which are stored ZIPs inside xz streams.
    jarInJar("org.tukaani:xz:1.12")
    // Decodes the bundled sound banks, which the bundler stores as Opus.
    jarInJar("io.github.jaredmdobson:concentus:1.0.2")

    jarInJar(viaBedrockDependency) {
        exclude(group = "com.mojang", module = "brigadier")
        exclude(group = "at.yawk.lz4", module = "lz4-java")
        exclude(group = "io.netty")
    }
    jarInJar(libs.minecraftauth) {
        exclude(group = "com.google.code.gson", module = "gson")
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

    testImplementation("org.junit.jupiter:junit-jupiter:5.12.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
    maxHeapSize = "2G"
}

val bundledBedrockAssets = providers.gradleProperty("bedrockBuiltinAssets")
if (bundledBedrockAssets.isPresent) {
    sourceSets.main { resources.srcDir(bundledBedrockAssets) }
}
