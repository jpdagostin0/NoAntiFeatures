package io.github.jpdagostin0.noantifeatures.realms

import io.github.jpdagostin0.noantifeatures.config.ConfigManager
import io.github.jpdagostin0.noantifeatures.config.JoinedServerConfig
import org.slf4j.LoggerFactory
import java.net.InetSocketAddress
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Servers joined through the Realms "Enter Invite Code" box by typing their address. Kept in the
 * config (`realms.joined`); each listing pings them so name, MOTD, owner and online players are live.
 */
object JoinedServers {
    private val LOGGER = LoggerFactory.getLogger("noantifeatures")
    private const val TIMEOUT_MS = 3_000

    /** Resolves `host[:port]` (SRV records included) to what to connect to; null when it doesn't resolve. */
    fun interface Resolver {
        fun resolve(code: String): Target?
    }

    class Target(val socket: InetSocketAddress, val host: String, val port: Int)

    private val workers = Executors.newFixedThreadPool(4) { task ->
        Thread(task, "NoAntiFeatures Realms ping").apply { isDaemon = true }
    }

    private val latest = ConcurrentHashMap<String, RealmEntry>()

    /** True for codes that are server addresses rather than Mojang invite codes. */
    @JvmStatic
    fun isAddress(code: String): Boolean {
        val c = code.trim()
        if (c.isEmpty() || c.any { it.isWhitespace() || it == '/' }) return false
        return c.startsWith("[") || c.substringBeforeLast(':').let { '.' in it || it.equals("localhost", true) } ||
            ':' in c
    }

    fun keyOf(code: String) = "joined|" + code.trim().lowercase()

    /** Pings [code]; on success remembers it and returns its entry, else throws with the reason. */
    fun join(code: String, resolver: Resolver, protocol: Int): RealmEntry {
        val trimmed = code.trim()
        val entry = ping(trimmed, resolver, protocol) ?: throw IllegalArgumentException("$trimmed did not answer a status ping")
        val config = ConfigManager.config
        if (config.realms.joined.none { keyOf(it.address) == entry.key }) {
            config.realms.joined.add(JoinedServerConfig().apply { address = trimmed; name = entry.name })
            ConfigManager.save()
        }
        latest[entry.key] = entry
        LOGGER.info("Joined {} ({}) through its invite code", trimmed, entry.name)
        return entry
    }

    fun leave(key: String) {
        val config = ConfigManager.config
        if (config.realms.joined.removeIf { keyOf(it.address) == key }) ConfigManager.save()
        latest.remove(key)
    }

    /** Last known entries without waiting (offline ones closed, under their last known name). */
    fun current(): List<RealmEntry> = ConfigManager.config.realms.joined.map { latest[keyOf(it.address)] ?: offline(it) }

    /** Pings every joined server in parallel, waiting at most [waitMs] in total. */
    fun refresh(resolver: Resolver, protocol: Int, waitMs: Long): List<RealmEntry> {
        val joined = ConfigManager.config.realms.joined.toList()
        val pings = joined.map { server ->
            CompletableFuture.supplyAsync({
                ping(server.address, resolver, protocol)?.also { entry ->
                    latest[entry.key] = entry
                    if (entry.name != server.name) {
                        server.name = entry.name
                        ConfigManager.save()
                    }
                } ?: offline(server).also { latest[it.key] = it }
            }, workers)
        }
        runCatching { CompletableFuture.allOf(*pings.toTypedArray()).get(waitMs, TimeUnit.MILLISECONDS) }
        return current()
    }

    private fun offline(server: JoinedServerConfig) = RealmEntry(
        key = keyOf(server.address),
        address = server.address,
        name = server.name.ifBlank { server.address },
        motd = "Offline",
        owner = "",
        version = "",
        compatible = false,
        open = false,
    )

    private fun ping(code: String, resolver: Resolver, protocol: Int): RealmEntry? = try {
        val target = resolver.resolve(code) ?: return null
        RealmStatus.entry(keyOf(code), code, StatusPing.ping(target.socket, target.host, target.port, protocol, TIMEOUT_MS), protocol)
    } catch (e: Exception) {
        LOGGER.debug("Status ping of {} failed: {}", code, e.toString())
        null
    }
}
