import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm")
    id("com.gradleup.shadow")
    id("xyz.jpenilla.run-paper")
    id("me.modmuss50.mod-publish-plugin")
    id("io.papermc.hangar-publish-plugin")
}

val ELYBY_COMMANDS = """
  noantifeatures:
    description: NoAntiFeatures administration (Ely.by account link is console-only)
    usage: /noantifeatures elyby <link|unlink|status>
    permission: noantifeatures.admin
""".trimEnd()

// Mod metadata is shared with the mod nodes through the top-level keys of stonecutter.properties.toml
val modProps: Map<String, String> = rootProject.file("stonecutter.properties.toml").useLines { lines ->
    lines.takeWhile { !it.startsWith("[") }
        .mapNotNull { Regex("""^\s*([\w.]+)\s*=\s*"(.*)"\s*$""").find(it)?.destructured }
        .associate { (key, value) -> key to value }
}

version = modProps.getValue("mod.version")
// PacketEvents plugin the chat features are built against (and the dev server downloads)
val packetEvents = "2.15.0"
base.archivesName = "${modProps.getValue("mod.id")}-paper"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/") { name = "PaperMC" }
    maven("https://repo.codemc.io/repository/maven-releases/") { name = "CodeMC" }
}

dependencies {
    // Oldest supported API; the same jar loads on every Paper release since 1.19
    compileOnly("io.papermc.paper:paper-api:1.19.4-R0.1-SNAPSHOT")
    // Packet features use the PacketEvents plugin at runtime (GPL-3.0, so it is not shaded in)
    compileOnly("com.github.retrooper:packetevents-spigot:$packetEvents")
    implementation(kotlin("stdlib"))
    implementation(project(":common", "bundle"))
}

val edition: String = providers.gradleProperty("naf.edition").get()
// The Hangar edition has no Ely.by support (Hangar doesn't allow projects aimed at servers without Mojang auth)
kotlin.sourceSets.main {
    kotlin.srcDir(if (edition == "hangar") "src/noelyby/kotlin" else "src/elyby/kotlin")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(17)
}

kotlin {
    compilerOptions.jvmTarget = JvmTarget.JVM_17
}

tasks {
    processResources {
        val props = mapOf(
            "name" to modProps.getValue("mod.name"),
            "version" to modProps.getValue("mod.version"),
            "description" to modProps.getValue("mod.description"),
            "author" to modProps.getValue("mod.author"),
            "website" to modProps.getValue("mod.sources"),
            "commands" to if (edition == "hangar") "{}" else ELYBY_COMMANDS,
        )
        inputs.properties(props)
        filesMatching("plugin.yml") { expand(props) }
    }

    shadowJar {
        archiveClassifier = ""
        relocate("kotlin", "io.github.jpdagostin0.noantifeatures.libs.kotlin")
        relocate("org.intellij.lang.annotations", "io.github.jpdagostin0.noantifeatures.libs.annotations.intellij")
        relocate("org.jetbrains.annotations", "io.github.jpdagostin0.noantifeatures.libs.annotations.jetbrains")
        exclude("META-INF/maven/**", "META-INF/*.kotlin_module", "META-INF/versions/*/module-info.class", "module-info.class")
        duplicatesStrategy = DuplicatesStrategy.INCLUDE // required for mergeServiceFiles
        mergeServiceFiles()
        if (edition == "hangar") {
            // Ely.by client code and its libraries; nothing else in the plugin references them
            exclude(
                "io/github/jpdagostin0/noantifeatures/elyby/**",
                "io/github/jpdagostin0/noantifeatures/advert/**",
                "io/github/jpdagostin0/noantifeatures/libs/credentialstorage/**",
                "io/github/jpdagostin0/noantifeatures/libs/zxing/**",
            )
        }
    }

    jar {
        archiveClassifier = "slim"
    }

    assemble {
        dependsOn(shadowJar)
    }

    runServer {
        // Dev server for the newest release; run dir is ../run/paper
        minecraftVersion("26.4")
        downloadPlugins {
            github("retrooper", "packetevents", "v$packetEvents", "packetevents-spigot-$packetEvents.jar")
        }
        runDirectory = rootProject.layout.projectDirectory.dir("run/paper")
        javaLauncher = project.javaToolchains.launcherFor {
            languageVersion = JavaLanguageVersion.of(25)
        }
    }
}

// Newest Minecraft release any mod node targets; the plugin jar covers 1.19 up to it
val newestRelease: String = rootProject.file("stonecutter.properties.toml").readLines()
    .filter { it.trim().startsWith("mod.mc_releases") }
    .flatMap { Regex("\"([^\"]+)\"").findAll(it).map { match -> match.groupValues[1] }.toList() }
    .last()
val releaseType: Provider<String> = providers.environmentVariable("RELEASE_TYPE").orElse("stable")
val changelogText: Provider<String> = providers.environmentVariable("CHANGELOG").orElse("")

// Modrinth upload, driven by the Publish workflow (MODRINTH_TOKEN, MODRINTH_PROJECT_ID, RELEASE_TYPE, CHANGELOG)
publishMods {
    file = tasks.shadowJar.flatMap { it.archiveFile }
    version = "${project.version}-paper"
    displayName = "${modProps.getValue("mod.name")} ${project.version} (Paper)"
    changelog = changelogText
    type = releaseType.map(me.modmuss50.mpp.ReleaseType::of)
    modLoaders.addAll("paper", "purpur")
    dryRun = providers.environmentVariable("MODRINTH_TOKEN").map { false }.orElse(true)

    modrinth {
        accessToken = providers.environmentVariable("MODRINTH_TOKEN")
        projectId = providers.environmentVariable("MODRINTH_PROJECT_ID")
        environment = me.modmuss50.mpp.platforms.modrinth.ModrinthEnvironment.DEDICATED_SERVER_ONLY
        minecraftVersionRange {
            start = "1.19"
            end = newestRelease
        }
        optional("packetevents")
    }
}

// Hangar upload, driven by the Publish workflow (HANGAR_TOKEN, HANGAR_PROJECT, RELEASE_TYPE, CHANGELOG)
hangarPublish {
    publications.register("plugin") {
        version = project.version as String
        id = providers.environmentVariable("HANGAR_PROJECT").orElse(modProps.getValue("mod.name"))
        channel = releaseType.map { if (it.equals("stable", ignoreCase = true)) "Release" else "Snapshot" }
        changelog = changelogText
        apiKey = providers.environmentVariable("HANGAR_TOKEN")
        platforms {
            paper {
                jar = tasks.shadowJar.flatMap { it.archiveFile }
                platformVersions = listOf("1.19-$newestRelease")
                dependencies {
                    url("PacketEvents", "https://modrinth.com/plugin/packetevents") {
                        required = false
                    }
                }
            }
        }
    }
}
