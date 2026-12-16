package com.example.data.local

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

@Entity(tableName = "offline_tracks")
data class OfflineTrackEntity(
    @PrimaryKey val trackId: Int,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Double,
    val bpm: Double?,
    val musicalKey: String?,
    val introEnd: Double?,
    val outroStart: Double?,
    val analyzed: Boolean,
    val loudness: Double?,
    val peakDb: Double?,
    val localAudioPath: String,
    val localPosterPath: String?,
    val lyricsJson: String?,
    val fileSizeBytes: Long,
    val savedAtMs: Long
)

@Dao
interface OfflineTrackDao {

    @Query("SELECT * FROM offline_tracks ORDER BY savedAtMs DESC")
    fun observeAll(): Flow<List<OfflineTrackEntity>>

    @Query("SELECT trackId FROM offline_tracks")
    fun observeOfflineIds(): Flow<List<Int>>

    @Query("SELECT * FROM offline_tracks WHERE trackId = :trackId LIMIT 1")
    suspend fun getById(trackId: Int): OfflineTrackEntity?

    @Query("SELECT * FROM offline_tracks ORDER BY savedAtMs DESC")
    suspend fun getAllNow(): List<OfflineTrackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: OfflineTrackEntity)

    @Query("DELETE FROM offline_tracks WHERE trackId = :trackId")
    suspend fun deleteById(trackId: Int)
}

@Entity(tableName = "app_cache")
data class AppCacheEntity(
    @PrimaryKey val cacheKey: String,
    val jsonPayload: String,
    val updatedAtMs: Long
)

@Dao
interface AppCacheDao {
    @Query("SELECT jsonPayload FROM app_cache WHERE cacheKey = :key LIMIT 1")
    suspend fun getCache(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCache(entity: AppCacheEntity)
}

@Database(entities = [OfflineTrackEntity::class, AppCacheEntity::class], version = 2, exportSchema = false)
abstract class PiFlixDatabase : RoomDatabase() {
    abstract fun offlineTrackDao(): OfflineTrackDao
    abstract fun appCacheDao(): AppCacheDao

    companion object {
        fun build(context: Context): PiFlixDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                PiFlixDatabase::class.java,
                "piflix_offline_music.db"
            )
            .fallbackToDestructiveMigration()
            .build()
    }
}
