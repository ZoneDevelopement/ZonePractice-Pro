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

    // Tests
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.mockbukkit)
    testImplementation(libs.paper.api)
    testRuntimeOnly(libs.packetevents.spigot)
}

tasks.processResources {
    val pluginVersion = project.version.toString()
    inputs.property("version", pluginVersion)
    filesMatching("plugin.yml") {
        filter { line -> line.replace("\${project.version}", pluginVersion) }
    }
}

tasks.test {
    useJUnitPlatform()
    inputs.dir("src/main/java")
    systemProperty(
        "zpp.updateSnapshots",
        providers.gradleProperty("updateSnapshots").map { "true" }.getOrElse("false"))
}

// ProGuard name obfuscation of the plugin classes. Enabled with -Pobfuscate=true (CI does this when publishing).
val proguard: Configuration = configurations.create("proguard")

dependencies {
    proguard(libs.proguard.base)
}

val obfuscate = providers.gradleProperty("obfuscate").map(String::toBoolean).getOrElse(false)
val obfuscatedJar = layout.buildDirectory.file("obfuscated/core-obfuscated.jar")
val obfuscationMapping = layout.buildDirectory.file("obfuscated/mapping.txt")

val obfuscateJar = tasks.register<JavaExec>("obfuscateJar") {
    group = "build"
    description = "Obfuscates the plugin classes with ProGuard."
    notCompatibleWithConfigurationCache("ProGuard obfuscation task uses dynamic jmods lookup")

    val inputJar = tasks.jar.flatMap { it.archiveFile }
    val rules = layout.projectDirectory.file("proguard.pro")
    val libraries: FileCollection = configurations.compileClasspath.get()
    val jmodsDir = providers.environmentVariable("JAVA_HOME")
        .orElse(providers.systemProperty("java.home"))
        .map { File(it, "jmods") }

    classpath = proguard
    mainClass = "proguard.ProGuard"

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
            val jmods = jmodsDir.get().listFiles { file -> file.name.endsWith(".jmod") }
                ?: error("No jmods directory in the build JDK (java.home = ${jmodsDir.get().parent}); ProGuard needs a full JDK 25")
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
