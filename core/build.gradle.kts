dependencies {
    "api"(project(":api"))

    "compileOnly"("com.google.code.gson:gson:2.14.0")
    "testImplementation"("com.google.code.gson:gson:2.14.0")
}

tasks.test {
    inputs.dir("src/test/resources/compat")
}

tasks.register<JavaExec>("writeExamples") {
    val examples = layout.buildDirectory.dir("examples").get().asFile
    classpath = sourceSets["test"].runtimeClasspath
    mainClass = "com.arematics.advancedchat.core.compat.Examples"
    args(examples.path)
    inputs.files(classpath)
    outputs.dir(examples)
    doFirst { examples.deleteRecursively() }
}
