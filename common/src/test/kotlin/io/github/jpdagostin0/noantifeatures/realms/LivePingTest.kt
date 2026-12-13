package io.github.jpdagostin0.noantifeatures.realms

import io.github.jpdagostin0.noantifeatures.advert.RealmsJson
import io.github.jpdagostin0.noantifeatures.config.ConfigManager
import io.github.jpdagostin0.noantifeatures.features.Environment
import io.github.jpdagostin0.noantifeatures.features.McVersion
import io.github.jpdagostin0.noantifeatures.features.Platform
import java.net.InetSocketAddress
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** `NAF_PING=host:port ./gradlew :common:test --tests '*LivePingTest*'` against a running server. */
class LivePingTest {
    private val resolver = JoinedServers.Resolver { code ->
        val host = code.substringBeforeLast(':')
        val port = code.substringAfterLast(':', "25565").toInt()
        JoinedServers.Target(InetSocketAddress(host, port), host, port)
    }

    @Test
    fun `joins a running server by address`() {
        val code = System.getenv("NAF_PING") ?: return
        ConfigManager.init(Files.createTempDirectory("naf").resolve("config.yml"), Environment(McVersion.parse("1.19.2"), Platform.CLIENT))
        val entry = JoinedServers.join(code, resolver, 760)
        println("entry: $entry")
        println("server json: ${RealmsJson.server(entry, "1.19.2")}")
        assertEquals(listOf(code), ConfigManager.config.realms.joined.map { it.address })
        assertEquals(entry.key, JoinedServers.refresh(resolver, 760, 4_000).single().key)
        assertFailsWith<IllegalArgumentException> { JoinedServers.join("127.0.0.1:1", resolver, 760) }
        JoinedServers.leave(entry.key)
        assertEquals(emptyList(), JoinedServers.current())
    }
}
