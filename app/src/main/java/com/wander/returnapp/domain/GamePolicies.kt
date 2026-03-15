package com.wander.returnapp.domain

import com.wander.returnapp.data.model.LevelConfig
import kotlin.random.Random

object GamePolicies {
    const val InitialHintCoins = 10

    fun calculateStars(
        elapsedSec: Int,
        hintUsedCount: Int,
        targetTimeSec: Int,
        graceTimeSec: Int,
    ): Int {
        return when {
            hintUsedCount == 0 && elapsedSec <= targetTimeSec -> 3
            hintUsedCount <= 1 && elapsedSec <= graceTimeSec -> 2
            else -> 1
        }
    }

    fun unlockedLevelIds(
        levelsInOrder: List<LevelConfig>,
        completedLevelIds: Set<String>,
    ): Set<String> {
        if (levelsInOrder.isEmpty()) return emptySet()
        val unlocked = mutableSetOf(levelsInOrder.first().id)
        levelsInOrder.forEachIndexed { index, level ->
            if (level.id in completedLevelIds) {
                unlocked += level.id
                levelsInOrder.getOrNull(index + 1)?.let { unlocked += it.id }
            }
        }
        return unlocked
    }

    fun createShuffledOrder(tileCount: Int, seed: Long): List<Int> {
        val random = Random(seed)
        val order = (0 until tileCount).toMutableList()
        do {
            order.shuffle(random)
        } while (order.withIndex().all { (index, tileId) -> index == tileId })
        return order.toList()
    }

    fun isSolved(tileOrder: List<Int>): Boolean {
        return tileOrder.withIndex().all { (index, tileId) -> index == tileId }
    }
}
