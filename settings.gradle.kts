pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/") { name = "FabricMC" }
        maven("https://maven.neoforged.net/releases/") { name = "NeoForged" }
        maven("https://maven.kikugie.dev/releases") { name = "KikuGie Releases" }
        maven("https://maven.kikugie.dev/snapshots") { name = "KikuGie Snapshots" }
    }

    plugins {
        kotlin("jvm") version "2.4.21"
        id("net.neoforged.moddev") version "2.0.150"
        id("com.gradleup.shadow") version "9.6.1"
        id("xyz.jpenilla.run-paper") version "3.1.0"
        id("me.modmuss50.mod-publish-plugin") version "2.2.1"
        id("io.papermc.hangar-publish-plugin") version "0.1.4"
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.10.1"
    // Picks fabric-loom-remap (<26.1) or fabric-loom (unobfuscated 26.1+) per version node
    id("dev.kikugie.loom-back-compat") version "0.4.3"
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

stonecutter {
    create(rootProject) {
        // Creates `versions/{mc}-{loader}` nodes, each built by `build.{loader}.gradle.kts`
        fun match(project: String, vararg loaders: String, version: String = project) {
            for (loader in loaders) version("$project-$loader", version).buildscript("build.$loader.gradle.kts")
        }

        match("1.19.2", "fabric")
        match("1.19.3", "fabric")
        match("1.19.4", "fabric")
        match("1.20.1", "fabric")
        match("1.20.2", "fabric")
        match("1.20.4", "fabric", "neoforge")
        match("1.20.6", "fabric", "neoforge")
        match("1.21.1", "fabric", "neoforge")
        match("1.21.3", "fabric", "neoforge")
        match("1.21.4", "fabric", "neoforge")
        match("1.21.5", "fabric", "neoforge")
        match("1.21.8", "fabric", "neoforge")
        match("1.21.10", "fabric", "neoforge")
        match("1.21.11", "fabric", "neoforge")
        match("26.1.2", "fabric", "neoforge")
        match("26.2", "fabric", "neoforge")
        match("26.3", "fabric", "neoforge")
        match("26.4", "fabric", "neoforge")
        vcsVersion = "26.4-fabric"
    }
}

// Loader-independent code (config model + YAML), shared by the mods and the Paper plugin
include(":common")
// Single Paper plugin jar for 1.19+ (Bukkit/Paper API is stable across versions)
include(":paper")

rootProject.name = "NoAntiFeatures"
