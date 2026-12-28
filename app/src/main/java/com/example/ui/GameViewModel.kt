package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GamePreferencesRepository
import com.example.game.RondoGameEngine
import com.example.model.AppScreen
import com.example.model.MatchSnapshot
import com.example.model.MatchStatus
import com.example.model.PlayerProfile
import com.example.model.ShopCategory
import com.example.model.ShopItem
import com.example.model.VenueType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = GamePreferencesRepository(application.applicationContext)
    private val engine = RondoGameEngine()

    val profile: StateFlow<PlayerProfile> = prefs.profileFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PlayerProfile(playerName = "Chipo", coins = 200),
    )

    private val _currentScreen = MutableStateFlow(AppScreen.HOME)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _matchState = MutableStateFlow(MatchSnapshot())
    val matchState: StateFlow<MatchSnapshot> = _matchState.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun navigateTo(screen: AppScreen) {
        _currentScreen.value = screen
    }

    fun navigateBack() {
        when (_currentScreen.value) {
            AppScreen.HOME -> Unit
            AppScreen.GAMEPLAY -> {
                _matchState.value = engine.setPaused(true)
            }
            else -> _currentScreen.value = AppScreen.HOME
        }
    }

    fun selectVenue(venue: VenueType) {
        viewModelScope.launch { prefs.setSelectedVenue(venue) }
    }

    fun startMatch(venue: VenueType = profile.value.selectedVenue, trainingMode: Boolean = false) {
        viewModelScope.launch { prefs.setSelectedVenue(venue) }
        _matchState.value = engine.startNewMatch(venue, trainingMode)
        _currentScreen.value = AppScreen.GAMEPLAY
    }

    fun replayMatch() {
        val current = _matchState.value
        _matchState.value = engine.startNewMatch(current.venue, current.isTrainingMode)
    }

    fun exitMatchToHome() {
        engine.setJoystick(0f, 0f)
        _currentScreen.value = AppScreen.HOME
    }

    fun togglePause() {
        _matchState.value = engine.togglePause()
    }

    fun resumeMatch() {
        _matchState.value = engine.setPaused(false)
    }

    fun setJoystick(x: Float, y: Float) {
        engine.setJoystick(x, y)
    }

    fun onPassTap() {
        engine.triggerPass()
    }

    fun onDashTap() {
        engine.triggerDash()
    }

    fun tickFrame(dtSeconds: Float) {
        val snapshot = engine.step(dtSeconds)
        _matchState.value = snapshot

        if (engine.hasUncommittedResult() && !snapshot.isTrainingMode) {
            engine.markResultCommitted()
            viewModelScope.launch {
                prefs.recordMatchResult(
                    won = snapshot.status == MatchStatus.WIN,
                    coinsEarned = snapshot.lastCoinsEarned,
                    passesCompleted = snapshot.bestStreakThisMatch,
                    bestStreak = snapshot.bestStreakThisMatch,
                )
            }
        }
    }

    fun updatePlayerName(name: String) {
        viewModelScope.launch {
            prefs.setPlayerName(name)
            showToast("Name updated!")
        }
    }

    fun buyOrEquipItem(item: ShopItem) {
        viewModelScope.launch {
            val isOwned = item.id in profile.value.ownedItemIds
            val ok = prefs.purchaseAndEquip(
                itemId = item.id,
                price = item.price,
                isKit = item.category == ShopCategory.KIT,
            )
            if (ok) {
                showToast(if (isOwned) "${item.name} equipped!" else "Unlocked & equipped ${item.name}!")
            } else {
                showToast("Need ${item.price - profile.value.coins} more coins")
            }
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setHapticsEnabled(enabled) }
    }

    fun resetProgress() {
        viewModelScope.launch {
            prefs.resetAll()
            showToast("Progress reset to 200 coins")
        }
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun clearToast() {
        _toastMessage.value = null
    }
}
