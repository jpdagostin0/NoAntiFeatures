package io.github.jpdagostin0.noantifeatures.advert

/**
 * Whether the game logs in through a third-party Yggdrasil server (Ely.by via authlib-injector or
 * Loki) rather than Mojang. Such sessions can't use the real Realms service, and their tokens must
 * not be sent to it.
 */
object AuthEnvironment {
    private val MOJANG_HOSTS = listOf("mojang.com", "minecraft.net", "minecraftservices.com")
    private val HOST_PROPERTIES = listOf(
        "minecraft.api.auth.host",
        "minecraft.api.account.host",
        "minecraft.api.session.host",
        "minecraft.api.services.host",
    )
    private val AGENT_CLASSES = listOf(
        "moe.yushi.authlibinjector.javaagent.AuthlibInjectorPremain",
        "moe.yushi.authlibinjector.Premain",
        "org.unmojang.loki.Loki",
    )

    @JvmStatic
    val thirdPartyAuth: Boolean by lazy {
        System.getProperty("authlibinjector.yggdrasil.prefetched") != null ||
            System.getProperty("org.to2mbn.authlibinjector.config.prefetched") != null ||
            System.getProperty("Loki.url") != null ||
            System.getProperty("minecraft.api.env") == "custom" ||
            HOST_PROPERTIES.any { key -> System.getProperty(key)?.let { !isMojang(it) } ?: false } ||
            AGENT_CLASSES.any(::loadable)
    }

    private fun isMojang(url: String): Boolean {
        val host = url.substringAfter("://").substringBefore('/').substringBefore(':').lowercase()
        return MOJANG_HOSTS.any { host == it || host.endsWith(".$it") }
    }

    /** Java agents live on the system class path, outside the mod class loaders. */
    private fun loadable(name: String) = try {
        Class.forName(name, false, ClassLoader.getSystemClassLoader())
        true
    } catch (_: Throwable) {
        false
    }
}
