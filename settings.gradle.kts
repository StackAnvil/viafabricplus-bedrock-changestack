pluginManagement {
    includeBuild("build-logic")

    repositories {
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/")
    }
}

plugins {
    id("base.settings")
    id("base.fabric_settings")
}

dependencyResolutionManagement {
    repositories {
        maven("https://stackanvil-maven.pistonmaster.net/") {
            content {
                includeModule("net.pistonmaster.stackanvil", "nethernet")
                includeModule("net.pistonmaster.stackanvil", "bedrock-assets")
                includeModule("net.pistonmaster.stackanvil", "bedrock-maps")
                includeModule("net.pistonmaster.stackanvil", "bedrock-items")
                includeModule("net.pistonmaster.stackanvil", "bedrock-bridge")
                includeModule("net.pistonmaster.stackanvil", "bedrock-creative")
                includeModule("net.pistonmaster.stackanvil", "bedrock-cooking")
                includeModule("net.pistonmaster.stackanvil", "bedrock-pack-conversion")
                includeModule("net.pistonmaster.stackanvil", "bedrock-blob-cache")
                includeModule("net.pistonmaster.stackanvil", "bedrock-molang")
                includeModule("net.pistonmaster.stackanvil", "bedrock-servers")
                includeModule("net.pistonmaster.stackanvil", "bedrock-biomes")
                includeModule("net.pistonmaster.stackanvil", "bedrock-palettes")
                includeModule("net.pistonmaster.stackanvil", "bedrock-replay")
                includeModule("net.pistonmaster.stackanvil", "bedrock-actors")
                includeModule("net.pistonmaster.stackanvil", "bedrock-containers")
                includeModule("net.pistonmaster.stackanvil", "bedrock-resource-packs")
                includeModule("net.pistonmaster.stackanvil", "bedrock-models")
                includeModule("net.pistonmaster.stackanvil", "bedrock-interactions")
                includeModule("net.pistonmaster.stackanvil", "bedrock-animation")
                includeModule("net.pistonmaster.stackanvil", "bedrock-chunks")
                includeModule("net.pistonmaster.stackanvil", "bedrock-attributes")
                includeModule("net.pistonmaster.stackanvil", "bedrock-structures")
                includeModule("net.pistonmaster.stackanvil", "bedrock-dialogue")
                includeModule("net.pistonmaster.stackanvil", "bedrock-shapes")
                includeModule("net.pistonmaster.stackanvil", "bedrock-text")
                includeModule("net.pistonmaster.stackanvil", "bedrock-skins")
                includeModule("net.pistonmaster.stackanvil", "bedrock-commands")
                includeModule("net.pistonmaster.stackanvil", "bedrock-lighting")
                includeModule("net.pistonmaster.stackanvil", "bedrock-fonts")
                includeModule("net.pistonmaster.stackanvil", "bedrock-hud")
                includeModule("net.pistonmaster.stackanvil", "bedrock-crafting")
                includeModule("net.pistonmaster.stackanvil", "bedrock-party")
                includeModule("net.pistonmaster.stackanvil", "bedrock-particles")
                includeModule("net.pistonmaster.stackanvil", "json-ui")
            }
        }
        val stackAnvilMavenRepo = providers.gradleProperty("stackanvilMavenRepo")
        if (stackAnvilMavenRepo.isPresent) {
            exclusiveContent {
                forRepository {
                    maven(stackAnvilMavenRepo.get()) { name = "StackAnvilPinnedViaFabricPlus" }
                }
                filter {
                    includeModule("com.viaversion", "viafabricplus")
                    includeModule("com.viaversion", "viafabricplus-api")
                }
            }
            maven(stackAnvilMavenRepo.get()) { name = "StackAnvilLocal" }
        }
        exclusiveContent {
            forRepository { maven("https://stackanvil-maven.pistonmaster.net/") }
            filter {
                includeModule("net.pistonmaster.stackanvil", "bedrock-audio")
                includeModule("net.pistonmaster.stackanvil", "persona")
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
        maven("https://api.modrinth.com/maven") {
            content {
                includeModule("maven.modrinth", "iris")
                includeModule("maven.modrinth", "entityculling")
            }
        }

        maven("https://jitpack.io") {
            content {
                includeGroup("com.github.oryxel1.CubeConverter")
                includeGroup("com.github.AlexProgrammerDE.CubeConverter")
            }
        }
    }
}

rootProject.name = "viafabricplus-bedrock"

dependencyResolutionManagement.repositories {
    exclusiveContent {
        forRepository { maven("https://stackanvil-maven.pistonmaster.net/") }
        filter {
            includeModule("net.pistonmaster.stackanvil", "oreui-core")
            includeModule("net.pistonmaster.stackanvil", "oreui-minecraft")
        }
    }
}
