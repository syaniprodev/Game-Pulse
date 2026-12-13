package com.gamepulse.ui

import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import com.gamepulse.MainActivity
import com.gamepulse.domain.model.Game
import com.gamepulse.domain.model.GameMechanics
import com.gamepulse.domain.model.ProviderStatusCatalog
import com.gamepulse.domain.model.ResourceType
import com.gamepulse.domain.model.VillageType
import com.gamepulse.ui.components.AmbientBackground
import com.gamepulse.ui.components.AppHeader
import com.gamepulse.ui.components.HoYoLabSyncDependencies
import com.gamepulse.ui.components.MorphingPillNavigation
import com.gamepulse.ui.components.WuwaSyncDependencies
import com.gamepulse.ui.model.GameAccent
import com.gamepulse.ui.model.GlassMode
import com.gamepulse.ui.model.ThemeMode
import com.gamepulse.ui.model.accentFor
import com.gamepulse.ui.model.defaultAccents
import com.gamepulse.ui.screens.ClashScreen
import com.gamepulse.ui.screens.HomeScreen
import com.gamepulse.ui.screens.ResourceDetailScreen
import com.gamepulse.ui.screens.SettingsScreen
import com.gamepulse.ui.theme.DayBackground
import com.gamepulse.ui.theme.NightBackground
import com.gamepulse.ui.theme.gamePulseColorScheme
import com.gamepulse.ui.theme.gamePulseTextColors
import com.gamepulse.ui.util.rememberReducedMotion
import com.gamepulse.ui.util.toComposeColor
import com.gamepulse.ui.util.toHex

private fun tabForGame(gameName: String?): AppTab = when (gameName) {
    Game.GENSHIN.name -> AppTab.GENSHIN
    Game.WUTHERING_WAVES.name -> AppTab.WUWA
    Game.CLASH_OF_CLANS.name -> AppTab.CLASH
    else -> AppTab.HOME
}

@Composable
fun rememberGamePulseViewModel(): GamePulseViewModel {
    val context = LocalContext.current
    return remember(context) {
        val activity = checkNotNull(context as? ComponentActivity) {
            "GamePulseApp requires a ComponentActivity host."
        }
        ViewModelProvider(activity)[GamePulseViewModel::class.java]
    }
}

