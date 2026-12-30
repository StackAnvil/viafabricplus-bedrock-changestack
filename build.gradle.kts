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
    "net.raphimc:ViaBedrock:${providers.gradleProperty("stackanvilViaBedrockVersion").get()}"
} else {
    libs.viabedrock.get().toString()
}

// StackAnvil builds bundle the natives of its pinned libdatachannel-java fork release
val stackAnvilLibDataChannelVersion = providers.gradleProperty("stackanvilLibDataChannelVersion")
if (stackAnvilLibDataChannelVersion.isPresent) {
    configurations.configureEach {
        resolutionStrategy.eachDependency {
            // Later transports require withDataChannelDscp, absent from the pinned native binding.
            if (requested.group == "org.cloudburstmc.netty" && requested.name == "netty-transport-nethernet") {
                useVersion("2.0.0.CR6-20261030.131938-23")
            }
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
    testImplementation("io.github.douira:glsl-transformer:3.0.0-pre3")
    testImplementation("maven.modrinth:iris:ZPKMScvh")
    testImplementation("org.junit.jupiter:junit-jupiter:5.12.2")
    testImplementation("org.lwjgl:lwjgl-egl:3.4.3")
    testImplementation("org.mockito:mockito-core:5.24.0")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
    maxHeapSize = "2G"
}

dependencies {
    implementation(viaFabricPlusDependency)

    jarInJar("net.pistonmaster.stackanvil:bedrock-camera:0.2.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-movement:0.4.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-forms:0.5.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-environment:0.4.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-blocks:0.3.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-realms:0.1.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-social:0.1.1") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-emotes:0.2.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-marketplace:0.1.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-inventory:0.5.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-maps:0.2.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-items:0.1.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-bridge:0.1.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-creative:0.1.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-cooking:0.1.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-pack-conversion:0.1.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-blob-cache:0.1.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-molang:0.2.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-servers:0.1.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-biomes:0.1.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-palettes:0.1.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-replay:0.4.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-actors:0.3.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-containers:0.3.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-resource-packs:0.3.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-models:0.3.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-interactions:0.2.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-animation:0.3.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-chunks:0.3.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-attributes:0.1.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-structures:0.1.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-dialogue:0.1.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-shapes:0.1.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-text:0.2.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-skins:0.4.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-commands:0.2.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-lighting:0.1.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-fonts:0.2.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-hud:0.4.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-crafting:0.4.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-party:0.1.1") { isTransitive = false }
    jarInJar(viaBedrockDependency) {
        exclude(group = "org.joml", module = "joml") // Minecraft provides JOML.
        exclude(group = "com.mojang", module = "brigadier")
        exclude(group = "at.yawk.lz4", module = "lz4-java")
        exclude(group = "io.netty")
    }
    jarInJar(libs.minecraftauth) {
        exclude(group = "com.google.code.gson", module = "gson")
    }

    compileOnly("dev.kastle.netty:netty-transport-raknet:1.7.0")
    compileOnly("net.fabricmc.fabric-api:fabric-renderer-api-v1:14.0.1+eec4cc519c")
    // Optional integration only. EntityCulling supplies the public whitelist API.
    compileOnly("maven.modrinth:entityculling:YuGJTeFm")
    // Optional integration only. Iris supplies these classes when installed.
    compileOnly("maven.modrinth:iris:ZPKMScvh")
    compileOnly("io.github.douira:glsl-transformer:3.0.0-pre3")
    // Minecraft supplies LWJGL, Gson and Fabric Loader. XZ is already embedded below.
    val oreUiVersion = "0.1.0"
    jarInJar("net.pistonmaster.stackanvil:oreui-core:$oreUiVersion") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:oreui-minecraft:$oreUiVersion") { isTransitive = false }

    // Reads the bundled resource archives, which are stored ZIPs inside xz streams.
    jarInJar("org.tukaani:xz:1.12")
    jarInJar("net.pistonmaster.stackanvil:bedrock-audio:0.3.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:persona:0.4.0") { isTransitive = false }
    // Embed the decoder runtime once for both composite and Maven builds.
    jarInJar("io.github.jaredmdobson:concentus:1.0.2")

    jarInJar("net.pistonmaster.stackanvil:nethernet:0.1.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-assets:0.3.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:bedrock-particles:0.5.0") { isTransitive = false }
    jarInJar("net.pistonmaster.stackanvil:json-ui:0.6.0") { isTransitive = false }
    jarInJar("io.nayuki:qrcodegen:1.8.0")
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

val bundledBedrockAssets = providers.gradleProperty("bedrockBuiltinAssets")
if (bundledBedrockAssets.isPresent) {
    sourceSets.main { resources.srcDir(bundledBedrockAssets) }
}
