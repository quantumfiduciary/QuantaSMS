package org.quanta.messages.nearby

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import org.quanta.messages.extensions.config
import org.quanta.messages.helpers.NEARBY_DEFAULT_PORT
import org.quanta.messages.nearby.crypto.NearbyCertificate
import org.quanta.messages.nearby.protocol.NearbyJson

@Serializable
data class NearbyQrPayload(
  val v: Int = 1,
  val alias: String,
  val fingerprint: String,
  val port: Int = NEARBY_DEFAULT_PORT,
    val protocol: String = "http",
  val ip: String? = null,
)

object NearbyQrHelper {

  fun buildPayload(context: Context, ip: String? = null): NearbyQrPayload {
    val cert = NearbyCertificate.loadOrCreate(context)
    return NearbyQrPayload(
      alias = context.config.nearbyAlias,
      fingerprint = cert.fingerprint,
      port = context.config.nearbyPort,
      ip = ip,
    )
  }

  fun encodePayload(payload: NearbyQrPayload): String {
    return NearbyJson.instance.encodeToString(payload)
  }

  fun decodePayload(text: String): NearbyQrPayload? {
    return runCatching {
      NearbyJson.instance.decodeFromString<NearbyQrPayload>(text)
    }.getOrNull()
  }

  fun toBitmap(text: String, size: Int = 512): Bitmap {
    val hints = mapOf(EncodeHintType.MARGIN to 1)
    val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
    for (x in 0 until size) {
      for (y in 0 until size) {
        bitmap.setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
      }
    }
    return bitmap
  }

  fun registerFromPayload(payload: NearbyQrPayload, ip: String) {
    NearbyPeerRegistry.upsert(
      NearbyPeer(
        fingerprint = payload.fingerprint,
        alias = payload.alias,
        ipAddress = ip,
        port = payload.port,
        protocol = payload.protocol,
      ),
    )
  }
}
