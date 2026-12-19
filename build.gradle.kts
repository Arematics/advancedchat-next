plugins {
    `java-library`
}

// Minecraft and owo-lib must never be added here or to api/core: only the adapter modules may know them.
subprojects {
    apply(plugin = "java-library")

    group = "com.arematics.advancedchat"
    version = rootProject.property("mod_version").toString()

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

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
    }
}
