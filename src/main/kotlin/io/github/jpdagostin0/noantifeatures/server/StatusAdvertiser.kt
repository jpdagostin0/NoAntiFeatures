package io.github.jpdagostin0.noantifeatures.server

import io.github.jpdagostin0.noantifeatures.features.Features
//? if >=1.19.4 {
import com.mojang.serialization.Codec
import com.mojang.serialization.DataResult
import com.mojang.serialization.DynamicOps
import com.mojang.serialization.Encoder
//?} else {
/*import com.google.gson.JsonObject
*///?}

/**
 * server_advertise_no_reports: the status (server list ping) response carries
 * `"preventsChatReports": true` and `"enforcesSecureChat": false`, which No Chat Reports-style
 * clients read to mark the server as safe.
 */
object StatusAdvertiser {
    const val PREVENTS_CHAT_REPORTS = "preventsChatReports"
    const val ENFORCES_SECURE_CHAT = "enforcesSecureChat"

    @JvmStatic
    fun isActive(): Boolean = Features.SERVER_ADVERTISE_NO_REPORTS.isActive()

    //? if >=1.19.4 {
    /** Wraps the status codec; decoding is untouched, encoding adds the fields while the flag is on. */
    @JvmStatic
    fun <A : Any> wrap(codec: Codec<A>): Codec<A> = Codec.of(
        object : Encoder<A> {
            // DFU is @NullMarked from 26.1 on, which makes T non-null for Kotlin
            //? if >=26.1 {
            override fun <T : Any> encode(input: A, ops: DynamicOps<T>, prefix: T): DataResult<T> {
            //?} else {
            /*override fun <T> encode(input: A, ops: DynamicOps<T>, prefix: T): DataResult<T> {
            *///?}
                val encoded = codec.encode(input, ops, prefix)
                if (!isActive()) return encoded
                return encoded.map { status ->
                    val withFlag = ops.set(status, PREVENTS_CHAT_REPORTS, ops.createBoolean(true))
                    ops.set(withFlag, ENFORCES_SECURE_CHAT, ops.createBoolean(false))
                }
            }

            override fun toString() = "NoAntiFeatures[$codec]"
        },
        codec,
    )
    //?} else {
    /*// 1.19.2 serializes the status with Gson: edit the serialized object in place.
    @JvmStatic
    fun advertise(status: JsonObject) {
        if (!isActive()) return
        status.addProperty(PREVENTS_CHAT_REPORTS, true)
        status.addProperty(ENFORCES_SECURE_CHAT, false)
    }
    *///?}
}
