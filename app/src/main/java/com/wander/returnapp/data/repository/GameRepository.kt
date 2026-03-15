package com.wander.returnapp.data.repository

import androidx.room.withTransaction
import com.wander.returnapp.data.local.ActivePuzzleDao
import com.wander.returnapp.data.local.ActivePuzzleEntity
import com.wander.returnapp.data.local.GameDatabase
import com.wander.returnapp.data.local.LevelProgressDao
import com.wander.returnapp.data.local.LevelProgressEntity
import com.wander.returnapp.data.model.ActivePuzzleState
import com.wander.returnapp.data.model.ChapterConfig
import com.wander.returnapp.data.model.ChapterSummary
import com.wander.returnapp.data.model.CompleteLevelResult
import com.wander.returnapp.data.model.LevelConfig
import com.wander.returnapp.data.model.LevelSummary
import com.wander.returnapp.data.model.PlayerState
import com.wander.returnapp.data.model.PuzzleSeed
import com.wander.returnapp.data.store.PlayerPreferencesRepository
import com.wander.returnapp.domain.GamePolicies
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import kotlin.math.max

interface GameRepository {
    val chapters: List<ChapterConfig>
    fun observePlayerState(): Flow<PlayerState>
    fun observeChapterSummaries(): Flow<List<ChapterSummary>>
    fun observeAllLevels(): Flow<List<LevelSummary>>
    fun observeLevels(chapterId: String): Flow<List<LevelSummary>>
    fun observeContinueLevelId(): Flow<String?>
    suspend fun initialize()
    suspend fun getPuzzleSeed(levelId: String): PuzzleSeed?
    suspend fun getLevel(levelId: String): LevelConfig?
    suspend fun getNextLevelId(levelId: String): String?
    suspend fun saveActivePuzzle(levelId: String, tileOrder: List<Int>, elapsedSec: Int, hintUsedCount: Int)
    suspend fun clearActivePuzzle(levelId: String)
    suspend fun consumeHintCoin(): Boolean
    suspend fun completeLevel(levelId: String, elapsedSec: Int, hintUsedCount: Int): CompleteLevelResult
    suspend fun setTutorialCompleted(completed: Boolean)
    suspend fun setMusicEnabled(enabled: Boolean)
    suspend fun setSfxEnabled(enabled: Boolean)
    suspend fun setVibrationEnabled(enabled: Boolean)
    suspend fun resetProgress()
}

