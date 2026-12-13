package io.github.jpdagostin0.noantifeatures.advert

import com.google.gson.Gson
import com.google.gson.JsonParser
import io.github.jpdagostin0.noantifeatures.config.ConfigManager
import io.github.jpdagostin0.noantifeatures.elyby.ElyAccount
import io.github.jpdagostin0.noantifeatures.elyby.ElySite
import io.github.jpdagostin0.noantifeatures.elyby.FilePart
import io.github.jpdagostin0.noantifeatures.elyby.SiteBody
import io.github.jpdagostin0.noantifeatures.features.Features
import io.github.jpdagostin0.noantifeatures.realms.RealmStatus
import org.slf4j.LoggerFactory
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit

/**
 * Server side of elyby_advertise. Keeps exactly one advertising skin in the linked owner's ely.by
 * catalog: uploads it (POST /api/legacy/skins, multipart `file`; uploading never changes the skin
 * the owner wears, that is a separate PUT /api/legacy/users/skin), re-uploads when the config,
 * version or owner change or when the skin disappeared, and deletes it (DELETE /api/legacy/skins/<id>)
 * when the flag is turned off or the address is cleared. Checks every few minutes on its own thread,
 * so runtime toggles need no restart.
 */
object AdvertPublisher {
    private val LOGGER = LoggerFactory.getLogger("noantifeatures")
    private const val FIRST_CHECK_SECONDS = 20L
    private const val INTERVAL_SECONDS = 10 * 60L
    private val SKIN_ID = Regex("""/skins/s(\d+)""")

    private var executor: ScheduledExecutorService? = null
    private lateinit var statePath: Path
    private lateinit var minecraftVersion: String
    private var lastProblem: String? = null

    /** What was uploaded last, persisted next to the config. */
    private class State(var skinId: Long = 0, var md5: String = "", var fingerprint: String = "", var owner: String = "")

    /** [stateFile] remembers the uploaded skin across restarts. */
    @Synchronized
    fun start(stateFile: Path, version: String) {
        if (executor != null) return
        statePath = stateFile
        minecraftVersion = version
        executor = Executors.newSingleThreadScheduledExecutor { task ->
            Thread(task, "NoAntiFeatures Ely.by advertising").apply { isDaemon = true }
        }.also { it.scheduleWithFixedDelay(::reconcileSafely, FIRST_CHECK_SECONDS, INTERVAL_SECONDS, TimeUnit.SECONDS) }
    }

    @Synchronized
    fun stop() {
        executor?.shutdownNow()
        executor = null
    }

    /** Re-checks now (e.g. after a config reload). */
    fun reconcileNow(): Future<*>? = executor?.submit(::reconcileSafely)

    private fun reconcileSafely() {
        try {
            reconcile()
        } catch (e: UnsupportedOperationException) {
            problem("Ely.by account support is not available yet; not advertising")
        } catch (e: Exception) {
            problem("Ely.by advertising failed: $e")
        }
    }

    private fun reconcile() {
        val config = ConfigManager.config.elyby.advertise
        val state = loadState()
        state?.owner?.let { RealmStatus.knownOwner = it }
        val wanted = Features.ELYBY_ADVERTISE.isActive() && config.address.isNotBlank()
        if (!wanted) {
            if (state != null) remove(state)
            return
        }
        if (!ElyAccount.isLinked) return problem("Ely.by advertising is on but no Ely.by account is linked")
        val site = ElyAccount.site() ?: return problem("Ely.by advertising: could not log in to ely.by")
        RealmStatus.knownOwner = site.nickname

        val advert = Advert(
            address = config.address.trim(),
            port = config.port,
            name = config.name.ifBlank { "${site.nickname}'s server" },
            motd = config.motd,
            version = minecraftVersion,
            owner = site.nickname,
            published = System.currentTimeMillis() / 1000,
        )
        if (state != null && state.fingerprint == advert.fingerprint && state.owner == site.nickname && stillListed(state)) {
            lastProblem = null
            return
        }

        val png = AdvertCodec.encode(advert)
        val md5 = md5(png)
        val skinId = upload(site, png, md5) ?: return problem("Ely.by advertising: upload was not accepted")
        LOGGER.info("Advertising {} on ely.by as skin {} of {}", advert.hostAndPort, skinId, site.nickname)
        if (state != null && state.skinId != skinId) delete(site, state.skinId)
        saveState(State(skinId, md5, advert.fingerprint, site.nickname))
        lastProblem = null
    }

