package org.quanta.messages.crypto

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class SmsKeyQrPayload(
    val v: Int = 1,
    val phone: String,
    val pubKey: String,
)

object SmsKeyQrHelper {

    private val json = Json { ignoreUnknownKeys = true }

    fun buildPayload(context: Context, phone: String): SmsKeyQrPayload {
        return SmsKeyQrPayload(
            phone = SmsContactKeyStore.normalize(phone),
            pubKey = QuantaIdentity.getPublicKeyBase64(context),
        )
    }

    fun encodePayload(payload: SmsKeyQrPayload): String = json.encodeToString(payload)

    fun decodePayload(text: String): SmsKeyQrPayload? {
        return runCatching { json.decodeFromString<SmsKeyQrPayload>(text) }.getOrNull()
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

    fun registerFromPayload(context: Context, payload: SmsKeyQrPayload) {
        SmsContactKeyStore.savePublicKey(context, payload.phone, payload.pubKey)
    }
}
