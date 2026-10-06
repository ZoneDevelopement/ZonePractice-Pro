plugins {
    alias(libs.plugins.shadow)
}

dependencies {
    implementation(project(":core"))
}

tasks.jar {
    enabled = false
}

tasks.shadowJar {
    archiveFileName = "ZonePracticePro-${project.version}.jar"
    mergeServiceFiles()

    exclude(
        "META-INF/maven/**",
        "META-INF/proguard/**",
        "META-INF/*.SF",
        "META-INF/*.DSA",
        "META-INF/*.RSA",
        "**/module-info.class",
        "org/intellij/**",
        "org/jetbrains/**",
        "org/jspecify/**",
        "**/.DS_Store",
    )

    val shadedBase = "dev.nandi0813.practice.dependencies"
    relocate("net.megavex.scoreboardlibrary", "$shadedBase.sidebar")
    relocate("dev.dejvokep.boostedyaml", "$shadedBase.boostedyaml")
    relocate("net.wesjd.anvilgui", "$shadedBase.anvilgui")
    relocate("dev.nandi0813.license", "$shadedBase.license")
    relocate("org.bstats", "$shadedBase.bstats")
    relocate("dev.faststats", "$shadedBase.faststats")
    relocate("org.objectweb.asm", "$shadedBase.asm")
    relocate("com.zaxxer.hikari", "$shadedBase.hikari")
    relocate("org.mariadb.jdbc", "$shadedBase.mariadb")
}

tasks.assemble {
    dependsOn(tasks.shadowJar)
}

// Replaces the Maven "auto-deploy" profile: ./gradlew deployToTestServers
tasks.register<Copy>("deployToTestServers") {
    group = "distribution"
    description = "Copies the plugin jar into the local test servers."
    doNotTrackState("Copies into live server directories")

    destinationDir = rootProject.layout.projectDirectory.dir("test_servers").asFile
    listOf("1.21.11", "1.21.11_base", "26.1").forEach { server ->
        into("$server/plugins") {
            from(tasks.shadowJar)
            rename { "ZonePracticePro.jar" }
        }
    }
}
