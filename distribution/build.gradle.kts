plugins {
    alias(libs.plugins.shadow)
    alias(libs.plugins.hangar.publish)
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
        "**/*.md",
        "**/*.MD",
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

    val serversDir = rootProject.layout.projectDirectory.dir("test_servers").asFile
    destinationDir = serversDir
    serversDir.listFiles { file -> file.resolve("plugins").isDirectory }.orEmpty().forEach { server ->
        into("${server.name}/plugins") {
            from(tasks.shadowJar)
            rename { "ZonePracticePro.jar" }
        }
    }
}

// Hangar (hangar.papermc.io) publishing. Mirrors the Modrinth release: the CI
// `Publish to Hangar` step runs publishPluginPublicationToHangar when publishing.
// Inputs come from Gradle properties / env so the build stays inert without them:
//   -PhangarSlug=<project slug>      (hangar.papermc.io/<owner>/<slug>)
//   -PhangarChannel=<channel>        (default "Release"; must exist on the project)
//   -PhangarGameVersions=a,b,c       (exact Minecraft versions Hangar accepts)
//   HANGAR_API_TOKEN env             (API key with create_version permission)
//   HANGAR_CHANGELOG env             (optional release notes)
hangarPublish {
    publications.register("plugin") {
        version = project.version as String
        id = providers.gradleProperty("hangarSlug").getOrElse("ZonePracticePro")
        channel = providers.gradleProperty("hangarChannel").getOrElse("Release")
        changelog = providers.environmentVariable("HANGAR_CHANGELOG").orNull
        apiKey = providers.environmentVariable("HANGAR_API_TOKEN")

        platforms {
            paper {
                jar = tasks.shadowJar.flatMap { it.archiveFile }
                platformVersions = providers.gradleProperty("hangarGameVersions")
                    .getOrElse("1.21.11")
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
            }
        }
    }
}
