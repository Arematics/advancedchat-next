import net.fabricmc.loom.task.prod.ClientProductionRunTask

plugins {
    id("net.fabricmc.fabric-loom")
}

val minecraftName = property("minecraft_name").toString()
val fabricApiVersion = property("fabric_api_version").toString()

base.archivesName = "advancedchat-next-fabric-mc$minecraftName"

dependencies {
    minecraft("com.mojang:minecraft:${property("minecraft_version")}")
    implementation("net.fabricmc:fabric-loader:${property("loader_version")}")
    implementation("net.fabricmc.fabric-api:fabric-api:$fabricApiVersion")

    listOf(":api", ":core", ":ui", ":platform-mc-$minecraftName").forEach { module ->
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

val backend = providers.gradleProperty("backend").orElse("opengl").get()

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

val oldModJar = tasks.register<Jar>("oldModJar") {
    archiveClassifier = "old-mod"
    destinationDirectory = layout.buildDirectory.dir("gametest")
    from(rootProject.file("app-fabric/src/gametest/old-mod"))
}

val otherMods = providers.gradleProperty("mods").orElse("").get()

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

    val stored = listOf("config/advancedchat-next", "options.txt").map { runDir.file(it).get().asFile }
    doFirst { stored.forEach { it.deleteRecursively() } }
}

val olderClient = providers.gradleProperty("client").orElse("").get()

tasks.register<ClientProductionRunTask>("runServersTest") {
    val servers = file(providers.gradleProperty("servers").orElse(rootProject.file(".servers").path).get())
    val examples = project(":core").layout.buildDirectory.file("examples/setup.json").get().asFile
    val plugins = mapOf("paper" to ":paper-$minecraftName", "velocity" to ":velocity")
        .mapValues { (_, module) -> project(module).tasks.named<Jar>("jar") }
    dependsOn(":core:writeExamples", plugins.values)
    mods.from(gametestJar)
    var expected = examples
    if (olderClient.isNotEmpty()) {
        val version = Regex(".*-(\\d+\\.\\d+\\.\\d+.*)\\.jar").matchEntire(File(olderClient).name)!!.groupValues[1]
        expected = rootProject.file("core/src/test/resources/compat/$version/setup.json")
        mods.setFrom(olderClient, gametestJar, configurations.named("productionRuntimeMods"))
    }
    jvmArgs.add("-Dfabric.client.gametest")
    jvmArgs.add("-Dadvancedchat.test.backend=$backend")
    jvmArgs.add("-Dadvancedchat.test.servers=$servers")
    jvmArgs.add("-Dadvancedchat.test.paper=Paper-$minecraftName.jar")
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
