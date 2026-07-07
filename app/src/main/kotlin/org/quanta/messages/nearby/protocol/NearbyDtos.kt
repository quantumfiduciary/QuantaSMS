package org.quanta.messages.nearby.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class DeviceInfoDto(
    val alias: String,
    val version: String,
    val deviceModel: String? = null,
    val deviceType: String? = "mobile",
    val fingerprint: String,
    val port: Int,
    val protocol: String = "https",
    val download: Boolean = true,
    val announce: Boolean? = null,
    val publicKey: String? = null,
    val capabilities: List<String>? = null,
)

@Serializable
data class PrepareUploadRequest(
    val info: DeviceInfoDto,
    val files: Map<String, FileMetadataDto>,
)

@Serializable
data class FileMetadataDto(
    val id: String,
    val fileName: String,
    val size: Long,
    val fileType: String? = null,
    val sha256: String? = null,
    val preview: String? = null,
)

@Serializable
data class PrepareUploadResponse(
    val sessionId: String,
    val files: Map<String, String>,
)

@Serializable
data class PrepareDownloadResponse(
    val info: DeviceInfoDto,
    val sessionId: String,
    val files: Map<String, FileMetadataDto>,
)

object NearbyJson {
    val instance = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }
}
