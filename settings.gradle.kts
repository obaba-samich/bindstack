pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        maven("https://maven.fabricmc.net/")
        maven("https://maven.kikugie.dev/releases/")
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
    id("dev.kikugie.stonecutter") version "0.10"
}

rootProject.name = "bindstack"

// One target per group of Minecraft versions; the range each jar accepts is in gradle/mc/<version>.properties
val targets = listOf("1.21.1", "1.21.3", "1.21.4", "1.21.5", "1.21.8", "1.21.10", "1.21.11", "26.1.2", "26.2", "26.3", "26.4")

stonecutter {
    create(rootProject) {
        targets.forEach { minecraft ->
            // Obfuscated versions (before 26.1) need Loom's remapping plugin
            val script = if (minecraft.startsWith("1.")) "build.remap.gradle.kts" else "build.gradle.kts"
            version("$minecraft-fabric", minecraft).buildscript(script)
        }
        vcsVersion = "26.3-fabric"
    }
}
