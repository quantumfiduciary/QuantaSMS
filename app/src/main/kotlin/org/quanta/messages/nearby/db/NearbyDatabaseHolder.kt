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
        private var instanceEncrypted: Boolean? = null

        @Volatile
        private var sqlCipherLoaded = false

        private val lock = Any()

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE nearby_peers ADD COLUMN unread_count INTEGER NOT NULL DEFAULT 0",
                )
            }
        }

        fun invalidateInstance() {
            synchronized(lock) {
                invalidateInstanceUnlocked()
            }
        }

        fun getInstance(context: Context): NearbyDatabase {
            val appContext = context.applicationContext
            val wantsEncrypted = appContext.config.nearbyEncryptDb && canUseSqlCipher()
            synchronized(lock) {
                val cached = instance
                if (cached != null && instanceEncrypted == wantsEncrypted) {
                    return cached
                }
                invalidateInstanceUnlocked()
                val db = openDatabase(appContext, wantsEncrypted)
                instance = db
                instanceEncrypted = wantsEncrypted
                return db
            }
        }

        fun migrateToEncrypted(context: Context) {
            val appContext = context.applicationContext
            val prefs = appContext.config
            if (prefs.nearbyDbEncryptedMigrated || !prefs.nearbyEncryptDb || !canUseSqlCipher()) {
                if (!canUseSqlCipher()) {
                    prefs.nearbyEncryptDb = false
                }
                return
            }
            synchronized(lock) {
                try {
                    invalidateInstanceUnlocked()
                    val plain = createDatabase(appContext, encrypted = false, destructive = false)
                    val peers = runBlocking { plain.nearbyDao().getPeers() }
                    val messages = runBlocking { plain.nearbyDao().getAllMessages() }
                    plain.close()
                    wipeDatabaseFiles(appContext)
                    val encryptedDb = createDatabase(appContext, encrypted = true, destructive = false)
                    runBlocking {
                        val dao = encryptedDb.nearbyDao()
                        peers.forEach { dao.upsertPeer(it) }
                        messages.forEach { dao.insertMessage(it) }
                    }
                    prefs.nearbyDbEncryptedMigrated = true
                    instance = encryptedDb
                    instanceEncrypted = true
                } catch (t: Throwable) {
                    android.util.Log.e("NearbyDatabase", "Encrypted migration failed", t)
                    invalidateInstanceUnlocked()
                    wipeDatabaseFiles(appContext)
                    prefs.nearbyEncryptDb = false
                    prefs.nearbyDbEncryptedMigrated = false
                }
            }
        }

        private fun openDatabase(context: Context, encrypted: Boolean): NearbyDatabase {
            return try {
                createDatabase(context, encrypted, destructive = false)
            } catch (first: Throwable) {
                android.util.Log.e("NearbyDatabase", "Open failed, resetting nearby store", first)
                invalidateInstanceUnlocked()
                wipeDatabaseFiles(context)
                context.config.nearbyEncryptDb = false
                context.config.nearbyDbEncryptedMigrated = false
                createDatabase(context, encrypted = false, destructive = true)
            }
        }

        private fun createDatabase(
            context: Context,
            encrypted: Boolean,
            destructive: Boolean,
        ): NearbyDatabase {
            val builder = Room.databaseBuilder(
                context.applicationContext,
                NearbyDatabase::class.java,
                "nearby.db",
            ).addMigrations(MIGRATION_1_2)
            if (destructive) {
                builder.fallbackToDestructiveMigration()
            }
            if (encrypted && canUseSqlCipher()) {
                val factory = SupportOpenHelperFactory(NearbyDatabasePassphrase.getBytes(context))
                builder.openHelperFactory(factory)
            }
            return builder.allowMainThreadQueries().build()
        }

        private fun canUseSqlCipher(): Boolean {
            return runCatching {
                ensureSqlCipherLoaded()
                true
            }.getOrElse {
                android.util.Log.e("NearbyDatabase", "SQLCipher unavailable", it)
                false
            }
        }

        private fun ensureSqlCipherLoaded() {
            if (!sqlCipherLoaded) {
                System.loadLibrary("sqlcipher")
                sqlCipherLoaded = true
            }
        }

        private fun invalidateInstanceUnlocked() {
            instance?.close()
            instance = null
            instanceEncrypted = null
        }

        private fun wipeDatabaseFiles(context: Context) {
            val dir = context.applicationContext.filesDir
            File(dir, "nearby.db").delete()
            File(dir, "nearby.db-shm").delete()
            File(dir, "nearby.db-wal").delete()
        }
    }
}
