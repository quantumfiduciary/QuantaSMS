package org.quanta.messages.nearby.db

import android.content.Context
import org.quanta.messages.crypto.QuantaSecureFile
import java.io.File
import java.security.SecureRandom

object NearbyDatabasePassphrase {

    private const val KEY_FILE = "nearby_db_passphrase.enc"

    fun getBytes(context: Context): ByteArray {
        val file = File(context.filesDir, KEY_FILE)
        if (file.exists()) {
            return QuantaSecureFile.read(context, file)
        }
        val passphrase = ByteArray(32).also { SecureRandom().nextBytes(it) }
        QuantaSecureFile.write(context, file, passphrase)
        return passphrase
    }
}