@Composable
fun GamePulseApp() {
    val context = LocalContext.current
    val viewModel = rememberGamePulseViewModel()
    val saved by viewModel.settings.collectAsState()
    val snapshots by viewModel.snapshots.collectAsState()
    val upgradeTimers by viewModel.upgradeTimers.collectAsState()

    val launchTab = remember(context) {
        tabForGame((context as? ComponentActivity)?.intent?.getStringExtra(MainActivity.EXTRA_GAME))
    }
    var selectedTabName by rememberSaveable { mutableStateOf(launchTab.name) }
    var clashVillageName by rememberSaveable { mutableStateOf(VillageType.HOME_VILLAGE.name) }

    val glassMode = GlassMode.entries.find { it.name == saved.glassMode } ?: GlassMode.BALANCE
    val themeMode = ThemeMode.entries.find { it.name == saved.themeMode } ?: ThemeMode.DARK
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val accentMap = remember(saved.accents) {
        defaultAccents.mapValues { (game, default) ->
            saved.accents[game]?.let { custom ->
                GameAccent(
                    custom.primary.toComposeColor() ?: default.primary,
                    custom.secondary.toComposeColor() ?: default.secondary
                )
            } ?: default
        }
    }
    val selectedTab = AppTab.entries.find { it.name == selectedTabName } ?: AppTab.HOME
    val clashVillage =
        VillageType.entries.find { it.name == clashVillageName } ?: VillageType.HOME_VILLAGE
    val reducedMotion = rememberReducedMotion()
    val hoYoLab = remember(viewModel.hoYoLabStore, viewModel.hoYoLabProvider) {
        HoYoLabSyncDependencies(viewModel.hoYoLabStore, viewModel.hoYoLabProvider)
    }
    val wuwa = remember(viewModel.wuwaStore, viewModel.wuwaProvider) {
        WuwaSyncDependencies(viewModel.wuwaStore, viewModel.wuwaProvider)
    }

    MaterialTheme(colorScheme = gamePulseColorScheme(darkTheme)) {
        val colors = gamePulseTextColors(darkTheme)
        Box(
            Modifier
                .fillMaxSize()
                .background(if (darkTheme) NightBackground else DayBackground)
        ) {
            AmbientBackground(darkTheme = darkTheme, mode = glassMode)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 96.dp)
            ) {
                AppHeader(textColor = colors.text, subColor = colors.sub)
                Spacer(Modifier.height(14.dp))
                AnimatedContent(
                    targetState = selectedTab,
                    label = "main-tab-transition",
                    transitionSpec = {
                        if (reducedMotion) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            fadeIn(animationSpec = tween(220)) togetherWith
                                fadeOut(animationSpec = tween(90))
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { tab ->
                    when (tab) {
                        AppTab.HOME -> HomeScreen(
                            glassMode = glassMode,
                            accents = accentMap,
                            textColor = colors.text,
                            subColor = colors.sub
                        ) { selectedTabName = it.name }
                        AppTab.GENSHIN -> ResourceDetailScreen(
                            config = GameMechanics.GenshinResin,
                            snapshot = snapshots.firstOrNull {
                                it.game == Game.GENSHIN && it.resourceType == ResourceType.ORIGINAL_RESIN
                            },
                            title = "Genshin Impact",
                            subtitle = "Original Resin",
                            rate = "+1 Resin setiap 8 menit",
                            providers = ProviderStatusCatalog.forGame(Game.GENSHIN),
                            accent = accentMap.accentFor("Genshin"),
                            glassMode = glassMode,
                            textColor = colors.text,
                            subColor = colors.sub,
                            onSaveValue = { value ->
                                viewModel.saveResourceValue(GameMechanics.GenshinResin, value)
                            },
                            onSaveScreenshotValue = { value ->
                                viewModel.saveScreenshotValue(GameMechanics.GenshinResin, value)
                            },
                            hoYoLab = hoYoLab,
                            ocrEngine = viewModel.ocrEngine
                        )
                        AppTab.WUWA -> ResourceDetailScreen(
                            config = GameMechanics.WuwaWaveplate,
                            snapshot = snapshots.firstOrNull {
                                it.game == Game.WUTHERING_WAVES && it.resourceType == ResourceType.WAVEPLATE
                            },
                            title = "Wuthering Waves",
                            subtitle = "Waveplate",
                            rate = "+1 Waveplate setiap 6 menit",
                            extra = "Waveplate Crystal dari launcher belum disimpan: cap dan mekanismenya belum terverifikasi.",
                            providers = ProviderStatusCatalog.forGame(Game.WUTHERING_WAVES),
                            accent = accentMap.accentFor("WuWa"),
                            glassMode = glassMode,
                            textColor = colors.text,
                            subColor = colors.sub,
                            wuwa = wuwa,
                            onSaveValue = { value ->
                                viewModel.saveResourceValue(GameMechanics.WuwaWaveplate, value)
                            },
                            onSaveScreenshotValue = { value ->
                                viewModel.saveScreenshotValue(GameMechanics.WuwaWaveplate, value)
                            },
                            ocrEngine = viewModel.ocrEngine
                        )
                        AppTab.CLASH -> ClashScreen(
                            village = clashVillage,
                            onVillageChange = { clashVillageName = it.name },
                            timers = upgradeTimers,
                            onSaveTimer = viewModel::saveTimer,
                            onDeleteTimer = viewModel::deleteTimer,
                            onReplaceImported = viewModel::replaceImportedTimers,
                            onCorrectTimer = viewModel::correctTimer,
                            accent = accentMap.accentFor("Clash"),
                            glassMode = glassMode,
                            textColor = colors.text,
                            subColor = colors.sub
                        )
                        AppTab.SETTINGS -> SettingsScreen(
                            glassMode = glassMode,
                            onGlassMode = viewModel::setGlassMode,
                            themeMode = themeMode,
                            onThemeMode = viewModel::setThemeMode,
                            accents = accentMap,
                            onAccentChange = { game, value ->
                                viewModel.setAccent(
                                    game,
                                    value.primary.toHex(),
                                    value.secondary.toHex()
                                )
                            },
                            onExportBackup = viewModel::exportBackup,
                            onRestoreBackup = viewModel::restoreBackup,
                            textColor = colors.text,
                            subColor = colors.sub
                        )
                    }
                }
            }
            MorphingPillNavigation(
                selected = selectedTab,
                darkTheme = darkTheme,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        bottom = WindowInsets.navigationBars.asPaddingValues()
                            .calculateBottomPadding() + 12.dp
                    )
            ) { selectedTabName = it.name }
        }
    }
}
