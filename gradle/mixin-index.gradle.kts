// Applied by build.fabric/neoforge.gradle.kts.
// Lists the compiled mixin classes in `noantifeatures.mixins.idx` for NoAntiFeaturesMixinPlugin,
// so mixins that Stonecutter comments out for a version are never registered there.

val generateMixinIndex = tasks.register("generateMixinIndex") {
    // Locals, not script properties: the configuration cache can't serialize script references
    val mixinClasses = project.the<SourceSetContainer>()["main"].output.classesDirs
    val mixinIndexDir = project.layout.buildDirectory.dir("generated/mixinIndex")
    inputs.files(mixinClasses).withPropertyName("classes")
    outputs.dir(mixinIndexDir)
    doLast {
        val pkg = "io/github/jpdagostin0/noantifeatures/mixin"
        val names = mixinClasses.files
            .map { it.resolve(pkg) }
            .filter { it.isDirectory }
            .flatMap { dir ->
                dir.walkTopDown()
                    .filter { it.isFile && it.name.endsWith(".class") && '$' !in it.name }
                    .map { it.relativeTo(dir).invariantSeparatorsPath.removeSuffix(".class").replace('/', '.') }
            }
            .filter { it != "NoAntiFeaturesMixinPlugin" }
            .distinct()
            .sorted()
        mixinIndexDir.get().file("noantifeatures.mixins.idx").asFile.apply {
            parentFile.mkdirs()
            writeText(names.joinToString("\n", postfix = "\n"))
        }
    }
}

the<SourceSetContainer>()["main"].resources.srcDir(generateMixinIndex)
