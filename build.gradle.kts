import java.util.Properties

plugins {
    `java-library`
}

subprojects {
    apply(plugin = "java-library")

    group = "com.arematics.advancedchat"
    version = rootProject.property("mod_version").toString()

    val minecraftVersion = projectDir.parentFile
    val versionFile = minecraftVersion.resolve("version.properties")
    if (versionFile.exists()) {
        val module = rootDir.resolve(projectDir.name)
        extra["minecraft_name"] = minecraftVersion.name
        Properties().apply { versionFile.inputStream().use(::load) }.forEach { (key, value) -> extra["$key"] = value }
        the<SourceSetContainer>().configureEach {
            java.srcDir(module.resolve("src/$name/java"))
            resources.srcDir(module.resolve("src/$name/resources"))
        }
    }

    repositories {
        mavenCentral()
    }

    dependencies {
        "compileOnlyApi"("org.jetbrains:annotations:26.0.2")
        "testCompileOnly"("org.jetbrains:annotations:26.0.2")
        "testImplementation"(platform("org.junit:junit-bom:6.0.3"))
        "testImplementation"("org.junit.jupiter:junit-jupiter")
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
    }

    tasks.withType<JavaCompile>().configureEach {
        options.release = 25
        options.encoding = "UTF-8"
    }

    tasks.withType<ProcessResources>().configureEach {
        val values = mapOf(
            "version" to version.toString(),
            "minecraft" to findProperty("minecraft_name").toString()
        )
        inputs.properties(values)
        filesMatching(listOf("fabric.mod.json", "plugin.yml", "velocity-plugin.json")) { expand(values) }
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
    }
}
