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

dependencies {
    compileOnly(kotlin("stdlib"))
    // Provided at runtime by Minecraft (client and server) and by Paper
    compileOnly("com.google.code.gson:gson:2.10.1")
    implementation("org.spongepowered:configurate-yaml:4.2.0")
    // realms: Reed-Solomon error correction for the advertising skin
    implementation("com.google.zxing:core:3.5.4")
    // realms: logging; provided by Minecraft and Paper
    compileOnly("org.slf4j:slf4j-api:1.7.36")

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
    relocate("com.google.zxing", "$libs.zxing")
    exclude("META-INF/maven/**", "META-INF/*.kotlin_module", "META-INF/versions/*/module-info.class", "module-info.class")
    duplicatesStrategy = DuplicatesStrategy.INCLUDE // required for mergeServiceFiles
    mergeServiceFiles()
}

// `project(":common", "bundle")` resolves to the shaded jar
val bundle = configurations.consumable("bundle")
artifacts.add(bundle.name, tasks.shadowJar)
