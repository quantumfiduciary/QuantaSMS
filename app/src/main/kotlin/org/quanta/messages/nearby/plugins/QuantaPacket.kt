package org.quanta.messages.nearby.plugins

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import java.util.UUID

@Serializable
data class QuantaPacket(
    val id: String = UUID.randomUUID().toString(),
    val type: String,
    val body: JsonObject = JsonObject(emptyMap()),
    val version: Int = 1,
)

@Serializable
data class QuantaPacketEnvelope(
    val senderFingerprint: String,
    val senderAlias: String = "",
    val packet: QuantaPacket,
)

fun JsonObject.string(key: String): String? =
    (get(key) as? JsonPrimitive)?.content

fun JsonObject.long(key: String): Long? =
    (get(key) as? JsonPrimitive)?.content?.toLongOrNull()

fun JsonObject.int(key: String): Int? =
    (get(key) as? JsonPrimitive)?.content?.toIntOrNull()

fun JsonObject.bool(key: String): Boolean? =
  (get(key) as? JsonPrimitive)?.content?.toBooleanStrictOrNull()

fun jsonBody(block: () -> Map<String, JsonElement>): JsonObject = buildJsonObject {
    block().forEach { (k, v) -> put(k, v) }
}
