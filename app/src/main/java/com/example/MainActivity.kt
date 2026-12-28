package com.example

import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppScreen
import com.example.ui.GameViewModel
import com.example.ui.screens.ExtrasScreen
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.screens.TeamScreen
import com.example.ui.screens.TrainingScreen
import com.example.ui.screens.VenueSelectScreen
import com.example.ui.theme.AsphaltEspresso
import com.example.ui.theme.ChalkCream
import com.example.ui.theme.RondoYardTheme
import com.example.ui.theme.SunGold
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent {
            RondoYardTheme {
                RondoYardApp()
            }
        }
    }
}


@Composable
private fun RondoYardApp(
    vm: GameViewModel = viewModel(),
) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val screen by vm.currentScreen.collectAsStateWithLifecycle()
    val matchState by vm.matchState.collectAsStateWithLifecycle()
    val toast by vm.toastMessage.collectAsStateWithLifecycle()
    val activity = LocalActivity.current

    // Keep Home/menus portrait, rotate to sensorLandscape + fullscreen immersive mode during match
    LaunchedEffect(screen, activity) {
        val act = activity ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(act.window, act.window.decorView)
        if (screen == AppScreen.GAMEPLAY) {
            act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    LaunchedEffect(toast) {
        if (toast != null) {
            delay(2_200L)
            vm.clearToast()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Crossfade(
            targetState = screen,
            label = "screen_transition",
        ) { target ->
            when (target) {
                AppScreen.HOME -> HomeScreen(
                    profile = profile,
                    onPlayClicked = { vm.navigateTo(AppScreen.VENUE_SELECT) },
                    onLockedClicked = { vm.showToast("Four Posts unlocks in a future update!") },
                    onMenuClick = { vm.navigateTo(it) },
                    onSavePlayerName = { vm.updatePlayerName(it) },
                )

                AppScreen.VENUE_SELECT -> VenueSelectScreen(
                    selectedVenue = profile.selectedVenue,
                    coins = profile.coins,
                    onSelectVenue = { vm.selectVenue(it) },
                    onStartClicked = { vm.startMatch(profile.selectedVenue, trainingMode = false) },
                    onBack = { vm.navigateBack() },
                )

                AppScreen.GAMEPLAY -> GameplayScreen(
                    snapshot = matchState,
                    profile = profile,
                    onTickFrame = { vm.tickFrame(it) },
                    onJoystickChanged = { x, y -> vm.setJoystick(x, y) },
                    onPassTap = { vm.onPassTap() },
                    onDashTap = { vm.onDashTap() },
                    onPauseToggle = { vm.togglePause() },
                    onResume = { vm.resumeMatch() },
                    onPlayAgain = { vm.replayMatch() },
                    onExitHome = { vm.exitMatchToHome() },
                )

                AppScreen.TRAINING -> TrainingScreen(
                    profile = profile,
                    onStartDrill = { venue -> vm.startMatch(venue, trainingMode = true) },
                    onBack = { vm.navigateBack() },
                )

                AppScreen.TEAM -> TeamScreen(
                    profile = profile,
                    onBack = { vm.navigateBack() },
                )

                AppScreen.SHOP -> ShopScreen(
                    profile = profile,
                    onBuyOrEquip = { vm.buyOrEquipItem(it) },
                    onBack = { vm.navigateBack() },
                )

                AppScreen.EXTRAS -> ExtrasScreen(
                    profile = profile,
                    onToggleHaptics = { vm.setHapticsEnabled(it) },
                    onResetProgress = { vm.resetProgress() },
                    onBack = { vm.navigateBack() },
                )
            }
        }

        // Sleek floating toast pill
        AnimatedVisibility(
            visible = toast != null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 66.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(AsphaltEspresso.copy(alpha = 0.94f))
                    .border(1.2.dp, SunGold, RoundedCornerShape(50))
                    .padding(horizontal = 18.dp, vertical = 9.dp),
            ) {
                Text(
                    text = toast.orEmpty(),
                    style = MaterialTheme.typography.titleMedium.copy(color = ChalkCream),
                )
            }
        }
    }
}
