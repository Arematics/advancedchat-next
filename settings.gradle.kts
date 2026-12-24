pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/") { name = "Fabric" }
        mavenCentral()
        gradlePluginPortal()
    }
    plugins {
        id("net.fabricmc.fabric-loom") version "1.19.7"
    }
}

rootProject.name = "advancedchat-next"

include("api", "core", "ui", "server", "velocity")

val perMinecraftVersion = listOf("platform-mc", "app-fabric", "paper")

file("versions").listFiles { folder -> folder.resolve("version.properties").exists() }!!.sorted().forEach { version ->
    perMinecraftVersion.forEach { module ->
        val folder = version.resolve(module)
        folder.mkdirs()
        include("$module-${version.name}")
        project(":$module-${version.name}").projectDir = folder
        project(":$module-${version.name}").buildFileName = "../../../$module/build.gradle.kts"
    }
}
