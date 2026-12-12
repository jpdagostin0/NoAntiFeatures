package io.github.jpdagostin0.noantifeatures.features

/** A Minecraft release version ("1.19.2", "1.21.11", "26.4") ordered numerically. */
class McVersion private constructor(val raw: String, private val parts: List<Int>) : Comparable<McVersion> {
    override fun compareTo(other: McVersion): Int {
        for (i in 0 until maxOf(parts.size, other.parts.size)) {
            val diff = parts.getOrElse(i) { 0 } - other.parts.getOrElse(i) { 0 }
            if (diff != 0) return diff
        }
        return 0
    }

    override fun equals(other: Any?) = other is McVersion && compareTo(other) == 0
    override fun hashCode() = parts.dropLastWhile { it == 0 }.hashCode()
    override fun toString() = raw

    companion object {
        /** Parses the leading numeric part, so "1.21.1-pre2" and "26.4-rc-1" still compare sensibly. */
        fun parse(raw: String): McVersion {
            val numeric = Regex("""^\d+(\.\d+)*""").find(raw.trim())?.value ?: error("Not a Minecraft version: $raw")
            return McVersion(raw, numeric.split('.').map(String::toInt))
        }
    }
}

operator fun McVersion.compareTo(other: String) = compareTo(McVersion.parse(other))
