package io.github.jpdagostin0.noantifeatures.server

import io.github.jpdagostin0.noantifeatures.features.Features
import io.github.jpdagostin0.noantifeatures.realms.RealmStatus
//? if >=1.19.4 {
import com.mojang.serialization.Codec
import com.mojang.serialization.JsonOps
import com.mojang.serialization.DataResult
import com.mojang.serialization.DynamicOps
import com.mojang.serialization.Encoder
//?} else {
/*import com.google.gson.JsonObject
*///?}

/**
 * Additions to the status (server list ping) response:
 * - server_advertise_no_reports: `"preventsChatReports": true` and `"enforcesSecureChat": false`,
 *   which No Chat Reports-style clients read to mark the server as safe;
 * - server_realm_info: the `noantifeatures` block (Realm name, MOTD, owner) that clients read when
 *   the server is joined with its address as a Realms invite code.
 */
object StatusAdvertiser {
    const val PREVENTS_CHAT_REPORTS = "preventsChatReports"
    const val ENFORCES_SECURE_CHAT = "enforcesSecureChat"

    private val noReports get() = Features.SERVER_ADVERTISE_NO_REPORTS.isActive()
    private val realmInfo get() = Features.SERVER_REALM_INFO.isActive()

    @JvmStatic
    fun isActive(): Boolean = noReports || realmInfo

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
                    var out = status
                    if (noReports) {
                        out = ops.set(out, PREVENTS_CHAT_REPORTS, ops.createBoolean(true))
                        out = ops.set(out, ENFORCES_SECURE_CHAT, ops.createBoolean(false))
                    }
                    if (realmInfo) out = ops.set(out, RealmStatus.KEY, JsonOps.INSTANCE.convertTo(ops, RealmStatus.block()))
                    out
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
        if (noReports) {
            status.addProperty(PREVENTS_CHAT_REPORTS, true)
            status.addProperty(ENFORCES_SECURE_CHAT, false)
        }
        if (realmInfo) status.add(RealmStatus.KEY, RealmStatus.block())
    }
    *///?}
}
