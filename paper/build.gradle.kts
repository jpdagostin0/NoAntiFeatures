import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm")
    id("com.gradleup.shadow")
    id("xyz.jpenilla.run-paper")
}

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
