package org.quanta.messages.nearby.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.quanta.messages.extensions.config
import org.quanta.messages.helpers.NEARBY_DB_ENCRYPTED_MIGRATED
import java.io.File

@Database(
    entities = [NearbyMessageEntity::class, NearbyPeerEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class NearbyDatabase : RoomDatabase() {
    abstract fun nearbyDao(): NearbyDao

    companion object {
        @Volatile
        private var instance: NearbyDatabase? = null
        @Volatile
        private var sqlCipherLoaded = false

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE nearby_peers ADD COLUMN unread_count INTEGER NOT NULL DEFAULT 0",
                )
            }
        }

        fun invalidateInstance() {
            synchronized(this) {
                instance?.close()
                instance = null
            }
        }

        fun getInstance(context: Context): NearbyDatabase {
            val appContext = context.applicationContext
            val encrypted = appContext.config.nearbyEncryptDb
            return instance ?: synchronized(this) {
                instance ?: buildDatabase(appContext, encrypted).also { instance = it }
            }
        }

        fun migrateToEncrypted(context: Context) {
            val appContext = context.applicationContext
            val prefs = appContext.config
            if (prefs.nearbyDbEncryptedMigrated || !prefs.nearbyEncryptDb) return
            val plain = buildDatabase(appContext, encrypted = false)
            val peers = runBlocking { plain.nearbyDao().getPeers() }
            val messages = runBlocking { plain.nearbyDao().getAllMessages() }
            plain.close()
            instance = null
            File(appContext.filesDir, "nearby.db").delete()
            File(appContext.filesDir, "nearby.db-shm").delete()
            File(appContext.filesDir, "nearby.db-wal").delete()
            val encryptedDb = buildDatabase(appContext, encrypted = true)
            runBlocking {
                val dao = encryptedDb.nearbyDao()
                peers.forEach { dao.upsertPeer(it) }
                messages.forEach { dao.insertMessage(it) }
            }
            prefs.nearbyDbEncryptedMigrated = true
            instance = encryptedDb
        }

        private fun buildDatabase(context: Context, encrypted: Boolean): NearbyDatabase {
            val builder = Room.databaseBuilder(
                context,
                NearbyDatabase::class.java,
                "nearby.db",
            ).addMigrations(MIGRATION_1_2)
            if (encrypted) {
                ensureSqlCipherLoaded()
                val factory = SupportOpenHelperFactory(NearbyDatabasePassphrase.getBytes(context))
                builder.openHelperFactory(factory)
            }
            return builder.allowMainThreadQueries().build()
        }

        private fun ensureSqlCipherLoaded() {
            if (!sqlCipherLoaded) {
                System.loadLibrary("sqlcipher")
                sqlCipherLoaded = true
            }
        }
    }
}
