package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "passwords")
data class PasswordEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String, // Encrypted (ivBase64:encryptedBase64)
    val username: String, // Encrypted
    val password: String, // Encrypted
    val notes: String, // Encrypted
    val category: String, // Plain text
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "scanned_messages")
data class ScannedMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val originalText: String,
    val riskLevel: String, // HIGH, MEDIUM, LOW, SAFE
    val category: String, // Phishing, Spam, Scam, Safe
    val summary: String,
    val actionAdvice: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "master_config")
data class MasterConfig(
    @PrimaryKey val id: Int = 0,
    val pinHash: String,
    val pinSalt: String
)

@Dao
interface SecurityDao {
    // Password entries
    @Query("SELECT * FROM passwords ORDER BY timestamp DESC")
    fun getAllPasswords(): Flow<List<PasswordEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPassword(entry: PasswordEntry)

    @Delete
    suspend fun deletePassword(entry: PasswordEntry)

    // Scanned messages
    @Query("SELECT * FROM scanned_messages ORDER BY timestamp DESC")
    fun getAllScannedMessages(): Flow<List<ScannedMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScannedMessage(message: ScannedMessage)

    @Query("DELETE FROM scanned_messages WHERE id = :id")
    suspend fun deleteScannedMessageById(id: Int)

    // Master Config
    @Query("SELECT * FROM master_config WHERE id = 0")
    suspend fun getMasterConfig(): MasterConfig?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMasterConfig(config: MasterConfig)
}

@Database(entities = [PasswordEntry::class, ScannedMessage::class, MasterConfig::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun securityDao(): SecurityDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "secure_shield_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
