plugins {
    id("net.fabricmc.fabric-loom")
}

val minecraftVersion = providers.gradleProperty("minecraft_version").get()
val loaderVersion = providers.gradleProperty("loader_version").get()
val fabricApiVersion = providers.gradleProperty("fabric_api_version").get()
val owoVersion = providers.gradleProperty("owo_version").get()

repositories {
    maven(rootProject.file(".local-maven")) {
        content { includeModule("io.wispforest", "owo-lib") }
    }
    maven("https://maven.wispforest.io") {
        content { includeGroupByRegex("io\\.wispforest.*") }
    }
    maven("https://jitpack.io") {
        content { includeGroup("com.github.kdl-org") }
    }
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")
    implementation("net.fabricmc:fabric-loader:$loaderVersion")
    implementation("net.fabricmc.fabric-api:fabric-api:$fabricApiVersion")
    implementation("io.wispforest:owo-lib:$owoVersion")
    api(project(":api"))
}
