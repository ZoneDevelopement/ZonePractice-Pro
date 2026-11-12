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
    manifest.attributes["paperweight-mappings-namespace"] = "mojang"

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

// Local addon builds (addons/<Name>, gitignored). Each one is built with its own wrapper and deployed with the plugin.
val addonDirs: List<File> = rootProject.layout.projectDirectory.dir("addons").asFile
    .listFiles { dir -> dir.resolve("settings.gradle.kts").isFile && dir.resolve("gradlew").isFile }
    .orEmpty()
    .sortedBy { it.name }

val isWindows = System.getProperty("os.name").lowercase().contains("windows")

val testServersDir: File = rootProject.layout.projectDirectory.dir("test_servers").asFile

val addonBuildTasks = addonDirs.map { addonDir ->
    val addonName = addonDir.name
    val testServers = testServersDir
    tasks.register<Exec>("buildAddon${addonName.filter { it.isLetterOrDigit() }}") {
        group = "distribution"
        description = "Builds the $addonName addon."
        workingDir = addonDir
        commandLine(if (isWindows) listOf("cmd", "/c", "gradlew.bat", "build", "-q") else listOf("./gradlew", "build", "-q"))
        // An addon that does not build against the current API is skipped, not deployed stale.
        isIgnoreExitValue = true
        doLast {
            if (executionResult.get().exitValue != 0) {
                logger.warn("Skipping $addonName: its build failed. Run ./gradlew build in addons/$addonName for details.")
                addonDir.resolve("build/libs").listFiles { file -> file.extension == "jar" }?.forEach { it.delete() }
                testServers.listFiles()?.forEach { it.resolve("plugins/$addonName.jar").delete() }
            }
        }
    }
}

// Replaces the Maven "auto-deploy" profile: ./gradlew deployToTestServers
tasks.register<Copy>("deployToTestServers") {
    group = "distribution"
    description = "Builds the addons and copies the plugin and addon jars into the local test servers."
    doNotTrackState("Copies into live server directories")
    dependsOn(addonBuildTasks)

    val serversDir = testServersDir
    destinationDir = serversDir
    serversDir.listFiles { file -> file.resolve("plugins").isDirectory }.orEmpty().forEach { server ->
        into("${server.name}/plugins") {
            from(tasks.shadowJar)
            rename { "ZonePracticePro.jar" }
        }
        addonDirs.forEach { addonDir ->
            into("${server.name}/plugins") {
                // Newest jar only: build/libs keeps the old version's jar after an addon version bump.
                from(provider {
                    addonDir.resolve("build/libs").listFiles { file ->
                        file.name.startsWith("${addonDir.name}-") && file.name.endsWith(".jar") &&
                            listOf("-sources.jar", "-javadoc.jar", "-plain.jar").none { file.name.endsWith(it) }
                    }.orEmpty().sortedByDescending { it.lastModified() }.take(1)
                })
                rename { "${addonDir.name}.jar" }
            }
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

// End-to-end scenarios with Mineflayer bots against a real Paper server (needs Node.js and network on first run).
val e2eInstall = tasks.register<Exec>("e2eInstall") {
    group = "verification"
    description = "Installs the E2E Node dependencies."
    workingDir = rootProject.file("e2e")
    commandLine("npm", "ci")
    inputs.file(rootProject.file("e2e/package-lock.json"))
    outputs.dir(rootProject.file("e2e/node_modules"))
}

tasks.register<Exec>("e2eTest") {
    group = "verification"
    description = "Runs the Mineflayer end-to-end scenarios against a fresh Paper 1.21.11 server."
    dependsOn(tasks.shadowJar, e2eInstall)
    doNotTrackState("Starts a live server")
    workingDir = rootProject.file("e2e")
    commandLine("node", "run.js")
    environment("ZPP_JAR", tasks.shadowJar.get().archiveFile.get().asFile.absolutePath)
    environment("ZPP_PACKETEVENTS", libs.versions.packetevents.get())
}
