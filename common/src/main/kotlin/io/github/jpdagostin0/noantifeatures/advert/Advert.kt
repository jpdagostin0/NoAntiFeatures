package io.github.jpdagostin0.noantifeatures.advert

import io.github.jpdagostin0.noantifeatures.realms.RealmEntry

/**
 * A server advertised through an Ely.by skin: what a friend's client needs to list and join it.
 * [owner] is the Ely.by nickname that uploaded it; [published] is epoch seconds (newest wins).
 */
data class Advert(
    val address: String,
    val port: Int,
    val name: String,
    val motd: String,
    val version: String,
    val owner: String,
    val published: Long,
) {
    /** `host:port`, with IPv6 literals bracketed. */
    val hostAndPort: String
        get() = (if (':' in address && !address.startsWith("[")) "[$address]" else address) + ":" + port

    /** Same server regardless of when it was published. */
    val key: String get() = "${owner.lowercase()}|${address.lowercase()}|$port"

    fun toEntry(clientVersion: String) = RealmEntry(
        key = "advert|$key",
        address = hostAndPort,
        name = name,
        motd = motd.ifBlank { hostAndPort },
        owner = owner,
        version = version,
        compatible = version == clientVersion,
    )

    /** Everything except [published]: a publisher re-uploads only when this changes. */
    val fingerprint: String get() = listOf(address, port, name, motd, version, owner).joinToString("\u0000")

    companion object {
        /** UTF-8 byte limits per field; longer values are cut so the payload always fits the skin. */
        const val MAX_ADDRESS = 128
        const val MAX_NAME = 48
        const val MAX_MOTD = 96
        const val MAX_VERSION = 24
        const val MAX_OWNER = 16
    }
}
