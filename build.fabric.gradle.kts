import org.gradle.kotlin.dsl.support.serviceOf
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    // Applies fabric-loom-remap (<26.1) or fabric-loom (26.1+) based on the version node
    id("dev.kikugie.loom-back-compat")
    kotlin("jvm")
    id("me.modmuss50.mod-publish-plugin")
}

// DO NOT set group = ...!
version = "${sc.properties["mod.version"]}+${sc.current.version}"
base.archivesName = "${sc.properties["mod.id"]}-fabric"

val requiredJava: JavaVersion = when {
    sc.current.parsed >= "26.1" -> JavaVersion.VERSION_25
    sc.current.parsed >= "1.20.5" -> JavaVersion.VERSION_21
    else -> JavaVersion.VERSION_17
}

repositories {
    maven("https://maven.shedaniel.me/") { name = "Shedaniel" }
    maven("https://maven.terraformersmc.com/releases/") { name = "TerraformersMC" }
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
    minecraft("com.mojang:minecraft:${sc.current.version}")
    // Mojang mappings on obfuscated versions, no-op on 26.1+
    loomx.applyMojangMappings()

    // `mod*` configurations work on 26.1+ too: loom-back-compat aliases them
    modImplementation("net.fabricmc:fabric-loader:${sc.properties["deps.fabric_loader"]}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${sc.properties["deps.fabric_api"]}")
    modImplementation("net.fabricmc:fabric-language-kotlin:${sc.properties["deps.fabric_kotlin"]}")

    // Optional: config screen through Mod Menu + Cloth Config.
    // Their poms pull old fabric-loader/fabric-api versions that break dev runs.
    fun ExternalModuleDependency.noFabric() {
        exclude(group = "net.fabricmc", module = "fabric-loader")
        exclude(group = "net.fabricmc.fabric-api")
    }
    val modmenu = "com.terraformersmc:modmenu:${sc.properties["deps.modmenu"]}"
    val cloth = "me.shedaniel.cloth:cloth-config-fabric:${sc.properties["deps.cloth_config"]}"
    modCompileOnly(cloth) { noFabric() }
    modLocalRuntime(cloth) { noFabric() }
    // Some Mod Menu releases depend on mods only published to their authors' mavens (placeholder-api)
    modCompileOnly(modmenu) { isTransitive = false }
    modLocalRuntime(modmenu) { isTransitive = false }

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

loom {
    fabricModJsonPath = rootProject.file("src/main/resources/fabric.mod.json")

    decompilerOptions.named("vineflower") {
        options.put("mark-corresponding-synthetics", "1") // Adds names to lambdas - useful for mixins
    }

    runConfigs.all {
        preferGradleTask = true
        generateRunConfig = true
        runDirectory = rootProject.file("run/${sc.current.project}")
        jvmArguments.add("-Dmixin.debug.export=true")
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
            register("loader", Regex("\\d+\\.\\d+").find(sc.properties["deps.fabric_loader"])!!.value)
        }

        filesMatching("fabric.mod.json") { expand(props) }

        val mixinJava = "JAVA_${requiredJava.majorVersion}"
        filesMatching("*.mixins.json") { expand("java" to mixinJava) }

        exclude("META-INF/neoforge.mods.toml")
    }

    register<Copy>("buildAndCollect") {
        group = "build"
        description = "Builds mod jars and copies results to `build/libs/{mod version}/`"

        inputs.property("version", sc.properties["mod.version"])
        from(loomx.modJar.flatMap { it.archiveFile })
        into(rootProject.layout.buildDirectory.file("libs/${sc.properties["mod.version"]}"))
    }
}

// Modrinth upload, driven by the Publish workflow (MODRINTH_TOKEN, MODRINTH_PROJECT_ID, RELEASE_TYPE, CHANGELOG)
publishMods {
    file = loomx.modJar.flatMap { it.archiveFile }
    version = "${project.version}-fabric"
    displayName = "${sc.properties["mod.name"]} ${sc.properties["mod.version"]} (Fabric ${sc.current.version})"
    changelog = providers.environmentVariable("CHANGELOG").orElse("")
    type = providers.environmentVariable("RELEASE_TYPE").orElse("stable").map(me.modmuss50.mpp.ReleaseType::of)
    modLoaders.add("fabric")
    dryRun = providers.environmentVariable("MODRINTH_TOKEN").map { false }.orElse(true)

    modrinth {
        accessToken = providers.environmentVariable("MODRINTH_TOKEN")
        projectId = providers.environmentVariable("MODRINTH_PROJECT_ID")
        environment = me.modmuss50.mpp.platforms.modrinth.ModrinthEnvironment.CLIENT_OR_SERVER
        minecraftVersions.addAll((sc.properties.raw("mod.mc_releases") as dev.kikugie.stonecutter.data.deserialization.SCList).map { it.toString() })
        requires("fabric-language-kotlin")
        optional("modmenu", "cloth-config")
    }
}
