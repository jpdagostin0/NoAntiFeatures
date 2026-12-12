package io.github.jpdagostin0.noantifeatures.paper.chat

/**
 * Mojang-to-Spigot member names for Paper releases that still run with Spigot names (before
 * 1.20.5). Paper ships them in the server jar as `META-INF/mappings/reobf.tiny` (Tiny v2, Mojang
 * names first).
 */
object SpigotMappings {
    private const val RESOURCE = "META-INF/mappings/reobf.tiny"

    /** Spigot name of the field [mojangField] in the class [mojangClass] (internal name), or null. */
    fun field(loader: ClassLoader?, mojangClass: String, mojangField: String): String? {
        val stream = (loader ?: ClassLoader.getSystemClassLoader()).getResourceAsStream(RESOURCE) ?: return null
        stream.bufferedReader().useLines { lines ->
            var inClass = false
            for (line in lines) {
                val cols = line.split('\t')
                when {
                    line.startsWith("c\t") -> inClass = cols.getOrNull(1) == mojangClass
                    inClass && cols.size >= 5 && cols[0].isEmpty() && cols[1] == "f" && cols[3] == mojangField -> return cols[4]
                }
            }
        }
        return null
    }
}
