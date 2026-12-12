package io.github.jpdagostin0.noantifeatures.elyby

import com.microsoft.credentialstorage.SecretStore
import com.microsoft.credentialstorage.StorageProvider
import com.microsoft.credentialstorage.model.StoredToken
import com.microsoft.credentialstorage.model.StoredTokenType
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.nio.file.attribute.PosixFilePermissions

/** [TokenStore] implementations; platforms pick one through [TokenStores.create]. */
object TokenStores {
    /**
     * Clients: the OS keyring (libsecret, Windows Credential Manager, macOS Keychain), falling back to
     * `<dir>/noantifeatures-elyby.token` (0600) when no keyring is available. Servers: the file only.
     */
    @JvmStatic
    fun create(dir: Path, preferKeyring: Boolean): TokenStore {
        val file = FileTokenStore(dir.resolve("noantifeatures-elyby.token"))
        if (!preferKeyring) return file
        val keyring = KeyringTokenStore.createOrNull() ?: return file
        return FallbackTokenStore(keyring, file)
    }
}

/** Plain file readable only by the owner (where the file system supports POSIX permissions). */
class FileTokenStore(private val path: Path) : TokenStore {
    @Volatile
    private var cached: String? = null

    @Volatile
    private var loaded = false

    override fun load(): String? {
        if (!loaded) {
            cached = try {
                if (Files.isRegularFile(path)) Files.readString(path).trim().ifEmpty { null } else null
            } catch (e: Exception) {
                ElyHttp.LOGGER.warn("Could not read {}", path, e)
                null
            }
            loaded = true
        }
        return cached
    }

    @Synchronized
    override fun save(token: String) {
        path.parent?.let(Files::createDirectories)
        val tmp = path.resolveSibling(path.fileName.toString() + ".tmp")
        Files.deleteIfExists(tmp)
        try {
            Files.createFile(tmp, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")))
        } catch (e: UnsupportedOperationException) {
            Files.createFile(tmp) // Windows: the user profile's ACLs apply
        }
        Files.writeString(tmp, token, StandardOpenOption.TRUNCATE_EXISTING)
        Files.move(tmp, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE)
        cached = token
        loaded = true
    }

    @Synchronized
    override fun clear() {
        Files.deleteIfExists(path)
        cached = null
        loaded = true
    }
}

/** The OS keyring through Microsoft's credential-secure-storage (JNA, which Minecraft clients ship). */
class KeyringTokenStore private constructor(private val keyring: SecretStore<StoredToken>) : TokenStore {
    @Volatile
    private var cached: String? = null

    @Volatile
    private var loaded = false

    override fun load(): String? {
        if (!loaded) {
            cached = keyring.get(KEY)?.let { String(it.value) }?.ifEmpty { null }
            loaded = true
        }
        return cached
    }

    @Synchronized
    override fun save(token: String) {
        keyring.delete(KEY)
        check(keyring.add(KEY, StoredToken(token.toCharArray(), StoredTokenType.REFRESH))) { "The OS keyring refused the token" }
        cached = token
        loaded = true
    }

    @Synchronized
    override fun clear() {
        keyring.delete(KEY)
        cached = null
        loaded = true
    }

    companion object {
        private const val KEY = "NoAntiFeatures ely.by refresh token"

        /** Null when no secure keyring is reachable (no JNA, no Secret Service, headless...). */
        @JvmStatic
        fun createOrNull(): KeyringTokenStore? = try {
            StorageProvider.getTokenStorage(true, StorageProvider.SecureOption.REQUIRED)?.let(::KeyringTokenStore)
        } catch (e: Throwable) {
            ElyHttp.LOGGER.info("No OS keyring available for the Ely.by token ({}); using a file", e.toString())
            null
        }
    }
}

/** [primary] (keyring) when it works, [fallback] (file) otherwise; a stray file copy is removed once the keyring works. */
class FallbackTokenStore(private val primary: TokenStore, private val fallback: TokenStore) : TokenStore {
    override fun load(): String? = attempt { primary.load() } ?: fallback.load()

    override fun save(token: String) {
        if (attempt { primary.save(token) } != null) {
            attempt { fallback.clear() }
        } else {
            fallback.save(token)
        }
    }

    override fun clear() {
        attempt { primary.clear() }
        fallback.clear()
    }

    private fun <T> attempt(block: () -> T): T? = try {
        block()
    } catch (e: Throwable) {
        ElyHttp.LOGGER.warn("OS keyring access failed; using the token file", e)
        null
    }
}
