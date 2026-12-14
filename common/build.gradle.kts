import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm")
    id("com.gradleup.shadow")
}

// Loader-independent code. Compiled for Java 17 (the oldest target, MC 1.19)
// and consumed by every mod node and the Paper plugin as one shaded jar.

repositories {
    mavenCentral()
}

val edition: String = providers.gradleProperty("naf.edition").get()
    .also { require(it in setOf("full", "modrinth", "hangar")) { "naf.edition must be full, modrinth or hangar, not $it" } }

// Edition sources (src/full or src/lite) plus the generated BUILD_EDITION constant
val generateEdition = tasks.register("generateEdition") {
    val value = edition
    val output = layout.buildDirectory.dir("generated/edition")
    inputs.property("edition", value)
    outputs.dir(output)
    doLast {
        output.get().file("io/github/jpdagostin0/noantifeatures/features/BuildEdition.kt").asFile.apply {
            parentFile.mkdirs()
            writeText("package io.github.jpdagostin0.noantifeatures.features\n\ninternal const val BUILD_EDITION = \"$value\"\n")
        }
    }
}
kotlin.sourceSets.main {
    kotlin.srcDir(if (edition == "full") "src/full/kotlin" else "src/lite/kotlin")
    kotlin.srcDir(generateEdition)
}

dependencies {
    compileOnly(kotlin("stdlib"))
    // Provided at runtime by Minecraft (client and server) and by Paper
    compileOnly("com.google.code.gson:gson:2.10.1")
    implementation("org.spongepowered:configurate-yaml:4.2.0")
    compileOnly("org.slf4j:slf4j-api:1.7.36")
    // OS keyring for the ely.by refresh token (libsecret / Windows Credential Manager / macOS Keychain).
    // Uses JNA, which the Minecraft client ships; never loaded on servers.
    implementation("com.microsoft:credential-secure-storage:1.0.0") {
        exclude(group = "net.java.dev.jna")
        exclude(group = "org.slf4j")
    }
    // realms: Reed-Solomon error correction for the advertising skin
    implementation("com.google.zxing:core:3.5.4")

    testImplementation(kotlin("stdlib"))
    testImplementation(kotlin("test"))
    testImplementation("com.google.code.gson:gson:2.10.1")
    testImplementation("org.slf4j:slf4j-api:1.7.36")
}

tasks.test {
    useJUnitPlatform()
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(17)
}

kotlin {
    compilerOptions.jvmTarget = JvmTarget.JVM_17
}

// Configurate and its dependencies are relocated so they never clash with copies
// shipped by Paper (Adventure ships net.kyori.option) or other mods.
val libs = "io.github.jpdagostin0.noantifeatures.libs"

tasks.shadowJar {
    archiveClassifier = "all"
    relocate("org.spongepowered.configurate", "$libs.configurate")
    relocate("io.leangen.geantyref", "$libs.geantyref")
    relocate("net.kyori.option", "$libs.kyori.option")
    relocate("com.microsoft.credentialstorage", "$libs.credentialstorage")
    relocate("com.google.zxing", "$libs.zxing")
    exclude("META-INF/maven/**", "META-INF/*.kotlin_module", "META-INF/versions/*/module-info.class", "module-info.class")
    duplicatesStrategy = DuplicatesStrategy.INCLUDE // required for mergeServiceFiles
    mergeServiceFiles()
}

// `project(":common", "bundle")` resolves to the shaded jar
val bundle = configurations.consumable("bundle")
artifacts.add(bundle.name, tasks.shadowJar)
