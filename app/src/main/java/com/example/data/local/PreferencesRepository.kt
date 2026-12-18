package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.taskKingDataStore: DataStore<Preferences> by preferencesDataStore(name = "task_king_prefs")

class PreferencesRepository(private val context: Context) {
    private val onboardingDoneKey = booleanPreferencesKey("onboarding_done")
    private val compactTaskCardsKey = booleanPreferencesKey("compact_task_cards")

    val onboardingCompleted: Flow<Boolean> = context.taskKingDataStore.data.map { prefs ->
        prefs[onboardingDoneKey] ?: false
    }

    val compactTaskCards: Flow<Boolean> = context.taskKingDataStore.data.map { prefs ->
        prefs[compactTaskCardsKey] ?: false
    }

    suspend fun setOnboardingCompleted(done: Boolean) {
        context.taskKingDataStore.edit { prefs ->
            prefs[onboardingDoneKey] = done
        }
    }

    suspend fun setCompactTaskCards(compact: Boolean) {
        context.taskKingDataStore.edit { prefs ->
            prefs[compactTaskCardsKey] = compact
        }
    }
}
