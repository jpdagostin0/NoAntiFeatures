package io.github.jpdagostin0.noantifeatures.config

import io.github.jpdagostin0.noantifeatures.features.Profile
import io.github.jpdagostin0.noantifeatures.features.Toggle
import org.spongepowered.configurate.objectmapping.ConfigSerializable

/**
 * The shared config, stored as YAML on every platform.
 * Fields need defaults: missing keys fall back to them and get written back on load.
 */
@ConfigSerializable
class NoAntiFeaturesConfig {
    /** Master switch: when false every feature is inactive. */
    var enabled: Boolean = true

    /** Default set of features; AUTO picks per Minecraft version. */
    var profile: Profile = Profile.AUTO

    /**
     * Feature id -> DEFAULT (follow [profile]), ON or OFF.
     * On load every feature available on this platform/version is listed here.
     */
    var features: MutableMap<String, Toggle> = linkedMapOf()

    var elyby: ElyByConfig = ElyByConfig()

    /** Clients: servers joined by entering their address as a Realms invite code. */
    var realms: RealmsConfig = RealmsConfig()
}

@ConfigSerializable
class RealmsConfig {
    var joined: MutableList<JoinedServerConfig> = mutableListOf()
}

@ConfigSerializable
class JoinedServerConfig {
    /** What was typed as the invite code: `host[:port]`, SRV records resolved like Multiplayer. */
    var address: String = ""

    /** Last name the server reported, shown while it is offline. */
    var name: String = ""
}

@ConfigSerializable
class ElyByConfig {
    /** Ely.by account used for the site API (friends, advertising skin). The password is never stored. */
    var username: String = ""

    var accountsUrl: String = "https://account.ely.by"
    var siteUrl: String = "https://ely.by"
    var authserverUrl: String = "https://authserver.ely.by"
    var skinsystemUrl: String = "https://skinsystem.ely.by"

    /** Servers only: what elyby_advertise publishes on the owner's Ely.by profile. */
    var advertise: AdvertiseConfig = AdvertiseConfig()
}

@ConfigSerializable
class AdvertiseConfig {
    /** Public host name or IP players connect to; servers can't know it themselves. Empty: don't advertise. */
    var address: String = ""

    var port: Int = 25565

    /** Shown as the Realm's name; empty: "<owner>'s server". */
    var name: String = ""

    /** Shown under the name in the Realms list. */
    var motd: String = ""

    /** Owner shown in the Realms list (server_realm_info); empty: the linked Ely.by nickname, if any. */
    var owner: String = ""
}
