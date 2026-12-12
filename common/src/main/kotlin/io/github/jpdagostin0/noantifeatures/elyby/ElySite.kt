package io.github.jpdagostin0.noantifeatures.elyby

/**
 * HTTP access to the ely.by skin site (https://ely.by) as the linked account: requests carry the
 * site session cookies (and any CSRF token the site wants).
 */
interface ElySite {
    /** Nickname of the linked account. */
    val nickname: String

    /** Numeric ely.by site user id (the `u<id>` in profile URLs). */
    val userId: Long

    /** [path] is relative to the configured site URL, e.g. `/api/legacy/friends/add`. */
    fun send(method: String, path: String, body: SiteBody? = null): SiteResponse
}

data class SiteResponse(val status: Int, val body: String, val headers: Map<String, List<String>>)

sealed interface SiteBody {
    data class Form(val fields: Map<String, String>) : SiteBody

    data class Multipart(val fields: Map<String, String>, val files: List<FilePart>) : SiteBody
}

class FilePart(val field: String, val filename: String, val contentType: String, val bytes: ByteArray)
