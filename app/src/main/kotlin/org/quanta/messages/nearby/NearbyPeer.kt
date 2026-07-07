package org.quanta.messages.nearby

data class NearbyPeer(
    val fingerprint: String,
    val alias: String,
    val ipAddress: String,
    val port: Int,
    val protocol: String = "https",
    val deviceModel: String? = null,
    val deviceType: String? = null,
    val lastSeen: Long = System.currentTimeMillis(),
) {
    val baseUrl: String
        get() = "${protocol}://$ipAddress:$port"
}
