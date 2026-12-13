package io.github.jpdagostin0.noantifeatures.advert

import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.CRC32

/**
 * Binary form of an [Advert]: magic "NAF", format version, fields, CRC32.
 * Strings are length-prefixed UTF-8 (one byte), cut to the limits in [Advert.Companion].
 */
object AdvertPayload {
    private val MAGIC = byteArrayOf('N'.code.toByte(), 'A'.code.toByte(), 'F'.code.toByte())
    private const val FORMAT = 1

    /** Largest possible payload with every field at its limit. */
    const val MAX_SIZE = 3 + 1 + 4 + 2 +
        5 + Advert.MAX_ADDRESS + Advert.MAX_NAME + Advert.MAX_MOTD + Advert.MAX_VERSION + Advert.MAX_OWNER + 4

    fun write(advert: Advert): ByteArray {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { out ->
            out.write(MAGIC)
            out.writeByte(FORMAT)
            out.writeInt(advert.published.coerceIn(0, 0xFFFFFFFFL).toInt())
            out.writeShort(advert.port)
            out.string(advert.address, Advert.MAX_ADDRESS)
            out.string(advert.name, Advert.MAX_NAME)
            out.string(advert.motd, Advert.MAX_MOTD)
            out.string(advert.version, Advert.MAX_VERSION)
            out.string(advert.owner, Advert.MAX_OWNER)
        }
        val crc = CRC32().apply { update(bytes.toByteArray()) }.value
        DataOutputStream(bytes).use { it.writeInt(crc.toInt()) }
        return bytes.toByteArray()
    }

    /** Parses [data] (trailing padding allowed); null unless magic, format and checksum all match. */
    fun read(data: ByteArray): Advert? = try {
        val input = DataInputStream(data.inputStream())
        val magic = ByteArray(3).also(input::readFully)
        if (!magic.contentEquals(MAGIC) || input.readUnsignedByte() != FORMAT) {
            null
        } else {
            val published = input.readInt().toLong() and 0xFFFFFFFFL
            val port = input.readUnsignedShort()
            val address = input.string()
            val name = input.string()
            val motd = input.string()
            val version = input.string()
            val owner = input.string()
            val length = data.size - input.available()
            val crc = CRC32().apply { update(data, 0, length) }.value.toInt()
            if (input.readInt() != crc || address.isEmpty() || port == 0) {
                null
            } else {
                Advert(address, port, name, motd, version, owner, published)
            }
        }
    } catch (_: java.io.IOException) {
        null
    }

    private fun DataOutputStream.string(value: String, limit: Int) {
        val bytes = truncateUtf8(value, limit)
        writeByte(bytes.size)
        write(bytes)
    }

    private fun DataInputStream.string(): String {
        val bytes = ByteArray(readUnsignedByte()).also(::readFully)
        return String(bytes, StandardCharsets.UTF_8)
    }

    /** At most [limit] bytes of UTF-8, never splitting a code point. */
    internal fun truncateUtf8(value: String, limit: Int): ByteArray {
        val bytes = value.toByteArray(StandardCharsets.UTF_8)
        if (bytes.size <= limit) return bytes
        var end = limit
        // Back off continuation bytes (10xxxxxx) so the cut lands on a code point boundary
        while (end > 0 && (bytes[end].toInt() and 0xC0) == 0x80) end--
        return bytes.copyOf(end)
    }
}
