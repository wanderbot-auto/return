package com.wander.returnapp.data.model

data class ChapterConfig(
    val id: String,
    val title: String,
    val coverTheme: String,
    val levels: List<LevelConfig>,
)

data class LevelConfig(
    val id: String,
    val levelNumber: Int,
    val chapterId: String,
    val chapterTitle: String,
    val indexInChapter: Int,
    val title: String,
    val imageAsset: String,
    val rows: Int,
    val cols: Int,
    val targetTimeSec: Int,
    val graceTimeSec: Int,
    val firstClearHintReward: Int,
)

data class ChapterSummary(
    val chapterId: String,
    val title: String,
    val coverTheme: String,
    val isUnlocked: Boolean,
    val completedCount: Int,
    val totalCount: Int,
    val earnedStars: Int,
)

data class LevelSummary(
    val levelId: String,
    val levelNumber: Int,
    val title: String,
    val chapterTitle: String,
    val coverTheme: String,
    val imageAsset: String,
    val indexInChapter: Int,
    val rows: Int,
    val cols: Int,
    val isUnlocked: Boolean,
    val isCompleted: Boolean,
    val bestStars: Int,
    val bestTimeSec: Int?,
)

data class PlayerState(
    val hintCoins: Int = 10,
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val lastPlayedLevelId: String? = null,
    val tutorialCompleted: Boolean = false,
)

data class ActivePuzzleState(
    val levelId: String,
    val tileOrder: List<Int>,
    val elapsedSec: Int,
    val hintUsedCount: Int,
    val updatedAt: Long,
)

data class PuzzleSeed(
    val level: LevelConfig,
    val activeState: ActivePuzzleState?,
)

data class CompleteLevelResult(
    val stars: Int,
    val firstClearReward: Int,
    val nextLevelId: String?,
)
