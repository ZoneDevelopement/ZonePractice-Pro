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
