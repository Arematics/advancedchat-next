dependencies {
    "api"(project(":api"))

    // Minecraft always ships Gson, so it is not bundled
    "compileOnly"("com.google.code.gson:gson:2.14.0")
    "testImplementation"("com.google.code.gson:gson:2.14.0")
}

tasks.test {
    // The examples are read from the folder, so a new one is not missed
    inputs.dir("src/test/resources/compat")
    findProperty("compatVersion")?.let { systemProperty("compat.version", it) }
}
