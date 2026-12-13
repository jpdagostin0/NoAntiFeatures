package io.github.jpdagostin0.noantifeatures.realms

import com.google.gson.JsonParser
import io.github.jpdagostin0.noantifeatures.advert.RealmsJson
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RealmStatusTest {
    private val alex = UUID.fromString("6f8a6b2e-1111-4222-8333-944455556666")

    @Test
    fun `addresses are told apart from mojang invite codes`() {
        listOf("play.example.net", "1.2.3.4", "1.2.3.4:25570", "localhost", "localhost:25599", "[::1]:25565", "mc.example.net:1")
            .forEach { assertTrue(JoinedServers.isAddress(it), it) }
        listOf("", "ABCD1234", "abc-def-ghi", "has space.com", "a/b.com")
            .forEach { assertFalse(JoinedServers.isAddress(it), it) }
    }

    @Test
    fun `redeem urls give the code`() {
        assertEquals("play.example.net:25570", RealmsJson.redeemedCode("https://frontendlegacy.realms.minecraft-services.net/api/v1.0/invite/codes/use/play.example.net:25570"))
        assertNull(RealmsJson.redeemedCode("https://pc.realms.minecraft.net/worlds"))
    }

    @Test
    fun `status with the noantifeatures block`() {
        val status = JsonParser.parseString("""
            {"version":{"name":"1.21.11","protocol":774},"players":{"max":20,"online":2,
             "sample":[{"name":"Alex","id":"$alex"},{"name":"\u00a7eWelcome","id":"00000000-0000-0000-0000-000000000000"}]},
             "description":{"text":"A Minecraft Server"},
             "noantifeatures":{"version":1,"realm":{"name":"Alex's Realm","motd":"Survival","owner":"Alex"}}}
        """).asJsonObject
        val entry = RealmStatus.entry("joined|mc.example.net", "mc.example.net", status, 774)
        assertEquals("Alex's Realm", entry.name)
        assertEquals("Survival", entry.motd)
        assertEquals("Alex", entry.owner)
        assertTrue(entry.compatible)
        assertEquals(listOf(alex), entry.online)

        val live = JsonParser.parseString(RealmsJson.livePlayers(listOf(entry))).asJsonObject.getAsJsonArray("lists").single().asJsonObject
        assertEquals(RealmsJson.idFor(entry), live.get("serverId").asLong)
        assertEquals(alex.toString(), JsonParser.parseString(live.get("playerList").asString).asJsonArray.single().asJsonObject.get("playerId").asString)
    }

    @Test
    fun `plain vanilla status`() {
        val status = JsonParser.parseString("""
            {"version":{"name":"Paper 1.20.4","protocol":765},"players":{"max":20,"online":0},
             "description":{"text":"","extra":[{"text":"\u00a7aHello "},{"text":"world","bold":true},"\n line two"]}}
        """).asJsonObject
        val entry = RealmStatus.entry("joined|x", "mc.example.net:25570", status, 774)
        assertEquals("mc.example.net:25570", entry.name)
        assertEquals("Hello world line two", entry.motd)
        assertEquals("", entry.owner)
        assertFalse(entry.compatible)
        val server = RealmsJson.server(entry, "1.21.11")
        assertEquals("Hello world line two (Paper 1.20.4)", server.get("motd").asString)
        assertEquals("UNVERIFIABLE", server.get("compatibility").asString)
        assertEquals("OPEN", server.get("state").asString)
        assertNotNull(RealmsJson.answer("worlds/v1/${RealmsJson.idFor(entry)}/join/pc", listOf(entry), "1.21.11"))
    }
}
