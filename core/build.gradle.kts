dependencies {
    "api"(project(":api"))

    // Minecraft always ships Gson, so it is not bundled
    "compileOnly"("com.google.code.gson:gson:2.14.0")
    "testImplementation"("com.google.code.gson:gson:2.14.0")
}
