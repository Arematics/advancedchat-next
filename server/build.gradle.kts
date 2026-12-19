// What the plugins for Paper and Velocity have in common. Both bring SnakeYAML and Gson along.
dependencies {
    api(project(":core"))
    compileOnly("com.google.code.gson:gson:2.14.0")
    compileOnly("org.yaml:snakeyaml:2.2")
    testImplementation("com.google.code.gson:gson:2.14.0")
    testImplementation("org.yaml:snakeyaml:2.2")
}
