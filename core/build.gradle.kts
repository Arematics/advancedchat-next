dependencies {
    "api"(project(":api"))

    // Minecraft always ships Gson, so it is not bundled
    "compileOnly"("com.google.code.gson:gson:2.14.0")
    "testImplementation"("com.google.code.gson:gson:2.14.0")
}

tasks.test {
    // The examples are read from the folder, so a new one is not missed
    inputs.dir("src/test/resources/compat")
}

// For scripts/compat-examples.sh and the tests with real servers
tasks.register<JavaExec>("writeExamples") {
    val examples = layout.buildDirectory.dir("examples").get().asFile
    classpath = sourceSets["test"].runtimeClasspath
    mainClass = "com.arematics.advancedchat.core.compat.Examples"
    args(examples.path)
    inputs.files(classpath)
    outputs.dir(examples)
    doFirst { examples.deleteRecursively() }
}
