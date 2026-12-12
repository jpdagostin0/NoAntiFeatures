package io.github.jpdagostin0.noantifeatures.elyby

/**
 * Friends on the ely.by site. Reads use the public API (`/api/legacy/users/<id>/friends`);
 * changes need [ElyAccount.site].
 */
object ElyFriends {
    /** Friends (and pending requests) of [nickname]. Blocking. */
    fun of(nickname: String): List<ElyFriend> = throw UnsupportedOperationException("TODO(elyby)")

    /** Send or accept a request (accept when they already asked). Blocking; needs a linked account. */
    fun add(nickname: String): Boolean = throw UnsupportedOperationException("TODO(elyby)")

    /** Remove a friend, decline or cancel a request. Blocking; needs a linked account. */
    fun remove(nickname: String): Boolean = throw UnsupportedOperationException("TODO(elyby)")
}

data class ElyFriend(val nickname: String, val userId: Long, val status: FriendStatus)

enum class FriendStatus {
    ONLINE,
    OFFLINE,

    /** We sent the request; waiting for them. */
    OUTGOING,

    /** They sent the request; waiting for us. */
    INCOMING,
}
