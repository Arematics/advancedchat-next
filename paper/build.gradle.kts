val paperVersion = providers.gradleProperty("paper_version").get()

base.archivesName = "advancedchat-next-paper"

repositories {
    maven("https://repo.papermc.io/repository/maven-public/") { name = "papermc" }
}

// The rules for configurations and views are the same as in the mod, so the plugin ships them
val bundled = configurations.create("bundled") { isTransitive = false }

dependencies {
    compileOnly("io.papermc.paper:paper-api:$paperVersion")
    testImplementation("io.papermc.paper:paper-api:$paperVersion")
    api(project(":api"))
    implementation(project(":core"))
    bundled(project(":api"))
    bundled(project(":core"))
}

tasks.jar {
    from(rootProject.file("LICENSE")) { into("META-INF") }
    from(bundled.elements.map { files -> files.map { zipTree(it) } })
}

// Uses the service like another plugin, for scripts/paper-test.sh
val testPlugin = sourceSets.create("testPlugin")

dependencies {
    "testPluginCompileOnly"("io.papermc.paper:paper-api:$paperVersion")
    "testPluginCompileOnly"(files(sourceSets.main.map { it.output }))
}

tasks.register<Jar>("testPluginJar") {
    archiveClassifier = "test-plugin"
    destinationDirectory = layout.buildDirectory.dir("test-plugin")
    from(testPlugin.output)
}

tasks.processResources {
    val version = project.version.toString()
    inputs.property("version", version)
    filesMatching("plugin.yml") {
        expand("version" to version)
    }
}
