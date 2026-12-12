package io.github.jpdagostin0.noantifeatures.client.chat

/** hide_trust_indicators: which chat tags (by their stable `logTag`) count as trust indicators. */
object ChatIndicators {
    /** Vanilla's log tags for the "Not Secure" (unsigned) and "Modified" (decorated) chat tags. */
    private val TRUST_LOG_TAGS = setOf("Not Secure", "Modified")

    @JvmStatic
    fun isTrustIndicator(logTag: String?): Boolean = logTag in TRUST_LOG_TAGS
}
