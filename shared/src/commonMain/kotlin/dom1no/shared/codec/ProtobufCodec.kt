package dom1no.shared.codec

import dom1no.shared.social.PROTOBUF_MEDIA_TYPE
import kotlinx.serialization.KSerializer
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.protobuf.ProtoBuf

/**
 * Shared binary Protocol Buffers codec used across HTTP endpoints and WebSocket frames.
 */
object ProtobufCodec {
    const val CONTENT_TYPE: String = PROTOBUF_MEDIA_TYPE

    val format: ProtoBuf = ProtoBuf {
        encodeDefaults = true
    }

    inline fun <reified T> encode(value: T): ByteArray = format.encodeToByteArray(value)

    inline fun <reified T> decode(bytes: ByteArray): T = format.decodeFromByteArray(bytes)

    fun <T> encode(serializer: KSerializer<T>, value: T): ByteArray =
        format.encodeToByteArray(serializer, value)

    fun <T> decode(serializer: KSerializer<T>, bytes: ByteArray): T =
        format.decodeFromByteArray(serializer, bytes)
}
