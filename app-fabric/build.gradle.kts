import net.fabricmc.loom.task.prod.ClientProductionRunTask

plugins {
    id("net.fabricmc.fabric-loom")
}

val minecraftVersion = providers.gradleProperty("minecraft_version").get()
val loaderVersion = providers.gradleProperty("loader_version").get()
val fabricApiVersion = providers.gradleProperty("fabric_api_version").get()
val owoVersion = providers.gradleProperty("owo_version").get()

base.archivesName = "advancedchat-next"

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
    include("io.wispforest:owo-lib:$owoVersion")

    listOf(":api", ":core", ":platform-mc-26.3", ":ui-owo").forEach { module ->
        implementation(project(module))
        include(project(module))
    }
}

fabricApi {
    configureTests {
        createSourceSet = true
        modId = "advancedchat-gametest"
        enableGameTests = false
        enableClientGameTests = true
        clearRunDirectory = true
    }
}

// Minecraft draws with OpenGL or Vulkan, so the adapters are tested with both: -Pbackend=opengl|vulkan
val backend = providers.gradleProperty("backend").orElse("opengl").get()

// For a quick look at one part: -Ponly=filters,input. Names are in AdapterTest.
val onlyChecks = providers.gradleProperty("only").orElse("").get()

// Address of a running Paper server, see scripts/paper-test.sh
val testServer = providers.gradleProperty("server").orElse("").get()

loom.runs.named("clientGameTest") {
    jvmArguments.add("-Dadvancedchat.test.server=$testServer")
    jvmArguments.add("-Dadvancedchat.test.backend=$backend")
    jvmArguments.add("-Dadvancedchat.test.only=$onlyChecks")
    runDirectory = layout.buildDirectory.dir("run/clientGameTest-$backend")
}

dependencies {
    "productionRuntimeMods"("net.fabricmc.fabric-api:fabric-api:$fabricApiVersion")
    "productionRuntimeMods"(fabricApi.module("fabric-client-gametest-api-v1", fabricApiVersion))
}

val gametestJar = tasks.register<Jar>("gametestJar") {
    archiveClassifier = "gametest"
    destinationDirectory = layout.buildDirectory.dir("gametest")
    from(sourceSets["gametest"].output)
}

// The same tests against the jar players install, which also proves that all nested modules load
tasks.register<ClientProductionRunTask>("runReleaseJarTest") {
    mods.from(gametestJar)
    jvmArgs.add("-Dfabric.client.gametest")
    jvmArgs.add("-Dadvancedchat.test.server=$testServer")
    jvmArgs.add("-Dadvancedchat.test.backend=$backend")
    runDir = layout.buildDirectory.dir("run/releaseJarTest-$backend")

    // Settings of an aborted run would change the next one
    val settings = runDir.dir("config/advancedchat-next").get().asFile
    doFirst { settings.deleteRecursively() }
}

tasks.processResources {
    val version = project.version.toString()
    inputs.property("version", version)
    filesMatching("fabric.mod.json") {
        expand("version" to version)
    }
}
