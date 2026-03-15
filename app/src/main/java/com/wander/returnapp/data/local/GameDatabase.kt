package com.wander.returnapp.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "level_progress")
data class LevelProgressEntity(
    @PrimaryKey val levelId: String,
    val chapterId: String,
    val isUnlocked: Boolean,
    val isCompleted: Boolean,
    val bestStars: Int,
    val bestTimeSec: Int?,
    val firstClearedAt: Long?,
    val rewardClaimed: Boolean,
)

@Entity(tableName = "active_puzzle")
data class ActivePuzzleEntity(
    @PrimaryKey val levelId: String,
    val tileOrderJson: String,
    val elapsedSec: Int,
    val hintUsedCount: Int,
    val updatedAt: Long,
)

@Dao
interface LevelProgressDao {
    @Query("SELECT * FROM level_progress")
    fun observeAll(): Flow<List<LevelProgressEntity>>

    @Query("SELECT * FROM level_progress")
    suspend fun getAll(): List<LevelProgressEntity>

    @Query("SELECT * FROM level_progress WHERE levelId = :levelId")
    suspend fun getById(levelId: String): LevelProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<LevelProgressEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LevelProgressEntity)

    @Query("DELETE FROM level_progress")
    suspend fun clear()
}

@Dao
interface ActivePuzzleDao {
    @Query("SELECT * FROM active_puzzle ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ActivePuzzleEntity>>

    @Query("SELECT * FROM active_puzzle WHERE levelId = :levelId")
    suspend fun getById(levelId: String): ActivePuzzleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ActivePuzzleEntity)

    @Query("DELETE FROM active_puzzle WHERE levelId = :levelId")
    suspend fun deleteById(levelId: String)

    @Query("DELETE FROM active_puzzle")
    suspend fun clear()
}

@Database(
    entities = [LevelProgressEntity::class, ActivePuzzleEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class GameDatabase : RoomDatabase() {
    abstract fun levelProgressDao(): LevelProgressDao
    abstract fun activePuzzleDao(): ActivePuzzleDao
}
