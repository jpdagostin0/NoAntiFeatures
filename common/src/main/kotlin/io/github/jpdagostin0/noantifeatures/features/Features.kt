package io.github.jpdagostin0.noantifeatures.features

import io.github.jpdagostin0.noantifeatures.config.ConfigManager
import io.github.jpdagostin0.noantifeatures.features.Category.CHAT_REPORTING
import io.github.jpdagostin0.noantifeatures.features.Category.ELYBY
import io.github.jpdagostin0.noantifeatures.features.Category.RESTRICTIONS
import io.github.jpdagostin0.noantifeatures.features.Category.SERVER
import io.github.jpdagostin0.noantifeatures.features.Defaults.maximal
import io.github.jpdagostin0.noantifeatures.features.Defaults.recommended
import io.github.jpdagostin0.noantifeatures.features.Platform.CLIENT
import io.github.jpdagostin0.noantifeatures.features.Platform.MOD_SERVER
import io.github.jpdagostin0.noantifeatures.features.Platform.PAPER

/** Every anti-feature flag. Mixins/listeners check `Features.X.active` at the point they act. */
object Features {
    private val registry = mutableListOf<Feature>()
    val all: List<Feature> get() = registry

    private val client = setOf(CLIENT)
    private val servers = setOf(MOD_SERVER, PAPER)

    internal fun feature(
        id: String,
        category: Category,
        platforms: Set<Platform>,
        since: String? = null,
        until: String? = null,
        default: (Profile, McVersion) -> Boolean,
    ) = Feature(id, category, platforms, since, until, default).also(registry::add)

    // Client: telemetry
    @JvmField val TELEMETRY = feature("disable_telemetry", Category.TELEMETRY, client, default = recommended)

    // Client: chat signing and reporting (chat signing arrived in 1.19.1)
    @JvmField val NO_CHAT_SIGNING = feature("no_chat_signing", CHAT_REPORTING, client, since = "1.19.1", default = recommended)
    @JvmField val NO_PROFILE_KEY = feature("no_profile_key", CHAT_REPORTING, client, since = "1.19", default = maximal)
    @JvmField val HIDE_TRUST_INDICATORS = feature("hide_trust_indicators", CHAT_REPORTING, client, since = "1.19.1", default = recommended)
    @JvmField val HIDE_SECURE_CHAT_TOAST = feature("hide_secure_chat_toast", CHAT_REPORTING, client, since = "1.19.1", default = recommended)
    @JvmField val HIDE_REPORT_BUTTON = feature("hide_report_button", CHAT_REPORTING, client, since = "1.19.1", default = recommended)

    // Client: account restrictions served by Mojang/Microsoft
    @JvmField val IGNORE_CHAT_RESTRICTIONS = feature("ignore_chat_restrictions", RESTRICTIONS, client, default = recommended)
    @JvmField val DISABLE_PROFANITY_FILTER = feature("disable_profanity_filter", RESTRICTIONS, client, default = recommended)

    // Features only the full (GitHub) edition ships; see src/full and src/lite
    init {
        EditionFeatures.register()
    }

    // Ely.by
    @JvmField val ELYBY_STUB_SERVICES = feature("elyby_stub_services", ELYBY, client, default = recommended)
    @JvmField val ELYBY_FRIENDS = feature("elyby_friends", ELYBY, client, since = "26.3", default = recommended)
    @JvmField val ELYBY_REALMS = feature("elyby_realms", ELYBY, client, default = recommended)
    @JvmField val ELYBY_ADVERTISE = feature("elyby_advertise", ELYBY, servers, default = recommended)

    // Servers (Fabric/NeoForge dedicated servers and Paper)
    @JvmField val SERVER_STRIP_SIGNATURES = feature("server_strip_signatures", SERVER, servers, since = "1.19.1", default = recommended)
    @JvmField val SERVER_NO_SECURE_PROFILE = feature("server_no_secure_profile", SERVER, servers, since = "1.19.1", default = recommended)
    @JvmField val SERVER_ADVERTISE_NO_REPORTS = feature("server_advertise_no_reports", SERVER, servers, since = "1.19.1", default = recommended)
    // Status response carries the Realm name/MOTD/owner for clients that join it with its address as invite code
    @JvmField val SERVER_REALM_INFO = feature("server_realm_info", SERVER, servers, default = recommended)
    // Integrated server (singleplayer opened to LAN): same stripping as server_strip_signatures
    @JvmField val LAN_STRIP_SIGNATURES = feature("lan_strip_signatures", SERVER, client, since = "1.19.1", default = recommended)

    /** Set by the platform entrypoint before anything checks a flag. */
    @JvmStatic
    lateinit var environment: Environment

    fun available(): List<Feature> = all.filter { it.isAvailable(environment) }

    @JvmStatic
    fun isActive(feature: Feature): Boolean {
        if (!::environment.isInitialized || !feature.isAvailable(environment)) return false
        val config = ConfigManager.config
        if (!config.enabled) return false
        return when (config.features[feature.id] ?: Toggle.DEFAULT) {
            Toggle.ON -> true
            Toggle.OFF -> false
            Toggle.DEFAULT -> feature.defaultFor(config.profile, environment)
        }
    }
}

/** `Features.TELEMETRY.active` */
val Feature.active: Boolean get() = Features.isActive(this)