class DefaultGameRepository(
    private val database: GameDatabase,
    private val progressDao: LevelProgressDao,
    private val activePuzzleDao: ActivePuzzleDao,
    private val preferencesRepository: PlayerPreferencesRepository,
    chapters: List<ChapterConfig>,
) : GameRepository {
    override val chapters: List<ChapterConfig> = chapters
    private val orderedLevels = chapters.flatMap { it.levels }
    private val levelMap = orderedLevels.associateBy { it.id }
    private val chapterMap = chapters.associateBy { it.id }

    override fun observePlayerState(): Flow<PlayerState> = preferencesRepository.playerState

    override fun observeChapterSummaries(): Flow<List<ChapterSummary>> {
        return progressDao.observeAll().map { progressList ->
            val progressMap = progressList.associateBy(LevelProgressEntity::levelId)
            val completedIds = progressList.filter(LevelProgressEntity::isCompleted).mapTo(mutableSetOf()) { it.levelId }
            val unlockedIds = GamePolicies.unlockedLevelIds(orderedLevels, completedIds)
            chapters.mapIndexed { index, chapter ->
                val chapterLevels = chapter.levels.mapNotNull { progressMap[it.id] }
                ChapterSummary(
                    chapterId = chapter.id,
                    title = chapter.title,
                    coverTheme = chapter.coverTheme,
                    isUnlocked = chapter.levels.any { it.id in unlockedIds },
                    completedCount = chapterLevels.count(LevelProgressEntity::isCompleted),
                    totalCount = chapter.levels.size,
                    earnedStars = chapterLevels.sumOf(LevelProgressEntity::bestStars),
                )
            }
        }
    }

    override fun observeAllLevels(): Flow<List<LevelSummary>> {
        return progressDao.observeAll().map { progressList ->
            val progressMap = progressList.associateBy(LevelProgressEntity::levelId)
            orderedLevels.map { level ->
                val progress = progressMap[level.id]
                val chapter = chapterMap.getValue(level.chapterId)
                LevelSummary(
                    levelId = level.id,
                    levelNumber = level.levelNumber,
                    title = level.title,
                    chapterTitle = level.chapterTitle,
                    coverTheme = chapter.coverTheme,
                    imageAsset = level.imageAsset,
                    indexInChapter = level.indexInChapter,
                    rows = level.rows,
                    cols = level.cols,
                    isUnlocked = progress?.isUnlocked ?: false,
                    isCompleted = progress?.isCompleted ?: false,
                    bestStars = progress?.bestStars ?: 0,
                    bestTimeSec = progress?.bestTimeSec,
                )
            }
        }
    }

    override fun observeLevels(chapterId: String): Flow<List<LevelSummary>> {
        return observeAllLevels().map { levels -> levels.filter { levelMap[it.levelId]?.chapterId == chapterId } }
    }

    override fun observeContinueLevelId(): Flow<String?> {
        return combine(preferencesRepository.playerState, activePuzzleDao.observeAll()) { playerState, activePuzzles ->
            when {
                playerState.lastPlayedLevelId != null && activePuzzles.any { it.levelId == playerState.lastPlayedLevelId } ->
                    playerState.lastPlayedLevelId
                else -> activePuzzles.firstOrNull()?.levelId
            }
        }
    }

    override suspend fun initialize() {
        preferencesRepository.ensureInitialized()
        val currentProgress = progressDao.getAll().associateBy(LevelProgressEntity::levelId)
        val completedIds = currentProgress.values.filter(LevelProgressEntity::isCompleted).mapTo(mutableSetOf()) { it.levelId }
        val unlockedIds = GamePolicies.unlockedLevelIds(orderedLevels, completedIds)
        val seeded = orderedLevels.map { level ->
            val existing = currentProgress[level.id]
            (existing ?: LevelProgressEntity(
                levelId = level.id,
                chapterId = level.chapterId,
                isUnlocked = false,
                isCompleted = false,
                bestStars = 0,
                bestTimeSec = null,
                firstClearedAt = null,
                rewardClaimed = false,
            )).copy(
                isUnlocked = level.id in unlockedIds || existing?.isCompleted == true,
                chapterId = level.chapterId,
            )
        }
        progressDao.upsertAll(seeded)
    }

    override suspend fun getPuzzleSeed(levelId: String): PuzzleSeed? {
        val level = levelMap[levelId] ?: return null
        val active = activePuzzleDao.getById(levelId)?.toModel()
        preferencesRepository.setLastPlayedLevel(levelId)
        return PuzzleSeed(level = level, activeState = active)
    }

    override suspend fun getLevel(levelId: String): LevelConfig? = levelMap[levelId]

    override suspend fun getNextLevelId(levelId: String): String? {
        val currentIndex = orderedLevels.indexOfFirst { it.id == levelId }
        if (currentIndex == -1) return null
        return orderedLevels.getOrNull(currentIndex + 1)?.id
    }

    override suspend fun saveActivePuzzle(
        levelId: String,
        tileOrder: List<Int>,
        elapsedSec: Int,
        hintUsedCount: Int,
    ) {
        activePuzzleDao.upsert(
            ActivePuzzleEntity(
                levelId = levelId,
                tileOrderJson = JSONArray(tileOrder).toString(),
                elapsedSec = elapsedSec,
                hintUsedCount = hintUsedCount,
                updatedAt = System.currentTimeMillis(),
            ),
        )
        preferencesRepository.setLastPlayedLevel(levelId)
    }

    override suspend fun clearActivePuzzle(levelId: String) {
        activePuzzleDao.deleteById(levelId)
    }

    override suspend fun consumeHintCoin(): Boolean {
        return preferencesRepository.tryConsumeHintCoin()
    }

    override suspend fun completeLevel(levelId: String, elapsedSec: Int, hintUsedCount: Int): CompleteLevelResult {
        val level = levelMap[levelId] ?: error("Unknown level: $levelId")
        val stars = GamePolicies.calculateStars(
            elapsedSec = elapsedSec,
            hintUsedCount = hintUsedCount,
            targetTimeSec = level.targetTimeSec,
            graceTimeSec = level.graceTimeSec,
        )
        var reward = 0
        database.withTransaction {
            val existing = progressDao.getById(levelId) ?: error("Missing progress for $levelId")
            val isFirstClear = !existing.isCompleted
            if (isFirstClear && !existing.rewardClaimed) {
                reward = level.firstClearHintReward
            }
            progressDao.upsert(
                existing.copy(
                    isCompleted = true,
                    isUnlocked = true,
                    bestStars = max(existing.bestStars, stars),
                    bestTimeSec = existing.bestTimeSec?.let { minOf(it, elapsedSec) } ?: elapsedSec,
                    firstClearedAt = existing.firstClearedAt ?: System.currentTimeMillis(),
                    rewardClaimed = existing.rewardClaimed || isFirstClear,
                ),
            )
            activePuzzleDao.deleteById(levelId)
            unlockNextLevel(levelId)
        }
        if (reward > 0) {
            preferencesRepository.addHintCoins(reward)
        }
        preferencesRepository.setLastPlayedLevel(levelId)
        if (level.id == chapters.first().levels.first().id) {
            preferencesRepository.setTutorialCompleted(true)
        }
        return CompleteLevelResult(
            stars = stars,
            firstClearReward = reward,
            nextLevelId = getNextLevelId(levelId),
        )
    }

    override suspend fun setTutorialCompleted(completed: Boolean) {
        preferencesRepository.setTutorialCompleted(completed)
    }

    override suspend fun setMusicEnabled(enabled: Boolean) {
        preferencesRepository.setMusicEnabled(enabled)
    }

    override suspend fun setSfxEnabled(enabled: Boolean) {
        preferencesRepository.setSfxEnabled(enabled)
    }

    override suspend fun setVibrationEnabled(enabled: Boolean) {
        preferencesRepository.setVibrationEnabled(enabled)
    }

    override suspend fun resetProgress() {
        database.withTransaction {
            activePuzzleDao.clear()
            progressDao.clear()
        }
        preferencesRepository.reset()
        initialize()
    }

    private suspend fun unlockNextLevel(levelId: String) {
        val nextLevelId = getNextLevelId(levelId) ?: return
        val next = progressDao.getById(nextLevelId) ?: return
        if (!next.isUnlocked) {
            progressDao.upsert(next.copy(isUnlocked = true))
        }
    }

    private fun ActivePuzzleEntity.toModel(): ActivePuzzleState {
        val array = JSONArray(tileOrderJson)
        val tileOrder = buildList {
            for (index in 0 until array.length()) {
                add(array.getInt(index))
            }
        }
        return ActivePuzzleState(
            levelId = levelId,
            tileOrder = tileOrder,
            elapsedSec = elapsedSec,
            hintUsedCount = hintUsedCount,
            updatedAt = updatedAt,
        )
    }
}
