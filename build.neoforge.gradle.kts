import dev.kikugie.stonecutter.controller.task.StonecutterTaskMutexService
import org.gradle.kotlin.dsl.support.serviceOf
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("net.neoforged.moddev")
    kotlin("jvm")
    id("me.modmuss50.mod-publish-plugin")
}

version = "${sc.properties["mod.version"]}+${sc.current.version}"
base.archivesName = "${sc.properties["mod.id"]}-neoforge"

val requiredJava = when {
    sc.current.parsed >= "26.1" -> JavaVersion.VERSION_25
    sc.current.parsed >= "1.20.5" -> JavaVersion.VERSION_21
    else -> JavaVersion.VERSION_17
}

repositories {
    maven("https://maven.shedaniel.me/") { name = "Shedaniel" }
    exclusiveContent {
        forRepository { maven("https://thedarkcolour.github.io/KotlinForForge/") { name = "KotlinForForge" } }
        filter { includeGroup("thedarkcolour") }
    }
}

apply(from = rootProject.file("gradle/mixin-index.gradle.kts"))

val edition: String = providers.gradleProperty("naf.edition").get()
    .also { require(it in setOf("full", "modrinth", "hangar")) { "naf.edition must be full, modrinth or hangar, not $it" } }
// Full-edition-only code lives in src/full; store editions build src/lite instead (not versioned by Stonecutter)
val editionSources = rootProject.file(if (edition == "full") "src/full" else "src/lite")
sourceSets.main {
    java.srcDir(editionSources.resolve("java"))
    kotlin.srcDir(editionSources.resolve("kotlin"))
}
// Their translations go too
val fullOnlyKeys = listOf("noantifeatures.feature.bypass_global_ban", "noantifeatures.feature.ignore_multiplayer_restrictions")

val common: Configuration = configurations.create("common")

dependencies {
    implementation("thedarkcolour:kotlinforforge-neoforge:${sc.properties["deps.kotlin_for_forge"]}")

    // Optional: config screen through Cloth Config
    compileOnly("me.shedaniel.cloth:cloth-config-neoforge:${sc.properties["deps.cloth_config"]}")
    runtimeOnly("me.shedaniel.cloth:cloth-config-neoforge:${sc.properties["deps.cloth_config"]}")

    // Shared config code (shaded, relocated Configurate), unpacked into this mod's classes below
    common(project(":common", "bundle"))
    compileOnly(project(":common", "bundle"))
}

val unpackCommon = tasks.register<Sync>("unpackCommon") {
    val archives = serviceOf<ArchiveOperations>()
    from(common.elements.map { jars -> jars.map { archives.zipTree(it) } })
    into(layout.buildDirectory.dir("common"))
    exclude("META-INF/MANIFEST.MF")
}
// Part of the mod's own output: dev runs and the release jar both see it as mod code
sourceSets.main { output.dir(mapOf("builtBy" to unpackCommon), unpackCommon.map { it.destinationDir }) }

neoForge {
    version = sc.properties["deps.neo_loader"]

    mods {
        register(sc.properties["mod.id"]) {
            sourceSet(sourceSets.main.get())
        }
    }

    runs {
        register("client") {
            gameDirectory = rootProject.file("run/${sc.current.project}")
            client()
        }

        register("server") {
            gameDirectory = rootProject.file("run/${sc.current.project}")
            server()
            programArgument("--nogui")
        }
    }
}

java {
    withSourcesJar()
    targetCompatibility = requiredJava
    sourceCompatibility = requiredJava

    toolchain {
        vendor = JvmVendorSpec.ADOPTIUM
        languageVersion = JavaLanguageVersion.of(requiredJava.majorVersion)
    }
}

kotlin {
    compilerOptions.jvmTarget = JvmTarget.fromTarget(requiredJava.majorVersion)
}

tasks {
    processResources {
        val dropKeys = if (edition == "full") emptyList() else fullOnlyKeys
        inputs.property("dropKeys", dropKeys)
        filesMatching("assets/*/lang/*.json") {
            filter { line: String -> if (dropKeys.any { "\"$it" in line }) null else line }
        }

        fun MutableMap<String, String>.register(key: String, value: String) {
            inputs.property(key, value)
            set(key, value)
        }

        val props = buildMap {
            register("id", sc.properties["mod.id"])
            register("name", sc.properties["mod.name"])
            register("version", sc.properties["mod.version"])
            register("description", sc.properties["mod.description"])
            register("author", sc.properties["mod.author"])
            register("license", sc.properties["mod.license"])
            register("sources", sc.properties["mod.sources"])
            register("minecraft", sc.properties["mod.mc_compat"])
        }

        filesMatching("META-INF/neoforge.mods.toml") { expand(props) }
        // NeoForge read META-INF/mods.toml before 1.20.5
        if (sc.current.parsed < "1.20.5") filesMatching("META-INF/neoforge.mods.toml") { name = "mods.toml" }

        val mixinJava = "JAVA_${requiredJava.majorVersion}"
        filesMatching("*.mixins.json") { expand("java" to mixinJava) }

        exclude("fabric.mod.json", "*.ct", "*.classtweaker", "*.accesswidener")
    }

    named("createMinecraftArtifacts") {
        dependsOn("stonecutterGenerate")
        usesService(StonecutterTaskMutexService.create(gradle, name))
    }

    register<Copy>("buildAndCollect") {
        group = "build"
        description = "Builds mod jars and copies results to `build/libs/{mod version}/`"

        inputs.property("version", sc.properties["mod.version"])
        from(jar.flatMap { it.archiveFile })
        into(rootProject.layout.buildDirectory.file("libs/${sc.properties["mod.version"]}"))
    }
}

// Modrinth upload, driven by the Publish workflow (MODRINTH_TOKEN, MODRINTH_PROJECT_ID, RELEASE_TYPE, CHANGELOG)
publishMods {
    file = tasks.jar.flatMap { it.archiveFile }
    version = "${project.version}-neoforge"
    displayName = "${sc.properties["mod.name"]} ${sc.properties["mod.version"]} (NeoForge ${sc.current.version})"
    changelog = providers.environmentVariable("CHANGELOG").orElse("")
    type = providers.environmentVariable("RELEASE_TYPE").orElse("stable").map(me.modmuss50.mpp.ReleaseType::of)
    modLoaders.add("neoforge")
    dryRun = providers.environmentVariable("MODRINTH_TOKEN").map { false }.orElse(true)

    modrinth {
        accessToken = providers.environmentVariable("MODRINTH_TOKEN")
        projectId = providers.environmentVariable("MODRINTH_PROJECT_ID")
        environment = me.modmuss50.mpp.platforms.modrinth.ModrinthEnvironment.CLIENT_OR_SERVER
        minecraftVersions.addAll((sc.properties.raw("mod.mc_releases") as dev.kikugie.stonecutter.data.deserialization.SCList).map { it.toString() })
        requires("kotlin-for-forge")
        optional("cloth-config")
    }
}
