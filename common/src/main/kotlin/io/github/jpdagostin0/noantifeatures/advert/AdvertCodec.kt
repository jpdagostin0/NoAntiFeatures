package io.github.jpdagostin0.noantifeatures.advert

import com.google.zxing.common.reedsolomon.GenericGF
import com.google.zxing.common.reedsolomon.ReedSolomonDecoder
import com.google.zxing.common.reedsolomon.ReedSolomonEncoder
import com.google.zxing.common.reedsolomon.ReedSolomonException
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import javax.imageio.ImageIO

/**
 * Turns an [Advert] into a 64x64 skin PNG and back. The payload is split into two interleaved
 * Reed-Solomon blocks (ZXing, GF(256)); each corrects up to 32 damaged bytes, so recolored or
 * re-encoded pixels are tolerated. See [SkinLayout] for where the bits go.
 */
object AdvertCodec {
    private const val BLOCKS = 2
    private val BLOCK_SIZE = SkinLayout.CAPACITY / BLOCKS
    private const val EC_PER_BLOCK = 64
    private val DATA_PER_BLOCK = BLOCK_SIZE - EC_PER_BLOCK

    /** Marker symbols that may differ before an image is rejected outright. */
    private const val MARKER_TOLERANCE = 8

    private val field = GenericGF.QR_CODE_FIELD_256

    init {
        check(DATA_PER_BLOCK * BLOCKS >= AdvertPayload.MAX_SIZE) { "Advert payload doesn't fit the skin" }
    }

    fun encode(advert: Advert): ByteArray {
        val out = ByteArrayOutputStream()
        ImageIO.write(encodeImage(advert), "png", out)
        return out.toByteArray()
    }

    fun encodeImage(advert: Advert): BufferedImage {
        val payload = AdvertPayload.write(advert).copyOf(DATA_PER_BLOCK * BLOCKS)
        val codewords = IntArray(BLOCK_SIZE * BLOCKS)
        val encoder = ReedSolomonEncoder(field)
        for (block in 0 until BLOCKS) {
            val words = IntArray(BLOCK_SIZE)
            for (i in 0 until DATA_PER_BLOCK) words[i] = payload[block * DATA_PER_BLOCK + i].toInt() and 0xFF
            encoder.encode(words, EC_PER_BLOCK)
            // Interleave so damage to neighbouring pixels spreads across both blocks
            for (i in 0 until BLOCK_SIZE) codewords[i * BLOCKS + block] = words[i]
        }

        val image = BufferedImage(SkinLayout.SIZE, SkinLayout.SIZE, BufferedImage.TYPE_INT_ARGB)
        paintBase(image)
        for (i in 0 until 64) {
            val p = SkinLayout.markerPixel(i)
            image.setRGB(p % SkinLayout.SIZE, p / SkinLayout.SIZE, SkinLayout.color(SkinLayout.MARKER[i]))
        }
        SkinLayout.DATA_PIXELS.forEachIndexed { index, p ->
            image.setRGB(p % SkinLayout.SIZE, p / SkinLayout.SIZE, SkinLayout.color(symbolAt(codewords, index)))
        }
        return image
    }

    /** Null when [png] isn't a readable advertising skin. */
    fun decode(png: ByteArray): Advert? {
        val image = try {
            ImageIO.read(ByteArrayInputStream(png))
        } catch (_: IOException) {
            null
        } ?: return null
        return decode(image)
    }

    fun decode(image: BufferedImage): Advert? {
        if (image.width != SkinLayout.SIZE || image.height != SkinLayout.SIZE) return null
        fun symbolAtPixel(p: Int) = SkinLayout.symbol(image.getRGB(p % SkinLayout.SIZE, p / SkinLayout.SIZE))

        val markerErrors = (0 until 64).count { symbolAtPixel(SkinLayout.markerPixel(it)) != SkinLayout.MARKER[it] }
        if (markerErrors > MARKER_TOLERANCE) return null

        val codewords = IntArray(BLOCK_SIZE * BLOCKS)
        var bitBuffer = 0
        var bitCount = 0
        var next = 0
        for (p in SkinLayout.DATA_PIXELS) {
            bitBuffer = (bitBuffer shl SkinLayout.BITS_PER_PIXEL) or symbolAtPixel(p)
            bitCount += SkinLayout.BITS_PER_PIXEL
            if (bitCount >= 8) {
                bitCount -= 8
                codewords[next++] = bitBuffer shr bitCount and 0xFF
                bitBuffer = bitBuffer and ((1 shl bitCount) - 1)
            }
        }

        val decoder = ReedSolomonDecoder(field)
        val payload = ByteArray(DATA_PER_BLOCK * BLOCKS)
        for (block in 0 until BLOCKS) {
            val words = IntArray(BLOCK_SIZE) { codewords[it * BLOCKS + block] }
            try {
                decoder.decode(words, EC_PER_BLOCK)
            } catch (_: ReedSolomonException) {
                return null
            }
            for (i in 0 until DATA_PER_BLOCK) payload[block * DATA_PER_BLOCK + i] = words[i].toByte()
        }
        return AdvertPayload.read(payload)
    }

    /** The 3-bit symbol for data pixel [index]: bits are read MSB first across the codeword stream. */
    private fun symbolAt(codewords: IntArray, index: Int): Int {
        var symbol = 0
        for (k in 0 until SkinLayout.BITS_PER_PIXEL) {
            val bit = index * SkinLayout.BITS_PER_PIXEL + k
            val word = codewords[bit / 8]
            symbol = (symbol shl 1) or (word shr (7 - bit % 8) and 1)
        }
        return symbol
    }

    /** Opaque filler, a simple face on the head, transparent overlay. */
    private fun paintBase(image: BufferedImage) {
        for (y in 0 until SkinLayout.SIZE) {
            for (x in 0 until SkinLayout.SIZE) {
                val color = when {
                    SkinLayout.contains(SkinLayout.HEAD_REGIONS, x, y) -> headColor(x, y)
                    SkinLayout.contains(SkinLayout.OPAQUE_REGIONS, x, y) -> FILLER
                    else -> 0
                }
                image.setRGB(x, y, color)
            }
        }
    }

    private const val FILLER = 0xFF202020.toInt()
    private const val SKIN = 0xFFC8A07A.toInt()
    private const val HAIR = 0xFF4A3020.toInt()
    private const val EYE_WHITE = 0xFFF0F0F0.toInt()
    private const val EYE = 0xFF3050A0.toInt()
    private const val MOUTH = 0xFF8A5040.toInt()

    private fun headColor(x: Int, y: Int): Int = when {
        y < 8 -> if (x < 16) HAIR else SKIN // top: hair, bottom: chin
        x in 24 until 32 -> HAIR // back of the head
        y < 10 -> HAIR // fringe on every side
        x in 8 until 16 && y == 12 -> when (x) {
            9, 14 -> EYE_WHITE
            10, 13 -> EYE
            else -> SKIN
        }
        x in 11 until 13 && y == 14 -> MOUTH
        else -> SKIN
    }
}
