package io.github.jpdagostin0.noantifeatures.realms

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Server list ping (handshake + status request) returning the raw status JSON, so fields the
 * vanilla client and ping libraries drop (our `noantifeatures` block) stay readable.
 * Address resolution (SRV records) is the caller's: the client passes vanilla's resolver result.
 */
object StatusPing {
    fun ping(target: InetSocketAddress, host: String, port: Int, protocol: Int, timeoutMs: Int): JsonObject {
        Socket().use { socket ->
            socket.connect(target, timeoutMs)
            socket.soTimeout = timeoutMs
            val out = DataOutputStream(socket.getOutputStream())
            val handshake = ByteArrayOutputStream().also { bytes ->
                DataOutputStream(bytes).apply {
                    writeVarInt(0x00)
                    writeVarInt(protocol)
                    writeString(host)
                    writeShort(port)
                    writeVarInt(1)
                }
            }.toByteArray()
            out.writeVarInt(handshake.size)
            out.write(handshake)
            out.writeVarInt(1)
            out.writeVarInt(0x00)
            out.flush()

            val input = DataInputStream(socket.getInputStream())
            input.readVarInt() // packet length
            val id = input.readVarInt()
            if (id != 0x00) throw IOException("Unexpected status packet $id")
            val length = input.readVarInt()
            if (length !in 0..(1 shl 21)) throw IOException("Bad status length $length")
            val json = ByteArray(length).also(input::readFully).toString(Charsets.UTF_8)
            return JsonParser.parseString(json).asJsonObject
        }
    }

    private fun DataOutputStream.writeVarInt(value: Int) {
        var v = value
        while (v and 0x7F.inv() != 0) {
            writeByte((v and 0x7F) or 0x80)
            v = v ushr 7
        }
        writeByte(v)
    }

    private fun DataOutputStream.writeString(value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        writeVarInt(bytes.size)
        write(bytes)
    }

    private fun DataInputStream.readVarInt(): Int {
        var result = 0
        for (shift in 0 until 35 step 7) {
            val b = readUnsignedByte()
            result = result or ((b and 0x7F) shl shift)
            if (b and 0x80 == 0) return result
        }
        throw IOException("VarInt too long")
    }
}
