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

// Pure Java
include("api", "core")

// Adapters: the only modules that may know Minecraft or owo-lib
include("platform-mc-26.3", "ui-owo", "app-fabric")

// The plugins for servers and proxies, and what they share
include("server", "paper", "velocity")
