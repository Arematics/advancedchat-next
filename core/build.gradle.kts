dependencies {
    "api"(project(":api"))

    "compileOnly"("com.google.code.gson:gson:2.14.0")
    "testImplementation"("com.google.code.gson:gson:2.14.0")
}

tasks.test {
    inputs.dir("src/test/resources/compat")
    findProperty("compatVersion")?.let { systemProperty("compat.version", it) }
}
