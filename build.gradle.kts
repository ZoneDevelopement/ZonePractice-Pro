import com.diffplug.gradle.spotless.SpotlessExtension

plugins {
    alias(libs.plugins.shadow) apply false
    alias(libs.plugins.spotless) apply false
}

val palantirVersion = libs.versions.palantir.java.format.get()

subprojects {
    apply(plugin = "java")
    apply(plugin = "com.diffplug.spotless")

    extensions.configure<JavaPluginExtension> {
        toolchain.languageVersion = JavaLanguageVersion.of(25)
    }

    extensions.configure<SpotlessExtension> {
        if (!project.hasProperty("spotlessAll")) ratchetFrom("origin/dev")
        isEnforceCheck = false
        java {
            target("src/*/java/**/*.java")
            toggleOffOn()
            palantirJavaFormat(palantirVersion)
        }
    }

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
    }

    tasks.withType<Jar>().configureEach {
        exclude("**/*.md", "**/*.MD")
    }
}
