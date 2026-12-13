package io.github.jpdagostin0.noantifeatures.advert

import com.google.gson.JsonParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DiscoveryParsingTest {
    private fun resource(name: String) = javaClass.getResource(name)!!.readText()

    @Test
    fun `parses the public uploader listing`() {
        // Captured from https://ely.by/api/legacy/skins?uploader=DrotZawk&sort=time
        val (entries, last) = SkinCatalog.parsePage(resource("/advert/skins-uploader.json"))
        assertEquals(1, last)
        assertEquals(6, entries.size)
        val newest = entries.first()
        assertEquals(5495680L, newest.id)
        assertEquals("c909d449466a8fca90c72ccc97677f8f", newest.md5)
        assertTrue(newest.slim)
        assertTrue(entries.all { it.md5 != null && it.url.startsWith("https://ely.by/storage/skins/") })
    }

    @Test
    fun `md5 comes from the storage file name`() {
        assertEquals("5c22fc4cb7ca6d22e7e834fd760180ba", SkinCatalog.md5Of("https://ely.by/storage/skins/5c22fc4cb7ca6d22e7e834fd760180ba.png"))
        assertNull(SkinCatalog.md5Of("https://ely.by/storage/skins/default.png"))
    }

    private val advert = Advert("mc.example.net", 25565, "Alex's server", "", "26.4", "Alex", 1_800_000_000L)
    private val entry = advert.toEntry("26.4")

    @Test
    fun `answers the realms list and join locally`() {
        val list = JsonParser.parseString(assertNotNull(RealmsJson.answer("worlds", listOf(entry), "26.4"))).asJsonObject
        val server = list.getAsJsonArray("servers").single().asJsonObject
        val id = server.get("id").asLong
        assertTrue(RealmsJson.isLocalId(id))
        assertEquals("OPEN", server.get("state").asString)
        assertEquals("COMPATIBLE", server.get("compatibility").asString)
        assertEquals("Alex", server.get("owner").asString)

        val join = JsonParser.parseString(assertNotNull(RealmsJson.answer("worlds/v1/$id/join/pc", listOf(entry), "26.4"))).asJsonObject
        assertEquals("mc.example.net:25565", join.get("address").asString)
        assertNull(RealmsJson.answer("worlds/v1/123/join/pc", listOf(entry), "26.4"))
        assertEquals("COMPATIBLE", RealmsJson.answer("mco/client/compatible", emptyList(), "26.4"))
        assertNull(RealmsJson.answer("worlds/123/backups", emptyList(), "26.4"))
    }

    @Test
    fun `paths and ids are read from request urls`() {
        assertEquals("worlds/v1/-42/join/pc", RealmsJson.pathOf("https://pc.realms.minecraft.net/worlds/v1/-42/join/pc"))
        assertEquals("worlds", RealmsJson.pathOf("https://pc.realms.minecraft.net/worlds?x=1"))
        assertEquals(-42L, RealmsJson.idInPath("worlds/v1/-42/join/pc"))
        assertEquals("[::1]:25565", advert.copy(address = "::1").hostAndPort)
    }

    @Test
    fun `merges adverts into a real realms list`() {
        val merged = RealmsJson.mergeServerList("""{"servers":[{"id":7,"name":"Real"}]}""", listOf(entry), "26.4")
        val servers = JsonParser.parseString(merged).asJsonObject.getAsJsonArray("servers")
        assertEquals(listOf(7L, RealmsJson.idFor(entry)), servers.map { it.asJsonObject.get("id").asLong })
        assertEquals("not json", RealmsJson.mergeServerList("not json", listOf(entry), "26.4"))
    }
}
