package io.github.jpdagostin0.noantifeatures.realms

import java.util.UUID

/**
 * A server shown in the Realms screens: an Ely.by advert or a server joined with its address as the
 * invite code. [key] identifies it across refreshes; [address] is what the client connects to.
 */
data class RealmEntry(
    val key: String,
    val address: String,
    val name: String,
    val motd: String,
    val owner: String,
    /** Server version name, shown when it differs from the client's. */
    val version: String,
    val compatible: Boolean,
    /** False when the last status ping failed: the Realms list shows it closed. */
    val open: Boolean = true,
    /** Players online now (from the status sample), for the Realms list's player heads. */
    val online: List<UUID> = emptyList(),
)
