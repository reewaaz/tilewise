package com.reewaaz.tilewise.ui

import android.app.Activity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.core.view.WindowCompat
import com.reewaaz.tilewise.audio.LocalSounds
import com.reewaaz.tilewise.audio.SoundEffects

@Composable
fun TilewiseApp(state: TilewiseState) {
    val darkTheme = resolveDarkTheme(state.themeMode)
    val context = LocalContext.current
    val sounds = remember { SoundEffects(context.applicationContext) }
    DisposableEffect(Unit) {
        onDispose { sounds.release() }
    }
    TilewiseTheme(darkTheme = darkTheme) {
        CompositionLocalProvider(LocalSounds provides sounds) {
            val colors = LocalTileColors.current
            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val window = (view.context as? Activity)?.window ?: return@SideEffect
                    WindowCompat.getInsetsController(window, view).apply {
                        isAppearanceLightStatusBars = !darkTheme
                        isAppearanceLightNavigationBars = !darkTheme
                    }
                }
            }

            val overlayOpen = state.showHowTo || state.showGameSwitcher || state.currentController.resultSheetVisible
            Box(modifier = Modifier.fillMaxSize().background(colors.backgroundBottom)) {
                AnimatedContent(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (overlayOpen) Modifier.clearAndSetSemantics {} else Modifier),
                    targetState = state.screen,
                    transitionSpec = {
                        val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                        (fadeIn(tween(220)) + slideInHorizontally(tween(260)) { width -> (width / 10) * direction }) togetherWith
                            (fadeOut(tween(130)) + slideOutHorizontally(tween(200)) { width -> (-width / 14) * direction })
                    },
                    label = "screen-transition",
                ) { screen ->
                    when (screen) {
                        AppScreen.GAME -> GameScreen(state = state, controller = state.currentController)
                        AppScreen.MINIGAME -> {
                            val controller = state.currentMiniController
                            when (controller) {
                                is HiveController -> HiveScreen(state = state, controller = controller)
                                is ScrambleController -> ScrambleScreen(state = state, controller = controller)
                                is LadderController -> LadderScreen(state = state, controller = controller)
                                is GroupsController -> GroupsScreen(state = state, controller = controller)
                                is SwapController -> SwapScreen(state = state, controller = controller)
                                else -> GameScreen(state = state, controller = state.currentController)
                            }
                        }
                        AppScreen.DAILY -> DailyScreen(state = state)
                        AppScreen.INSIGHTS -> InsightsScreen(state = state)
                        AppScreen.SETTINGS -> SettingsScreen(state = state)
                    }
                }

                if (state.showGameSwitcher) {
                    GameSwitcherOverlay(state = state)
                }

                if (state.showHowTo) {
                    HowToPlayOverlay(onDismiss = { state.dismissHowTo() })
                }

                val controller = state.currentController
                if (controller.resultSheetVisible) {
                    ResultOverlay(
                        state = state,
                        controller = controller,
                        onDismiss = { controller.dismissResultSheet() },
                    )
                }
            }
        }
    }
}
