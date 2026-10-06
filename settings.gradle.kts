plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "ZonePracticePro"

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        mavenCentral()
        // Paper API
        maven("https://repo.papermc.io/repository/maven-public/")
        // PacketEvents
        maven("https://repo.codemc.io/repository/maven-releases/")
        // AnvilGUI
        maven("https://mvn.wesjd.net/")
        // PlaceholderAPI
        maven("https://repo.extendedclip.com/content/repositories/placeholderapi/")
        // FastStats
        maven("https://repo.faststats.dev/releases")
        // FAWE transitive dependencies
        maven("https://maven.enginehub.org/repo/")
        // ZonePracticePro-Api, TAB-API
        maven("https://jitpack.io") {
            content { includeGroupByRegex("com\\.github\\..*") }
        }
    }
}

include("core", "distribution")
