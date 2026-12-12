package io.github.jpdagostin0.noantifeatures.advert

import java.security.MessageDigest

/**
 * Where an advertising skin keeps its data on the 64x64 skin texture (classic arms).
 * Data lives in the base layer of body, arms and legs, three bits per pixel as one of eight
 * strongly separated colors; the head is a plain face and the unused top-left 8x8 block holds
 * a fixed marker. Overlay layers stay transparent, so it is an ordinary wearable skin.
 */
internal object SkinLayout {
    const val SIZE = 64

    /** Base layer faces of body, right arm/leg, left arm/leg: (x0, y0, x1, y1), end exclusive. */
    private val DATA_REGIONS = listOf(
        intArrayOf(4, 16, 12, 20), intArrayOf(0, 20, 16, 32), // right leg
        intArrayOf(20, 16, 36, 20), intArrayOf(16, 20, 40, 32), // body
        intArrayOf(44, 16, 52, 20), intArrayOf(40, 20, 56, 32), // right arm
        intArrayOf(20, 48, 28, 52), intArrayOf(16, 52, 32, 64), // left leg
        intArrayOf(36, 48, 44, 52), intArrayOf(32, 52, 48, 64), // left arm
    )

    /** Head base layer (top/bottom row and the four sides). */
    val HEAD_REGIONS = listOf(intArrayOf(8, 0, 24, 8), intArrayOf(0, 8, 32, 16))

    /** Parts of the texture the game keeps opaque on 64x64 skins; unused pixels there are filled. */
    val OPAQUE_REGIONS = listOf(intArrayOf(0, 0, 32, 16), intArrayOf(0, 16, 64, 32), intArrayOf(16, 48, 48, 64))

    /** Unused by every model: never rendered, so free for the marker. */
    val MARKER_REGION = intArrayOf(0, 0, 8, 8)

    /** Data pixels in encoding order, as x + y * SIZE. */
    val DATA_PIXELS: IntArray = DATA_REGIONS.flatMap { (x0, y0, x1, y1) ->
        (y0 until y1).flatMap { y -> (x0 until x1).map { x -> x + y * SIZE } }
    }.toIntArray()

    const val BITS_PER_PIXEL = 3

    /** Bytes the data pixels hold. */
    val CAPACITY = DATA_PIXELS.size * BITS_PER_PIXEL / 8

    private const val LOW = 0x30
    private const val HIGH = 0xD0

    /** ARGB for a 3-bit symbol: each bit picks a dark or bright channel. */
    fun color(symbol: Int): Int {
        fun channel(bit: Int) = if (symbol shr bit and 1 == 1) HIGH else LOW
        return (0xFF shl 24) or (channel(2) shl 16) or (channel(1) shl 8) or channel(0)
    }

    /** Nearest symbol for an ARGB pixel (per-channel threshold), tolerant to small color shifts. */
    fun symbol(argb: Int): Int {
        fun bit(shift: Int) = if (argb shr shift and 0xFF >= 0x80) 1 else 0
        return (bit(16) shl 2) or (bit(8) shl 1) or bit(0)
    }

    /** 64 marker symbols derived from a fixed string. */
    val MARKER: IntArray = run {
        val hash = MessageDigest.getInstance("SHA-256").digest("noantifeatures:advert:v1".toByteArray())
        IntArray(64) { i ->
            val bit = i * 3
            val value = ((hash[bit / 8].toInt() and 0xFF) shl 8) or (hash[bit / 8 + 1].toInt() and 0xFF)
            value shr (13 - bit % 8) and 7
        }
    }

    fun markerPixel(i: Int): Int = (MARKER_REGION[0] + i % 8) + (MARKER_REGION[1] + i / 8) * SIZE

    fun contains(regions: List<IntArray>, x: Int, y: Int) =
        regions.any { (x0, y0, x1, y1) -> x in x0 until x1 && y in y0 until y1 }
}
