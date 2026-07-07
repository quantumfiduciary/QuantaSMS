package org.quanta.messages.nearby.db

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query

@Entity(tableName = "nearby_messages")
data class NearbyMessageEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "peer_fingerprint") val peerFingerprint: String,
    @ColumnInfo(name = "peer_alias") val peerAlias: String,
    @ColumnInfo(name = "body") val body: String?,
    @ColumnInfo(name = "file_path") val filePath: String?,
    @ColumnInfo(name = "file_name") val fileName: String?,
    @ColumnInfo(name = "mime_type") val mimeType: String?,
    @ColumnInfo(name = "is_incoming") val isIncoming: Boolean,
    @ColumnInfo(name = "timestamp") val timestamp: Long,
)

@Entity(tableName = "nearby_peers")
data class NearbyPeerEntity(
    @PrimaryKey val fingerprint: String,
    @ColumnInfo(name = "alias") val alias: String,
    @ColumnInfo(name = "last_message") val lastMessage: String?,
    @ColumnInfo(name = "last_timestamp") val lastTimestamp: Long,
    @ColumnInfo(name = "unread_count") val unreadCount: Int = 0,
)

@Dao
interface NearbyDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: NearbyMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPeer(peer: NearbyPeerEntity)

    @Query("SELECT * FROM nearby_messages WHERE peer_fingerprint = :fingerprint ORDER BY timestamp ASC")
    suspend fun getMessages(fingerprint: String): List<NearbyMessageEntity>

    @Query("SELECT * FROM nearby_peers ORDER BY last_timestamp DESC")
    suspend fun getPeers(): List<NearbyPeerEntity>

    @Query("SELECT * FROM nearby_peers WHERE fingerprint = :fingerprint LIMIT 1")
    suspend fun getPeer(fingerprint: String): NearbyPeerEntity?

    @Query("UPDATE nearby_peers SET unread_count = 0 WHERE fingerprint = :fingerprint")
    suspend fun clearUnread(fingerprint: String)

    @Query("SELECT * FROM nearby_peers WHERE unread_count > 0 ORDER BY last_timestamp DESC")
    suspend fun getPeersWithUnread(): List<NearbyPeerEntity>

    @Query("SELECT * FROM nearby_messages ORDER BY timestamp ASC")
    suspend fun getAllMessages(): List<NearbyMessageEntity>
}
