package io.github.jpdagostin0.noantifeatures.elyby

import org.junit.jupiter.api.Assumptions.assumeTrue
import java.io.IOException
import java.net.URI
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Offline tests always run; the live ones (real ely.by, no account) need `NAF_LIVE=1`. */
class ElyByTest {
    private fun live() = assumeTrue(System.getenv("NAF_LIVE") == "1", "set NAF_LIVE=1 to hit ely.by")

    @Test
    fun fileStoreIsOwnerOnly() {
        val dir = Files.createTempDirectory("naf-token")
        val store = FileTokenStore(dir.resolve("t.token"))
        assertNull(store.load())
        store.save("abc")
        assertEquals("abc", FileTokenStore(dir.resolve("t.token")).load())
        assertEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(dir.resolve("t.token"))))
        store.clear()
        assertNull(FileTokenStore(dir.resolve("t.token")).load())
    }

    @Test
    fun queryParsing() {
        val uri = URI("https://account.ely.by/oauth2/v1/ely?scope=account_info%2Caccount_email&state=a%20b&response_type=code")
        assertEquals(mapOf("scope" to "account_info,account_email", "state" to "a b", "response_type" to "code"), ElyHttp.query(uri))
    }

    @Test
    fun bogusLogin() {
        live()
        val outcome = AccountsApi("https://account.ely.by").login("zz_noaf_nonexistent_user_42", "x", null)
        assertIs<AccountsApi.LoginOutcome.Failure>(outcome)
        assertEquals("No Ely.by account with that username or e-mail", outcome.message)
        assertIs<LinkResult.Failure>(ElyAccount.link("zz_noaf_nonexistent_user_42", "x", null))
    }

    @Test
    fun bogusRefreshToken() {
        live()
        assertFailsWith<AccountsApi.RefreshTokenRevoked> { AccountsApi("https://account.ely.by").refresh("bogus") }
    }

    @Test
    fun oauthCompleteNeedsAuth() {
        live()
        val params = mapOf("client_id" to "ely", "redirect_uri" to "https://ely.by/authorization/oauth", "response_type" to "code", "scope" to "account_info account_email", "state" to "x")
        assertFailsWith<IOException> { AccountsApi("https://account.ely.by").completeOauth("bogus.jwt.token", params) }
    }

    @Test
    fun siteLoginRedirect() {
        live()
        val response = ElyHttp.get(URI("https://ely.by/authorization/login"))
        assertEquals(302, response.statusCode())
        val location = URI(response.headers().firstValue("location").get())
        assertEquals("account.ely.by", location.host)
        assertTrue(location.path.endsWith("/ely"))
        assertTrue("state" in ElyHttp.query(location))
    }

    @Test
    fun nicknameToId() {
        live()
        assertEquals(1L, ElyUsers.idOf("ErickSkrauch"))
        // custom profile address (/Viktor): resolved through the profile page
        assertEquals(19457L, ElyUsers.idOf("_Viktor_"))
        // plain /u<id> profile
        assertEquals(3024449L, ElyUsers.idOf("ErickSkrauchTest"))
        assertNull(ElyUsers.idOf("zz_noaf_nonexistent_user_42"))
    }

    @Test
    fun profileIds() {
        live()
        val erick = java.util.UUID.fromString("ffc8fdc9-5824-509e-8a57-c99b940fb996")
        assertEquals(erick, ElyProfiles.idOf("erickskrauch"))
        assertEquals("ErickSkrauch", ElyProfiles.nameOf(erick))
        // not cached yet: goes through /session/profile/<uuid>
        assertEquals("_Viktor_", ElyProfiles.nameOf(java.util.UUID.fromString("820790ee-96b3-58af-bff8-863870cf5894")))
        val names = ElyFriends.of("ErickSkrauch").map { it.nickname }
        val ids = ElyProfiles.idsOf(names + "zz_noaf_nonexistent_user_42")
        println("${ids.size} of ${names.size} friends have a Minecraft profile")
        assertTrue(ids.size > names.size / 2)
        assertNull(ids["zz_noaf_nonexistent_user_42"])
    }

    @Test
    fun publicFriends() {
        live()
        val friends = ElyFriends.of("ErickSkrauch")
        println("ErickSkrauch has ${friends.size} friends, first: ${friends.take(3)}")
        assertTrue(friends.size > 50, "paged list should be complete")
        assertTrue(friends.all { it.userId > 0 && it.status in setOf(FriendStatus.ONLINE, FriendStatus.OFFLINE) })
        assertEquals(friends.size, friends.map { it.userId }.toSet().size)
        // not linked: changes refuse
        assertEquals(false, ElyFriends.add("ErickSkrauch"))
    }
}