    private fun remove(state: State) {
        val site = (if (ElyAccount.isLinked) ElyAccount.site() else null)
            ?: return problem("Ely.by advertising is off but the old advert can't be removed: no linked account")
        if (delete(site, state.skinId)) {
            LOGGER.info("Removed the ely.by advertising skin {}", state.skinId)
            Files.deleteIfExists(statePath)
        }
    }

    /** True unless the public catalog positively lacks the skin (network errors count as listed). */
    private fun stillListed(state: State): Boolean = try {
        SkinCatalog.uploads(state.owner).any { it.id == state.skinId || it.md5 == state.md5 }
    } catch (e: Exception) {
        true
    }

    private fun upload(site: ElySite, png: ByteArray, md5: String): Long? {
        val file = FilePart("file", "noantifeatures-advert.png", "image/png", png)
        val response = site.send("POST", "/api/legacy/skins", SiteBody.Multipart(emptyMap(), listOf(file)))
        if (response.status !in 200..299) {
            LOGGER.warn("ely.by rejected the advertising skin: HTTP {} {}", response.status, response.body.take(300))
            return null
        }
        val error = errorOf(response.body)
        if (error != null) LOGGER.warn("ely.by answered the upload with: {}", error)
        // The site answers with the new skin's page; fall back to finding the file by its MD5
        SKIN_ID.find(response.body)?.groupValues?.get(1)?.toLong()?.let { return it }
        response.headers.entries.firstOrNull { it.key.equals("Location", ignoreCase = true) }
            ?.value?.firstNotNullOfOrNull { SKIN_ID.find(it) }?.groupValues?.get(1)?.toLong()?.let { return it }
        return SkinCatalog.uploads(site.nickname).firstOrNull { it.md5 == md5 }?.id
    }

    private fun delete(site: ElySite, skinId: Long): Boolean {
        val response = site.send("DELETE", "/api/legacy/skins/$skinId")
        val ok = response.status in 200..299 || response.status == 404
        if (!ok) LOGGER.warn("Could not delete ely.by skin {}: HTTP {} {}", skinId, response.status, response.body.take(300))
        return ok
    }

    /** The site's AJAX answers carry `error` (and `text`) when something went wrong; "success" means fine. */
    private fun errorOf(body: String): String? = try {
        val json = JsonParser.parseString(body).asJsonObject
        val error = json.get("error")?.takeIf { it.isJsonPrimitive }?.asString
        if (error == null || "success" in error) null else listOfNotNull(error, json.get("text")?.asString).joinToString(": ")
    } catch (_: Exception) {
        null
    }

    private fun problem(message: String) {
        if (message != lastProblem) LOGGER.warn(message) else LOGGER.debug(message)
        lastProblem = message
    }

    private fun loadState(): State? = try {
        if (Files.exists(statePath)) {
            Gson().fromJson(String(Files.readAllBytes(statePath), StandardCharsets.UTF_8), State::class.java)?.takeIf { it.skinId > 0 }
        } else {
            null
        }
    } catch (e: Exception) {
        LOGGER.warn("Ignoring unreadable {}: {}", statePath, e.toString())
        null
    }

    private fun saveState(state: State) {
        statePath.parent?.let(Files::createDirectories)
        Files.write(statePath, Gson().toJson(state).toByteArray(StandardCharsets.UTF_8))
    }

    private fun md5(bytes: ByteArray) = MessageDigest.getInstance("MD5").digest(bytes).joinToString("") { "%02x".format(it) }
}
