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

loom.runs.named("clientGameTest") {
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

// Stands in for the old AdvancedChat, which does not exist for every version of the game
val oldModJar = tasks.register<Jar>("oldModJar") {
    archiveClassifier = "old-mod"
    destinationDirectory = layout.buildDirectory.dir("gametest")
    from("src/gametest/old-mod")
}

// Other mods that should run along: -Pmods=<folder with jars>, or -Pmods=old for the old AdvancedChat
val otherMods = providers.gradleProperty("mods").orElse("").get()

// The same tests against the jar players install, which also proves that all nested modules load
tasks.register<ClientProductionRunTask>("runReleaseJarTest") {
    mods.from(gametestJar)
    if (otherMods == "old") {
        mods.from(oldModJar)
    } else if (otherMods.isNotEmpty()) {
        mods.from(fileTree(otherMods) { include("*.jar") })
    }
    jvmArgs.add("-Dfabric.client.gametest")
    jvmArgs.add("-Dadvancedchat.test.backend=$backend")
    jvmArgs.add("-Dadvancedchat.test.only=$onlyChecks")
    runDir = layout.buildDirectory.dir("run/releaseJarTest-$backend")

    // Settings and keys of an earlier run would change the next one
    val stored = listOf("config/advancedchat-next", "options.txt").map { runDir.file(it).get().asFile }
    doFirst { stored.forEach { it.deleteRecursively() } }
}

// A released mod instead of the one built here: -Pclient=<jar>
val olderClient = providers.gradleProperty("client").orElse("").get()

// The plugins on real servers, together with the mod players install. Needs scripts/servers.sh once and -Peula=true.
tasks.register<ClientProductionRunTask>("runServersTest") {
    val servers = file(providers.gradleProperty("servers").orElse(rootProject.file(".servers").path).get())
    val examples = project(":core").layout.buildDirectory.file("examples/setup.json").get().asFile
    val plugins = listOf("paper", "velocity").associateWith { project(":$it").tasks.named<Jar>("jar") }
    dependsOn(":core:writeExamples", plugins.values)
    mods.from(gametestJar)
    var expected = examples
    if (olderClient.isNotEmpty()) {
        val version = File(olderClient).name.removePrefix("advancedchat-next-").removeSuffix(".jar")
        expected = rootProject.file("core/src/test/resources/compat/$version/setup.json")
        mods.setFrom(olderClient, gametestJar, configurations.named("productionRuntimeMods"))
    }
    jvmArgs.add("-Dfabric.client.gametest")
    jvmArgs.add("-Dadvancedchat.test.backend=$backend")
    jvmArgs.add("-Dadvancedchat.test.servers=$servers")
    jvmArgs.add("-Dadvancedchat.test.setup=$examples")
    jvmArgs.add("-Dadvancedchat.test.expected=$expected")
    plugins.forEach { (name, jar) ->
        jvmArgs.add(jar.flatMap { it.archiveFile }.map { "-Dadvancedchat.test.plugin.$name=${it.asFile}" })
    }
    jvmArgs.add("-Dcom.mojang.eula.agree=${providers.gradleProperty("eula").orElse("false").get()}")
    runDir = layout.buildDirectory.dir("run/serversTest-${if (olderClient.isEmpty()) "new" else "older"}")

    val stored = listOf("config/advancedchat-next", "options.txt", "servers").map { runDir.file(it).get().asFile }
    doFirst { stored.forEach { it.deleteRecursively() } }
}

tasks.jar {
    from(rootProject.file("LICENSE")) { into("META-INF") }
}

tasks.processResources {
    val version = project.version.toString()
    inputs.property("version", version)
    filesMatching("fabric.mod.json") {
        expand("version" to version)
    }
}
