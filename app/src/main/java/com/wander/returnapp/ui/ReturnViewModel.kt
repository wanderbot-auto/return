package com.wander.returnapp.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.wander.returnapp.data.model.CompleteLevelResult
import com.wander.returnapp.data.model.LevelConfig
import com.wander.returnapp.data.model.LevelSummary
import com.wander.returnapp.data.model.PlayerState
import com.wander.returnapp.data.model.PuzzleSeed
import com.wander.returnapp.data.repository.GameRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val hintCoins: Int = 10,
    val continueLevelId: String? = null,
    val continueLevelNumber: Int? = null,
    val nextLevelId: String? = null,
    val nextLevelNumber: Int? = null,
    val completedLevels: Int = 0,
    val totalLevels: Int = 0,
    val unlockedLevels: Int = 0,
    val totalStars: Int = 0,
)

class ReturnViewModel(
    private val repository: GameRepository,
) : ViewModel() {
    val playerState: StateFlow<PlayerState> = repository.observePlayerState().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PlayerState(),
    )

    val allLevels: StateFlow<List<LevelSummary>> = repository.observeAllLevels().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val homeState: StateFlow<HomeUiState> = combine(
        playerState,
        repository.observeContinueLevelId(),
        allLevels,
    ) { player, continueLevelId, levels ->
        val nextLevel = levels.firstOrNull { it.isUnlocked && !it.isCompleted }
        val continueLevel = levels.firstOrNull { it.levelId == continueLevelId }
        HomeUiState(
            hintCoins = player.hintCoins,
            continueLevelId = continueLevelId,
            continueLevelNumber = continueLevel?.levelNumber,
            nextLevelId = nextLevel?.levelId,
            nextLevelNumber = nextLevel?.levelNumber,
            completedLevels = levels.count(LevelSummary::isCompleted),
            totalLevels = levels.size,
            unlockedLevels = levels.count(LevelSummary::isUnlocked),
            totalStars = levels.sumOf(LevelSummary::bestStars),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    init {
        viewModelScope.launch {
            repository.initialize()
        }
    }

    fun observeLevels(chapterId: String): Flow<List<LevelSummary>> = repository.observeLevels(chapterId)

    suspend fun getPuzzleSeed(levelId: String): PuzzleSeed? = repository.getPuzzleSeed(levelId)

    suspend fun getLevel(levelId: String): LevelConfig? = repository.getLevel(levelId)

    suspend fun getNextLevelId(levelId: String): String? = repository.getNextLevelId(levelId)

    suspend fun consumeHintCoin(): Boolean = repository.consumeHintCoin()

    suspend fun saveActivePuzzle(levelId: String, tileOrder: List<Int>, elapsedSec: Int, hintUsedCount: Int) {
        repository.saveActivePuzzle(levelId, tileOrder, elapsedSec, hintUsedCount)
    }

    suspend fun clearActivePuzzle(levelId: String) {
        repository.clearActivePuzzle(levelId)
    }

    suspend fun completeLevel(levelId: String, elapsedSec: Int, hintUsedCount: Int): CompleteLevelResult {
        return repository.completeLevel(levelId, elapsedSec, hintUsedCount)
    }

    fun setTutorialCompleted(completed: Boolean) {
        viewModelScope.launch { repository.setTutorialCompleted(completed) }
    }

    fun setMusicEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setMusicEnabled(enabled) }
    }

    fun setSfxEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setSfxEnabled(enabled) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setVibrationEnabled(enabled) }
    }

    fun resetProgress() {
        viewModelScope.launch { repository.resetProgress() }
    }

    class Factory(
        private val repository: GameRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ReturnViewModel(repository) as T
        }
    }
}
