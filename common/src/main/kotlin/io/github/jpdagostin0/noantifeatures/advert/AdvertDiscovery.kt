package io.github.jpdagostin0.noantifeatures.advert

import io.github.jpdagostin0.noantifeatures.elyby.ElyFriends
import io.github.jpdagostin0.noantifeatures.elyby.FriendStatus
import org.slf4j.LoggerFactory
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.Base64
import java.util.Optional
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/**
 * Client side of elyby_realms: finds the servers the player's Ely.by friends (and the player)
 * advertise. Runs on its own daemon thread; callers read [current] or wait briefly with [await].
 * Decoded skins are cached by file MD5 (catalog files never change), in memory and in [cacheFile].
 */
object AdvertDiscovery {
    private val LOGGER = LoggerFactory.getLogger("noantifeatures")
    private const val REFRESH_INTERVAL_MS = 5 * 60_000L

    /** Optional on-disk cache of decoded skins, set by the client at startup. */
    @JvmStatic
    var cacheFile: Path? = null

    private val executor = Executors.newSingleThreadExecutor { task ->
        Thread(task, "NoAntiFeatures Realms discovery").apply { isDaemon = true }
    }

    /** Per-account listing and skin downloads run in parallel; ely.by answers each slowly. */
    private val workers = Executors.newFixedThreadPool(8) { task ->
        Thread(task, "NoAntiFeatures Realms discovery worker").apply { isDaemon = true }
    }

    @Volatile
    private var adverts: List<Advert> = emptyList()

    @Volatile
    private var lastRefresh = 0L
    private var lastNickname: String? = null
    private var pending: CompletableFuture<List<Advert>>? = null

    private val decoded = ConcurrentHashMap<String, Optional<Advert>>()
    private var cacheLoaded = false
    private var friendsUnavailableLogged = false

    /** Last discovered adverts, newest per server. Never blocks. */
    @JvmStatic
    fun current(): List<Advert> = adverts

    /** Starts a refresh unless one is running or the last one is recent. */
    @Synchronized
    fun refresh(nickname: String, force: Boolean = false): CompletableFuture<List<Advert>> {
        pending?.let { if (!it.isDone) return it }
        val fresh = nickname == lastNickname && System.currentTimeMillis() - lastRefresh < REFRESH_INTERVAL_MS
        if (fresh && !force) return CompletableFuture.completedFuture(adverts)
        lastNickname = nickname
        return CompletableFuture.supplyAsync({ discover(nickname) }, executor).also { pending = it }
    }

    /** Refreshes if needed and waits up to [timeoutMs]; returns what is known by then. Not for the render thread. */
    @JvmStatic
    fun await(nickname: String, timeoutMs: Long): List<Advert> = try {
        refresh(nickname).get(timeoutMs, TimeUnit.MILLISECONDS)
    } catch (_: TimeoutException) {
        adverts
    } catch (e: Exception) {
        LOGGER.warn("Ely.by Realms discovery failed", e)
        adverts
    }

    private fun discover(nickname: String): List<Advert> {
        loadCache()
        val people = linkedMapOf(nickname.lowercase() to nickname)
        for (friend in friends(nickname)) people.putIfAbsent(friend.lowercase(), friend)
        val found = people.values
            .map { person -> CompletableFuture.supplyAsync({ advertsOf(person) }, workers) }
            .flatMap { it.join() }
        val latest = found.groupBy { it.key }.values
            .map { versions -> versions.maxBy { it.published } }
            .sortedWith(compareBy({ !it.owner.equals(nickname, ignoreCase = true) }, { it.owner.lowercase() }, { it.name.lowercase() }))
        adverts = latest
        lastRefresh = System.currentTimeMillis()
        saveCache()
        LOGGER.debug("Ely.by Realms: {} advertised server(s) from {} account(s)", latest.size, people.size)
        return latest
    }

    private fun friends(nickname: String): List<String> = try {
        ElyFriends.of(nickname)
            .filter { it.status == FriendStatus.ONLINE || it.status == FriendStatus.OFFLINE }
            .map { it.nickname }
    } catch (_: UnsupportedOperationException) {
        if (!friendsUnavailableLogged) LOGGER.info("Ely.by friends are not available yet; Realms only lists your own servers")
        friendsUnavailableLogged = true
        emptyList()
    } catch (e: Exception) {
        LOGGER.warn("Could not load Ely.by friends of {}: {}", nickname, e.toString())
        emptyList()
    }

    /** Adverts [nickname] uploaded; skins someone else's server encodes are ignored. */
    internal fun advertsOf(nickname: String): List<Advert> = try {
        SkinCatalog.uploads(nickname)
            .filter { !it.slim } // advertising skins are always classic
            .mapNotNull(::decode)
            .filter { it.owner.equals(nickname, ignoreCase = true) }
    } catch (e: Exception) {
        LOGGER.warn("Could not list Ely.by skins of {}: {}", nickname, e.toString())
        emptyList()
    }

    private fun decode(entry: SkinEntry): Advert? {
        val key = entry.md5 ?: entry.url
        decoded[key]?.let { return it.orElse(null) }
        val advert = try {
            AdvertCodec.decode(SkinCatalog.download(entry.url))
        } catch (e: IOException) {
            // Not cached: try again on the next refresh
            LOGGER.debug("Could not download {}: {}", entry.url, e.toString())
            return null
        }
        decoded[key] = Optional.ofNullable(advert)
        return advert
    }

    /** Lines of `md5<TAB>base64 payload` or `md5<TAB>-` for skins that aren't adverts. */
    private fun loadCache() {
        if (cacheLoaded) return
        cacheLoaded = true
        val file = cacheFile ?: return
        try {
            if (!Files.exists(file)) return
            for (line in Files.readAllLines(file, StandardCharsets.UTF_8)) {
                val (md5, value) = line.split('\t', limit = 2).takeIf { it.size == 2 } ?: continue
                val advert = if (value == "-") null else AdvertPayload.read(Base64.getDecoder().decode(value))
                decoded[md5] = Optional.ofNullable(advert)
            }
        } catch (e: Exception) {
            LOGGER.debug("Ignoring unreadable Realms cache {}: {}", file, e.toString())
        }
    }

    private fun saveCache() {
        val file = cacheFile ?: return
        try {
            val lines = decoded.entries.map { (md5, advert) ->
                md5 + "\t" + (advert.map { Base64.getEncoder().encodeToString(AdvertPayload.write(it)) }.orElse("-"))
            }
            file.parent?.let(Files::createDirectories)
            Files.write(file, lines, StandardCharsets.UTF_8)
        } catch (e: IOException) {
            LOGGER.debug("Could not write Realms cache {}: {}", file, e.toString())
        }
    }
}
