pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/") { name = "Fabric" }
        mavenCentral()
        gradlePluginPortal()
    }
    plugins {
        id("net.fabricmc.fabric-loom") version "1.18.4"
    }
}

rootProject.name = "advancedchat-next"

include("api", "core")

include("platform-mc-26.3", "ui-owo", "app-fabric")

include("server", "paper", "velocity")
