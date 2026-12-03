package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "transfer_records")
data class TransferRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val transferId: Long,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Int,
    val sha256: String,
    val channel: String,          // OPTICAL QR, ACOUSTIC FSK, VIRTUAL LAB
    val direction: String,        // SENT, RECEIVED, LAB_BENCHMARK
    val chunkSize: Int,
    val totalChunks: Int,
    val generationSize: Int,
    val packetsProcessed: Int,
    val overheadPercent: Float,
    val throughputBytesPerSec: Float,
    val encrypted: Boolean,
    val verifiedSha256: Boolean,
    val durationMs: Long,
    val payloadPreviewText: String,
    val payloadHexSnippet: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface TransferRecordDao {
    @Query("SELECT * FROM transfer_records ORDER BY timestamp DESC")
    fun observeAllRecords(): Flow<List<TransferRecordEntity>>

    @Query("SELECT COUNT(*) FROM transfer_records")
    suspend fun getRecordCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: TransferRecordEntity): Long

    @Query("DELETE FROM transfer_records WHERE id = :id")
    suspend fun deleteRecordById(id: Long)

    @Query("DELETE FROM transfer_records")
    suspend fun deleteAllRecords()
}

@Database(
    entities = [TransferRecordEntity::class],
    version = 1,
    exportSchema = false
)
abstract class LumenDatabase : RoomDatabase() {
    abstract fun transferRecordDao(): TransferRecordDao

    companion object {
        @Volatile
        private var INSTANCE: LumenDatabase? = null

        fun getInstance(context: Context): LumenDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LumenDatabase::class.java,
                    "lumen_forensic_ledger.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class TransferHistoryRepository(private val dao: TransferRecordDao) {
    val allRecords: Flow<List<TransferRecordEntity>> = dao.observeAllRecords()

    suspend fun getCount(): Int = dao.getRecordCount()

    suspend fun saveRecord(record: TransferRecordEntity): Long = dao.insertRecord(record)

    suspend fun deleteById(id: Long) = dao.deleteRecordById(id)

    suspend fun clearAll() = dao.deleteAllRecords()
}
