dependencies {
    // Provided by the server or other plugins at runtime
    compileOnly(libs.paper.api)
    compileOnly(libs.packetevents.spigot)
    compileOnly(libs.placeholderapi)
    compileOnly(libs.tab.api)
    compileOnly(libs.fawe.core)
    compileOnly(libs.fawe.bukkit)

    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)

    // Shaded into the distribution jar
    implementation(libs.json)
    implementation(libs.hikaricp)
    implementation(libs.mariadb)
    implementation(libs.boostedyaml)
    implementation(libs.anvilgui)
    implementation(libs.bstats.bukkit)
    implementation(libs.faststats.bukkit)
    implementation(libs.scoreboard.library.api)
    runtimeOnly(libs.scoreboard.library.implementation)
    implementation(libs.zonepractice.api)
}

tasks.processResources {
    val pluginVersion = project.version.toString()
    inputs.property("version", pluginVersion)
    filesMatching("plugin.yml") {
        filter { line -> line.replace("\${project.version}", pluginVersion) }
    }
}

// ProGuard name obfuscation of the plugin classes. Enabled with -Pobfuscate=true (CI does this when publishing).
val proguard: Configuration by configurations.creating

dependencies {
    proguard(libs.proguard.base)
}

val obfuscate = providers.gradleProperty("obfuscate").map(String::toBoolean).getOrElse(false)
val toolchains = extensions.getByType<JavaToolchainService>()
val proguardLauncher = toolchains.launcherFor { languageVersion = JavaLanguageVersion.of(25) }
val obfuscatedJar = layout.buildDirectory.file("obfuscated/core-obfuscated.jar")
val obfuscationMapping = layout.buildDirectory.file("obfuscated/mapping.txt")

val obfuscateJar = tasks.register<JavaExec>("obfuscateJar") {
    group = "build"
    description = "Obfuscates the plugin classes with ProGuard."
    notCompatibleWithConfigurationCache("ProGuard obfuscation task uses dynamic jmods lookup")

    val inputJar = tasks.jar.flatMap { it.archiveFile }
    val rules = layout.projectDirectory.file("proguard.pro")
    val libraries: FileCollection = configurations.compileClasspath.get()
    val jmodsDir = proguardLauncher.map { it.metadata.installationPath.dir("jmods") }

    classpath = proguard
    mainClass = "proguard.ProGuard"
    javaLauncher = proguardLauncher

    inputs.file(inputJar)
    inputs.file(rules)
    inputs.files(libraries)
    outputs.file(obfuscatedJar)
    outputs.file(obfuscationMapping)

    argumentProviders.add(CommandLineArgumentProvider {
        fun quoted(file: File) = "'" + file.absolutePath + "'"
        buildList {
            add("-injars"); add(quoted(inputJar.get().asFile))
            add("-outjars"); add(quoted(obfuscatedJar.get().asFile))
            libraries.files.forEach { add("-libraryjars"); add(quoted(it)) }
            val jmods = jmodsDir.get().asFile.listFiles { file -> file.name.endsWith(".jmod") }
                ?: error("No jmods directory in the Java toolchain; ProGuard needs it")
            jmods.sortedBy { it.name }.forEach {
                add("-libraryjars"); add(quoted(it) + "(!**.jar;!module-info.class)")
            }
            add("-printmapping"); add(quoted(obfuscationMapping.get().asFile))
            add("-include"); add(quoted(rules.asFile))
        }
    })
}

if (obfuscate) {
    configurations.named("runtimeElements") {
        outgoing.artifacts.clear()
        outgoing.artifact(obfuscatedJar) { builtBy(obfuscateJar) }
    }
}
