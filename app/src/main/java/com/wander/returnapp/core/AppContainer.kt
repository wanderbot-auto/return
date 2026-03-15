package com.wander.returnapp.core

import android.content.Context
import androidx.room.Room
import com.wander.returnapp.data.local.GameDatabase
import com.wander.returnapp.data.repository.DefaultGameRepository
import com.wander.returnapp.data.repository.GameRepository
import com.wander.returnapp.data.repository.JsonLevelCatalog
import com.wander.returnapp.data.store.PlayerPreferencesRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database: GameDatabase by lazy {
        Room.databaseBuilder(
            appContext,
            GameDatabase::class.java,
            "return-game.db",
        ).build()
    }

    val repository: GameRepository by lazy {
        DefaultGameRepository(
            database = database,
            progressDao = database.levelProgressDao(),
            activePuzzleDao = database.activePuzzleDao(),
            preferencesRepository = PlayerPreferencesRepository(appContext),
            chapters = JsonLevelCatalog.load(appContext),
        )
    }
}
