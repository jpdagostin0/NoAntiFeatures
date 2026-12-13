package io.github.jpdagostin0.noantifeatures.advert

import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.Random
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AdvertCodecTest {
    private val advert = Advert(
        address = "play.example.org",
        port = 25570,
        name = "Friends SMP",
        motd = "Vanilla survival, no resets",
        version = "1.21.11",
        owner = "Steve_Ely",
        published = 1_800_000_000L,
    )

    @Test
    fun `round trips through a PNG`() {
        val png = AdvertCodec.encode(advert)
        assertEquals(advert, AdvertCodec.decode(png))
    }

    @Test
    fun `is a legal 64x64 skin with transparent overlay and opaque body`() {
        val image = ImageIO.read(ByteArrayInputStream(AdvertCodec.encode(advert)))
        assertEquals(64, image.width)
        assertEquals(64, image.height)
        // Hat layer (40..56, 0..8) and jacket (16..40, 32..48) stay transparent
        assertEquals(0, image.getRGB(44, 4) ushr 24)
        assertEquals(0, image.getRGB(20, 40) ushr 24)
        // Body front and the classic-width arm column are opaque (no slim auto-detection)
        assertEquals(0xFF, image.getRGB(24, 24) ushr 24)
        assertEquals(0xFF, image.getRGB(54, 24) ushr 24)
        // Writes the file to build/ for eyeballing
        Path.of("build").toFile().takeIf { it.isDirectory }?.let { Files.write(it.toPath().resolve("advert-sample.png"), AdvertCodec.encode(advert)) }
    }

    @Test
    fun `survives damaged pixels`() {
        val image = AdvertCodec.encodeImage(advert)
        val random = Random(42)
        // 24 data pixels flipped to a wrong color (72 bits, ~30 bytes) spread over the skin
        val pixels = SkinLayout.DATA_PIXELS.toMutableList().also { it.shuffle(random) }.take(24)
        for (p in pixels) {
            val x = p % 64
            val y = p / 64
            image.setRGB(x, y, image.getRGB(x, y) xor 0x00FFFFFF)
        }
        assertEquals(advert, AdvertCodec.decode(image))
    }

    @Test
    fun `survives color noise and palette re-encoding`() {
        val noisy = AdvertCodec.encodeImage(advert)
        val random = Random(7)
        for (y in 0 until 64) for (x in 0 until 64) {
            val argb = noisy.getRGB(x, y)
            fun jitter(shift: Int) = ((argb shr shift and 0xFF) + random.nextInt(81) - 40).coerceIn(0, 255) shl shift
            noisy.setRGB(x, y, (argb and 0xFF000000.toInt()) or jitter(16) or jitter(8) or jitter(0))
        }
        assertEquals(advert, AdvertCodec.decode(noisy))

        val indexed = BufferedImage(64, 64, BufferedImage.TYPE_BYTE_INDEXED)
        indexed.createGraphics().apply { drawImage(AdvertCodec.encodeImage(advert), 0, 0, null); dispose() }
        val out = ByteArrayOutputStream()
        ImageIO.write(indexed, "png", out)
        assertEquals(advert, AdvertCodec.decode(out.toByteArray()))
    }

    @Test
    fun `rejects ordinary skins and garbage`() {
        val random = Random(1)
        val skin = BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB)
        for (y in 0 until 64) for (x in 0 until 64) skin.setRGB(x, y, random.nextInt())
        assertNull(AdvertCodec.decode(skin))
        assertNull(AdvertCodec.decode(BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB)))
        assertNull(AdvertCodec.decode(byteArrayOf(1, 2, 3)))

        // Marker intact but data destroyed beyond what error correction can fix
        val broken = AdvertCodec.encodeImage(advert)
        for (p in SkinLayout.DATA_PIXELS.take(400)) broken.setRGB(p % 64, p / 64, random.nextInt() or 0xFF000000.toInt())
        assertNull(AdvertCodec.decode(broken))
    }

    @Test
    fun `long fields are cut to fit`() {
        val long = advert.copy(
            address = "a".repeat(300) + ".example.org",
            name = "Ünïcødé ".repeat(20),
            motd = "m".repeat(500),
            version = "v".repeat(50),
            owner = "o".repeat(40),
        )
        val decoded = assertNotNull(AdvertCodec.decode(AdvertCodec.encode(long)))
        assertEquals(Advert.MAX_ADDRESS, decoded.address.length)
        assertTrue(long.name.startsWith(decoded.name))
        assertTrue(decoded.name.toByteArray().size <= Advert.MAX_NAME)
        assertEquals(Advert.MAX_MOTD, decoded.motd.length)
        assertEquals(Advert.MAX_OWNER, decoded.owner.length)
    }

    @Test
    fun `payload checksum catches corruption`() {
        val bytes = AdvertPayload.write(advert)
        assertEquals(advert, AdvertPayload.read(bytes))
        bytes[10] = (bytes[10] + 1).toByte()
        assertNull(AdvertPayload.read(bytes))
    }
}
