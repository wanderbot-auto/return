package com.wander.returnapp.data.repository

import android.content.Context
import com.wander.returnapp.data.model.ChapterConfig
import com.wander.returnapp.data.model.LevelConfig
import org.json.JSONObject

object JsonLevelCatalog {
    fun load(context: Context): List<ChapterConfig> {
        val content = context.assets.open("levels.json").bufferedReader().use { it.readText() }
        val root = JSONObject(content)
        val chaptersJson = root.getJSONArray("chapters")
        var levelNumber = 0
        return buildList {
            for (chapterIndex in 0 until chaptersJson.length()) {
                val chapterJson = chaptersJson.getJSONObject(chapterIndex)
                val chapterId = chapterJson.getString("id")
                val chapterTitle = chapterJson.getString("title")
                val levelsJson = chapterJson.getJSONArray("levels")
                val levels = buildList {
                    for (levelIndex in 0 until levelsJson.length()) {
                        val levelJson = levelsJson.getJSONObject(levelIndex)
                        levelNumber += 1
                        add(
                            LevelConfig(
                                id = levelJson.getString("id"),
                                levelNumber = levelNumber,
                                chapterId = chapterId,
                                chapterTitle = chapterTitle,
                                indexInChapter = levelIndex + 1,
                                title = levelJson.getString("title"),
                                imageAsset = levelJson.getString("imageAsset"),
                                rows = levelJson.getInt("rows"),
                                cols = levelJson.getInt("cols"),
                                targetTimeSec = levelJson.getInt("targetTimeSec"),
                                graceTimeSec = levelJson.getInt("graceTimeSec"),
                                firstClearHintReward = levelJson.getInt("firstClearHintReward"),
                            ),
                        )
                    }
                }
                add(
                    ChapterConfig(
                        id = chapterId,
                        title = chapterTitle,
                        coverTheme = chapterJson.getString("coverTheme"),
                        levels = levels,
                    ),
                )
            }
        }
    }
}
