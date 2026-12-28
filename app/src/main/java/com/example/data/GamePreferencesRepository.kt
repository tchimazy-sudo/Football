package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.PlayerProfile
import com.example.model.VenueType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.rondoDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "rondo_yard_prefs"
)

class GamePreferencesRepository(private val context: Context) {

    private object Keys {
        val PLAYER_NAME = stringPreferencesKey("player_name")
        val COINS = intPreferencesKey("coins")
        val SELECTED_VENUE = stringPreferencesKey("selected_venue")
        val WINS = intPreferencesKey("wins")
        val BEST_STREAK = intPreferencesKey("best_streak")
        val TOTAL_PASSES = intPreferencesKey("total_passes")
        val OWNED_ITEMS = stringSetPreferencesKey("owned_items")
        val EQUIPPED_KIT = stringPreferencesKey("equipped_kit")
        val EQUIPPED_BALL = stringPreferencesKey("equipped_ball")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
    }

    val profileFlow: Flow<PlayerProfile> = context.rondoDataStore.data.map { prefs ->
        val venueId = prefs[Keys.SELECTED_VENUE] ?: VenueType.BEHIND_THE_HOUSE.id
        val venue = VenueType.entries.firstOrNull { it.id == venueId } ?: VenueType.BEHIND_THE_HOUSE
        val owned = prefs[Keys.OWNED_ITEMS] ?: setOf("kit_royal_blue", "ball_classic")
        PlayerProfile(
            playerName = prefs[Keys.PLAYER_NAME]?.takeIf { it.isNotBlank() } ?: "Chipo",
            coins = prefs[Keys.COINS] ?: 200,
            selectedVenue = venue,
            wins = prefs[Keys.WINS] ?: 0,
            bestStreak = prefs[Keys.BEST_STREAK] ?: 0,
            totalPasses = prefs[Keys.TOTAL_PASSES] ?: 0,
            ownedItemIds = owned + setOf("kit_royal_blue", "ball_classic"),
            equippedKitId = prefs[Keys.EQUIPPED_KIT] ?: "kit_royal_blue",
            equippedBallId = prefs[Keys.EQUIPPED_BALL] ?: "ball_classic",
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
        )
    }

    suspend fun setPlayerName(name: String) {
        val clean = name.trim().take(16).ifBlank { "Chipo" }
        context.rondoDataStore.edit { it[Keys.PLAYER_NAME] = clean }
    }

    suspend fun setSelectedVenue(venue: VenueType) {
        context.rondoDataStore.edit { it[Keys.SELECTED_VENUE] = venue.id }
    }

    suspend fun recordMatchResult(
        won: Boolean,
        coinsEarned: Int,
        passesCompleted: Int,
        bestStreak: Int,
    ) {
        context.rondoDataStore.edit { prefs ->
            prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 200) + coinsEarned
            prefs[Keys.TOTAL_PASSES] = (prefs[Keys.TOTAL_PASSES] ?: 0) + passesCompleted
            if (won) {
                prefs[Keys.WINS] = (prefs[Keys.WINS] ?: 0) + 1
            }
            val prevBest = prefs[Keys.BEST_STREAK] ?: 0
            if (bestStreak > prevBest) {
                prefs[Keys.BEST_STREAK] = bestStreak
            }
        }
    }

    suspend fun purchaseAndEquip(itemId: String, price: Int, isKit: Boolean): Boolean {
        var success = false
        context.rondoDataStore.edit { prefs ->
            val currentCoins = prefs[Keys.COINS] ?: 200
            val owned = (prefs[Keys.OWNED_ITEMS] ?: setOf("kit_royal_blue", "ball_classic")).toMutableSet()
            if (itemId in owned) {
                if (isKit) prefs[Keys.EQUIPPED_KIT] = itemId else prefs[Keys.EQUIPPED_BALL] = itemId
                success = true
            } else if (currentCoins >= price) {
                prefs[Keys.COINS] = currentCoins - price
                owned.add(itemId)
                prefs[Keys.OWNED_ITEMS] = owned
                if (isKit) prefs[Keys.EQUIPPED_KIT] = itemId else prefs[Keys.EQUIPPED_BALL] = itemId
                success = true
            }
        }
        return success
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.rondoDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun resetAll() {
        context.rondoDataStore.edit { it.clear() }
    }
}
