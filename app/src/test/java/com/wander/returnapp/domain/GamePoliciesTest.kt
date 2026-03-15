package com.wander.returnapp.domain

import com.wander.returnapp.data.model.LevelConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GamePoliciesTest {
    @Test
    fun calculateStars_returnsThreeStars_whenWithinTargetAndNoHint() {
        val stars = GamePolicies.calculateStars(
            elapsedSec = 58,
            hintUsedCount = 0,
            targetTimeSec = 60,
            graceTimeSec = 90,
        )

        assertEquals(3, stars)
    }

    @Test
    fun calculateStars_returnsTwoStars_whenOneHintUsedWithinGrace() {
        val stars = GamePolicies.calculateStars(
            elapsedSec = 88,
            hintUsedCount = 1,
            targetTimeSec = 60,
            graceTimeSec = 90,
        )

        assertEquals(2, stars)
    }

    @Test
    fun calculateStars_returnsOneStar_whenHintsExceeded() {
        val stars = GamePolicies.calculateStars(
            elapsedSec = 30,
            hintUsedCount = 2,
            targetTimeSec = 60,
            graceTimeSec = 90,
        )

        assertEquals(1, stars)
    }

    @Test
    fun unlockedLevelIds_unlocksOnlyNextSequentialLevel() {
        val levels = listOf(
            level(id = "l1", levelNumber = 1, chapterId = "chapter_1"),
            level(id = "l2", levelNumber = 2, chapterId = "chapter_1"),
            level(id = "l3", levelNumber = 3, chapterId = "chapter_2"),
        )

        assertEquals(setOf("l1"), GamePolicies.unlockedLevelIds(levels, emptySet()))
        assertEquals(setOf("l1", "l2"), GamePolicies.unlockedLevelIds(levels, setOf("l1")))
        assertEquals(setOf("l1", "l2", "l3"), GamePolicies.unlockedLevelIds(levels, setOf("l1", "l2")))
    }

    @Test
    fun createShuffledOrder_neverReturnsSolvedOrder() {
        val order = GamePolicies.createShuffledOrder(tileCount = 9, seed = 7L)

        assertEquals(9, order.size)
        assertFalse(GamePolicies.isSolved(order))
    }

    private fun level(id: String, levelNumber: Int, chapterId: String): LevelConfig {
        return LevelConfig(
            id = id,
            levelNumber = levelNumber,
            chapterId = chapterId,
            chapterTitle = "章节",
            indexInChapter = 1,
            title = id,
            imageAsset = "asset",
            rows = 3,
            cols = 3,
            targetTimeSec = 60,
            graceTimeSec = 90,
            firstClearHintReward = 2,
        )
    }
}
