package io.github.jpdagostin0.noantifeatures.userapi

import io.github.jpdagostin0.noantifeatures.NoAntiFeatures
import io.github.jpdagostin0.noantifeatures.config.ConfigManager
import java.lang.management.ManagementFactory
import java.net.URI
import java.util.Base64

/**
 * Which authentication server the game was launched against. Decided once, from what launchers and
 * agents leave in the JVM: authlib-injector (`-javaagent:authlib-injector.jar=<server>`,
 * `authlibinjector.*` properties), Loki (`Loki.*` properties, its agent) and authlib's own
 * `minecraft.api.*.host` overrides.
 */
object AuthServer {
    enum class Kind {
        /** Mojang/Microsoft; nothing points elsewhere. */
        MOJANG,

        /** A third-party server identified as Ely.by (no Minecraft services endpoints at all). */
        ELYBY,

        /** Another third-party server; services may or may not be implemented. */
        OTHER,
    }

    private val HOST_PROPERTIES = setOf(
        "minecraft.api.auth.host",
        "minecraft.api.account.host",
        "minecraft.api.session.host",
        "minecraft.api.services.host",
        "minecraft.api.profiles.host",
        "minecraft.api.discovery.host",
    )
    private val MOJANG_DOMAINS = listOf("mojang.com", "minecraftservices.com", "minecraft.net", "xboxlive.com", "microsoft.com")
    private val AGENT_JARS = listOf("authlib-injector", "authlibinjector", "loki")
    private val AGENT_CLASSES = listOf("moe.yushi.authlibinjector.AuthlibInjector", "org.unmojang.loki.Loki")

    @JvmStatic
    val kind: Kind by lazy {
        val detected = runCatching { detect() }.getOrElse {
            NoAntiFeatures.LOGGER.warn("Could not inspect the authentication setup", it)
            Kind.MOJANG
        }
        NoAntiFeatures.LOGGER.info("Authentication server: {}", detected)
        detected
    }

    @JvmStatic
    val isThirdParty: Boolean get() = kind != Kind.MOJANG

    @JvmStatic
    val isElyBy: Boolean get() = kind == Kind.ELYBY

    private fun detect(): Kind {
        val hints = mutableListOf<String>()
        var thirdParty = false

        val properties = System.getProperties()
        for (name in properties.stringPropertyNames()) {
            val value = properties.getProperty(name) ?: continue
            when {
                name.startsWith("authlibinjector.") || name.startsWith("org.to2mbn.authlibinjector.") || name.startsWith("Loki.") -> {
                    thirdParty = true
                    hints += value
                    if (name.endsWith(".prefetched")) decodeBase64(value)?.let(hints::add)
                }
                name in HOST_PROPERTIES && !isMojang(value) -> {
                    thirdParty = true
                    hints += value
                }
            }
        }

        for (argument in runCatching { ManagementFactory.getRuntimeMXBean().inputArguments }.getOrDefault(emptyList())) {
            if (!argument.startsWith("-javaagent:")) continue
            val spec = argument.removePrefix("-javaagent:")
            val jar = spec.substringBefore('=').substringAfterLast('/').substringAfterLast('\\').lowercase()
            if (AGENT_JARS.any { it in jar }) {
                thirdParty = true
                if ('=' in spec) hints += spec.substringAfter('=')
            }
        }

        if (AGENT_CLASSES.any(::isPresent)) thirdParty = true
        if (!thirdParty) return Kind.MOJANG

        val elyHosts = elyHosts()
        return if (hints.any { hint -> elyHosts.any { hint.contains(it, ignoreCase = true) } }) Kind.ELYBY else Kind.OTHER
    }

    /** "ely.by" plus the hosts of the configured Ely.by URLs (mirrors, self-hosted instances). */
    private fun elyHosts(): Set<String> {
        val elyby = ConfigManager.config.elyby
        val configured = listOf(elyby.authserverUrl, elyby.accountsUrl, elyby.skinsystemUrl, elyby.siteUrl)
            .mapNotNull { runCatching { URI(it).host }.getOrNull() }
            .filter { it.isNotBlank() }
        return setOf("ely.by") + configured
    }

    private fun isMojang(url: String): Boolean {
        val host = runCatching { URI(url).host }.getOrNull() ?: url
        return MOJANG_DOMAINS.any { host == it || host.endsWith(".$it") }
    }

    private fun decodeBase64(value: String): String? =
        runCatching { String(Base64.getDecoder().decode(value.trim()), Charsets.UTF_8) }.getOrNull()

    private fun isPresent(className: String): Boolean =
        runCatching { Class.forName(className, false, ClassLoader.getSystemClassLoader()) }.isSuccess
}
