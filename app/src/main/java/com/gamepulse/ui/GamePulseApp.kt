package com.gamepulse.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.gamepulse.core.notification.ReminderScheduler
import com.gamepulse.core.security.KeystoreSecretCodec
import com.gamepulse.core.time.Clock
import com.gamepulse.core.time.formatDuration
import com.gamepulse.core.validation.ManualEntryError
import com.gamepulse.core.validation.ManualEntryResult
import com.gamepulse.core.validation.ManualEntryValidator
import com.gamepulse.data.GAME_NAMES
import com.gamepulse.data.SavedSettings
import com.gamepulse.data.SettingsRepository
import com.gamepulse.data.backup.BackupRepository
import com.gamepulse.data.backup.BackupRestoreResult
import com.gamepulse.data.importer.COC_EXPORT_SOURCE_ID
import com.gamepulse.data.importer.CocDataCatalog
import com.gamepulse.data.importer.CocExportParser
import com.gamepulse.data.importer.CocExportPreview
import com.gamepulse.data.importer.CocImportError
import com.gamepulse.data.importer.CocParseResult
import com.gamepulse.data.importer.incompatibleCategory
import com.gamepulse.data.importer.suggestedVillage
import com.gamepulse.data.importer.toUpgradeTimers
import com.gamepulse.data.local.GamePulseDatabaseProvider
import com.gamepulse.data.provider.ManualResourceProvider
import com.gamepulse.data.remote.hoyolab.HoYoLabClient
import com.gamepulse.data.remote.hoyolab.HoYoLabCredentialStore
import com.gamepulse.data.remote.hoyolab.HoYoLabCredentials
import com.gamepulse.data.remote.hoyolab.HoYoLabError
import com.gamepulse.data.remote.hoyolab.HoYoLabResourceProvider
import com.gamepulse.data.remote.hoyolab.HoYoLabResult
import com.gamepulse.data.remote.hoyolab.HoYoLabServer
import com.gamepulse.data.remote.hoyolab.HttpUrlConnectionTransport
import com.gamepulse.data.repository.RoomResourceRepository
import com.gamepulse.data.repository.RoomUpgradeTimerRepository
import com.gamepulse.domain.model.Game
import com.gamepulse.domain.model.GameMechanics
import com.gamepulse.domain.model.ProviderAvailability
import com.gamepulse.domain.model.ProviderClassification
import com.gamepulse.domain.model.ProviderStatus
import com.gamepulse.domain.model.ProviderStatusCatalog
import com.gamepulse.domain.model.ResourceConfig
import com.gamepulse.domain.model.ResourceSnapshot
import com.gamepulse.domain.model.ResourceType
import com.gamepulse.domain.model.TimerConfidence
import com.gamepulse.domain.model.UpgradeCategory
import com.gamepulse.domain.model.UpgradeTimer
import com.gamepulse.domain.model.VillageType
import com.gamepulse.domain.model.requiredVillage
import com.gamepulse.domain.regeneration.RegenerationCalculator
import com.gamepulse.domain.reminder.ReminderPlanner
import com.gamepulse.domain.sync.SourceFreshness
import com.gamepulse.domain.timer.UpgradeTimerEngine
import com.gamepulse.domain.timer.UpgradeTimerState
import com.gamepulse.ui.theme.GamePulseType
import com.gamepulse.ui.theme.LiveAmber
import com.gamepulse.ui.theme.gamePulseColorScheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class AppTab(val label: String) {
    HOME("Home"),
    GENSHIN("Genshin"),
    WUWA("WuWa"),
    CLASH("Clash"),
    SETTINGS("Settings")
}

private enum class ThemeMode(val label: String) {
    SYSTEM("System"), LIGHT("Light"), DARK("Dark")
}

private enum class GlassMode(val title: String, val subtitle: String) {
    MINIMAL("Minimal", "Permukaan hampir solid, tanpa ambient"),
    BALANCE("Balance", "Transparansi dan glow tipis"),
    FULL("Full", "Transparansi lebih kuat, glow lebih dalam")
}

private data class GameAccent(val primary: Color, val secondary: Color)

private val defaultAccents = mapOf(
    "Genshin" to GameAccent(Color(0xFFE8B65C), Color(0xFFD88C42)),
    "WuWa" to GameAccent(Color(0xFF4FD0C3), Color(0xFF568BEF)),
    "Clash" to GameAccent(Color(0xFF77CB72), Color(0xFFE9B44E))
)

@Composable
fun GamePulseApp() {
    val context = LocalContext.current
    val repository = remember(context) { SettingsRepository(context) }
    val database = remember(context) { GamePulseDatabaseProvider.get(context) }
    val resourceRepository = remember(database) { RoomResourceRepository(database.resourceSnapshotDao()) }
    val manualProvider = remember(resourceRepository) { ManualResourceProvider(resourceRepository) }
    val hoYoLabStore = remember(context) { HoYoLabCredentialStore(context, KeystoreSecretCodec()) }
    val hoYoLabProvider = remember(resourceRepository) {
        HoYoLabResourceProvider(HoYoLabClient(HttpUrlConnectionTransport()), resourceRepository)
    }
    val hoYoLabDependencies = remember(hoYoLabStore, hoYoLabProvider) {
        HoYoLabDependencies(hoYoLabStore, hoYoLabProvider)
    }
    val timerRepository = remember(database) { RoomUpgradeTimerRepository(database.upgradeTimerDao()) }
    val backupRepository = remember(context, database, repository) { BackupRepository(context, database, repository) }
    val snapshotsFlow = remember(resourceRepository) { resourceRepository.observeAll() }
    val timersFlow = remember(timerRepository) { timerRepository.observeAll() }
    val snapshots by snapshotsFlow.collectAsState(initial = emptyList())
    val upgradeTimers by timersFlow.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val reminderScheduler = remember(context) { ReminderScheduler(context) }
    LaunchedEffect(reminderScheduler, snapshotsFlow, timersFlow) {
        combine(snapshotsFlow, timersFlow) { resourceSnapshots, upgradeTimersList ->
            resourceSnapshots to upgradeTimersList
        }.collect { (resourceSnapshots, upgradeTimersList) ->
            withContext(Dispatchers.IO) {
                reminderScheduler.reschedule(
                    ReminderPlanner.plan(resourceSnapshots, upgradeTimersList, Instant.now())
                )
            }
        }
    }
    val saved by repository.settings.collectAsState(initial = SavedSettings())
    var selectedTabName by rememberSaveable { mutableStateOf(AppTab.HOME.name) }
    val glassMode = GlassMode.entries.find { it.name == saved.glassMode } ?: GlassMode.BALANCE
    val themeMode = ThemeMode.entries.find { it.name == saved.themeMode } ?: ThemeMode.DARK
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    var clashVillage by rememberSaveable { mutableStateOf("Home Village") }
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
    val selectedTab = AppTab.valueOf(selectedTabName)

    MaterialTheme(colorScheme = gamePulseColorScheme(darkTheme)) {
        val textColor = MaterialTheme.colorScheme.onBackground
        val subColor = MaterialTheme.colorScheme.onSurfaceVariant
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            GradientBackdrop(darkTheme = darkTheme, mode = glassMode)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 96.dp)
            ) {
                AppHeader(textColor = textColor, subColor = subColor)
                Spacer(Modifier.height(16.dp))
                AnimatedContent(
                    targetState = selectedTab,
                    label = "main-tab-transition",
                    modifier = Modifier.weight(1f)
                ) { tab ->
                    when (tab) {
                        AppTab.HOME -> HomeScreen(glassMode, accentMap, textColor, subColor) {
                            selectedTabName = it.name
                        }
                        AppTab.GENSHIN -> ResourceDetailScreen(
                            config = GameMechanics.GenshinResin,
                            snapshot = snapshots.firstOrNull {
                                it.game == Game.GENSHIN && it.resourceType == ResourceType.ORIGINAL_RESIN
                            },
                            title = "Genshin Impact",
                            subtitle = "Original Resin",
                            rate = "+1 Resin setiap 8 menit",
                            providers = ProviderStatusCatalog.forGame(Game.GENSHIN),
                            accent = accentMap.getValue("Genshin"),
                            glassMode = glassMode,
                            textColor = textColor,
                            subColor = subColor,
                            onSaveValue = { value ->
                                manualProvider.save(GameMechanics.GenshinResin, value)
                            },
                            hoYoLab = hoYoLabDependencies
                        )
                        AppTab.WUWA -> ResourceDetailScreen(
                            config = GameMechanics.WuwaWaveplate,
                            snapshot = snapshots.firstOrNull {
                                it.game == Game.WUTHERING_WAVES && it.resourceType == ResourceType.WAVEPLATE
                            },
                            title = "Wuthering Waves",
                            subtitle = "Waveplate",
                            rate = "+1 Waveplate setiap 6 menit",
                            extra = "Waveplate Crystal dipantau terpisah setelah data storage tersedia.",
                            providers = ProviderStatusCatalog.forGame(Game.WUTHERING_WAVES),
                            accent = accentMap.getValue("WuWa"),
                            glassMode = glassMode,
                            textColor = textColor,
                            subColor = subColor,
                            onSaveValue = { value ->
                                manualProvider.save(GameMechanics.WuwaWaveplate, value)
                            }
                        )
                        AppTab.CLASH -> ClashScreen(
                            village = clashVillage,
                            onVillageChange = { clashVillage = it },
                            timers = upgradeTimers,
                            onSaveTimer = { timerRepository.save(it) },
                            onDeleteTimer = { timerRepository.delete(it) },
                            onReplaceImported = { timers -> timerRepository.replaceBySource(COC_EXPORT_SOURCE_ID, timers) },
                            onCorrectTimer = { id, finishAt, updatedAt ->
                                timerRepository.updateFinishAt(id, finishAt, updatedAt)
                            },
                            accent = accentMap.getValue("Clash"),
                            glassMode = glassMode,
                            textColor = textColor,
                            subColor = subColor
                        )
                        AppTab.SETTINGS -> SettingsScreen(
                            glassMode = glassMode,
                            onGlassMode = { scope.launch { repository.setGlassMode(it.name) } },
                            themeMode = themeMode,
                            onThemeMode = { scope.launch { repository.setThemeMode(it.name) } },
                            accents = accentMap,
                            onAccentChange = { game, value ->
                                scope.launch { repository.setAccent(game, value.primary.toHex(), value.secondary.toHex()) }
                            },
                            onExportBackup = { uri -> backupRepository.export(uri) },
                            onRestoreBackup = { uri -> backupRepository.restore(uri) },
                            textColor = textColor,
                            subColor = subColor
                        )
                    }
                }
            }
            MorphingPillNavigation(
                selected = selectedTab,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 12.dp)
            ) { selectedTabName = it.name }
        }
    }
}

@Composable
private fun GradientBackdrop(darkTheme: Boolean, mode: GlassMode) {
    val strength = when (mode) {
        GlassMode.MINIMAL -> 0f
        GlassMode.BALANCE -> 0.05f
        GlassMode.FULL -> 0.09f
    }
    if (strength == 0f) return
    val shade = if (darkTheme) Color.Black else Color(0xFF1B1F27)
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, shade.copy(alpha = strength))
                )
            )
    )
}

@Composable
private fun AppHeader(textColor: Color, subColor: Color) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("GamePulse", color = textColor, style = GamePulseType.title)
            Text("Resin, Waveplate, dan timer upgrade", color = subColor, style = GamePulseType.caption)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(LiveAmber))
            Spacer(Modifier.width(6.dp))
            Text("Lokal", color = subColor, style = GamePulseType.meta)
        }
    }
}

@Composable
private fun MorphingPillNavigation(
    selected: AppTab,
    modifier: Modifier = Modifier,
    onSelect: (AppTab) -> Unit
) {
    val surface = MaterialTheme.colorScheme.surface
    val outline = MaterialTheme.colorScheme.outline
    Surface(
        modifier = modifier,
        color = surface.copy(alpha = 0.94f),
        shape = CircleShape,
        border = androidx.compose.foundation.BorderStroke(1.dp, outline)
    ) {
        Row(
            Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { tab ->
                val active = selected == tab
                val width by animateDpAsState(
                    targetValue = if (active) 108.dp else 52.dp,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                    label = "nav-width-${tab.name}"
                )
                Row(
                    modifier = Modifier
                        .width(width)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(if (active) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                        .border(
                            1.dp,
                            if (active) outline else Color.Transparent,
                            CircleShape
                        )
                        .selectable(selected = active, role = Role.Tab, onClick = { onSelect(tab) })
                        .semantics { contentDescription = tab.label }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    TabIcon(
                        tab = tab,
                        tint = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clearAndSetSemantics { }
                    )
                    if (active) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            tab.label,
                            modifier = Modifier.clearAndSetSemantics { },
                            color = MaterialTheme.colorScheme.onSurface,
                            style = GamePulseType.label,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIcon(tab: AppTab, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(18.dp)) {
        val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val w = size.width
        val h = size.height
        val path = Path()
        when (tab) {
            AppTab.HOME -> {
                path.moveTo(w * 0.18f, h * 0.52f)
                path.lineTo(w * 0.5f, h * 0.22f)
                path.lineTo(w * 0.82f, h * 0.52f)
                path.lineTo(w * 0.82f, h * 0.82f)
                path.lineTo(w * 0.58f, h * 0.82f)
                path.lineTo(w * 0.58f, h * 0.62f)
                path.lineTo(w * 0.42f, h * 0.62f)
                path.lineTo(w * 0.42f, h * 0.82f)
                path.lineTo(w * 0.18f, h * 0.82f)
                path.close()
            }
            AppTab.GENSHIN -> {
                val cx = w / 2f
                val cy = h / 2f
                path.moveTo(cx, h * 0.12f)
                path.quadraticBezierTo(cx + w * 0.06f, cy - h * 0.06f, w * 0.88f, cy)
                path.quadraticBezierTo(cx + w * 0.06f, cy + h * 0.06f, cx, h * 0.88f)
                path.quadraticBezierTo(cx - w * 0.06f, cy + h * 0.06f, w * 0.12f, cy)
                path.quadraticBezierTo(cx - w * 0.06f, cy - h * 0.06f, cx, h * 0.12f)
                path.close()
            }
            AppTab.WUWA -> {
                path.moveTo(w * 0.12f, h * 0.38f)
                path.quadraticBezierTo(w * 0.31f, h * 0.14f, w * 0.5f, h * 0.38f)
                path.quadraticBezierTo(w * 0.69f, h * 0.62f, w * 0.88f, h * 0.38f)
                path.moveTo(w * 0.12f, h * 0.64f)
                path.quadraticBezierTo(w * 0.31f, h * 0.4f, w * 0.5f, h * 0.64f)
                path.quadraticBezierTo(w * 0.69f, h * 0.88f, w * 0.88f, h * 0.64f)
            }
            AppTab.CLASH -> {
                path.moveTo(w * 0.5f, h * 0.14f)
                path.lineTo(w * 0.82f, h * 0.28f)
                path.lineTo(w * 0.82f, h * 0.52f)
                path.quadraticBezierTo(w * 0.82f, h * 0.78f, w * 0.5f, h * 0.88f)
                path.quadraticBezierTo(w * 0.18f, h * 0.78f, w * 0.18f, h * 0.52f)
                path.lineTo(w * 0.18f, h * 0.28f)
                path.close()
            }
            AppTab.SETTINGS -> {
                path.moveTo(w * 0.14f, h * 0.3f)
                path.lineTo(w * 0.86f, h * 0.3f)
                path.moveTo(w * 0.14f, h * 0.5f)
                path.lineTo(w * 0.86f, h * 0.5f)
                path.moveTo(w * 0.14f, h * 0.7f)
                path.lineTo(w * 0.86f, h * 0.7f)
            }
        }
        drawPath(path, color = tint, style = stroke)
        if (tab == AppTab.SETTINGS) {
            drawCircle(tint, radius = 2.dp.toPx(), center = Offset(w * 0.62f, h * 0.3f))
            drawCircle(tint, radius = 2.dp.toPx(), center = Offset(w * 0.38f, h * 0.5f))
            drawCircle(tint, radius = 2.dp.toPx(), center = Offset(w * 0.56f, h * 0.7f))
        }
    }
}

@Composable
private fun HomeScreen(
    glassMode: GlassMode,
    accents: Map<String, GameAccent>,
    textColor: Color,
    subColor: Color,
    onNavigate: (AppTab) -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column {
                Text("Ringkasan", color = textColor, style = GamePulseType.title)
                Text("Resource dan timer tiga game", color = subColor, style = GamePulseType.caption)
            }
        }
        item {
            ResourceCard(
                title = "Genshin Impact",
                subtitle = "Original Resin",
                current = 145,
                maximum = 200,
                fullIn = "07:20:00",
                accent = accents.getValue("Genshin"),
                glassMode = glassMode,
                textColor = textColor,
                subColor = subColor,
                onClick = { onNavigate(AppTab.GENSHIN) }
            )
        }
        item {
            ResourceCard(
                title = "Wuthering Waves",
                subtitle = "Waveplate",
                current = 180,
                maximum = 240,
                fullIn = "06:00:00",
                accent = accents.getValue("WuWa"),
                glassMode = glassMode,
                textColor = textColor,
                subColor = subColor,
                footer = "Waveplate Crystal belum disambungkan",
                onClick = { onNavigate(AppTab.WUWA) }
            )
        }
        item {
            GlassCard(glassMode, accents.getValue("Clash"), Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Clash of Clans", color = textColor, style = GamePulseType.headline)
                        Text("Upgrade Home Village dan Builder Base", color = subColor, style = GamePulseType.caption)
                    }
                    DemoBadge()
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SmallMetric("3", "Aktif", textColor, Modifier.weight(1f))
                    SmallMetric("2", "Tersedia", textColor, Modifier.weight(1f))
                    SmallMetric("05:32", "Selesai berikut", textColor, Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = { onNavigate(AppTab.CLASH) }) { Text("Buka monitor Clash") }
            }
        }
        item {
            Text(
                "Data contoh. Sinkronisasi API, import, dan timer langsung belum tersambung.",
                color = subColor,
                style = GamePulseType.label
            )
        }
    }
}

@Composable
private fun ResourceCard(
    title: String,
    subtitle: String,
    current: Int,
    maximum: Int,
    fullIn: String,
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color,
    footer: String = "",
    onClick: () -> Unit
) {
    GlassCard(glassMode, accent, Modifier.fillMaxWidth().clickable(role = Role.Button) { onClick() }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(accent.primary))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = textColor, style = GamePulseType.headline)
                Text(subtitle, color = subColor, style = GamePulseType.caption)
            }
            DemoBadge()
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ResourceRing(current.toFloat() / maximum, current.toString(), "/ $maximum", accent, textColor)
            Spacer(Modifier.width(20.dp))
            Column(Modifier.weight(1f)) {
                Text(fullIn, color = textColor, style = GamePulseType.readoutLarge)
                Text("penuh dalam", color = subColor, style = GamePulseType.label)
                Spacer(Modifier.height(8.dp))
                Text("${maximum - current} sisa", color = subColor, style = GamePulseType.body)
            }
        }
        if (footer.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(footer, color = subColor, style = GamePulseType.label)
        }
    }
}

@Composable
private fun ResourceDetailScreen(
    config: ResourceConfig,
    snapshot: ResourceSnapshot?,
    title: String,
    subtitle: String,
    rate: String,
    providers: List<ProviderStatus>,
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color,
    extra: String = "",
    hoYoLab: HoYoLabDependencies? = null,
    onSaveValue: suspend (Int) -> Result<Unit>
) {
    val now = rememberNowTicker()
    val state = snapshot?.let { RegenerationCalculator(Clock { now }).stateAt(it, now) }
    val effectiveStatus = snapshot?.let { SourceFreshness.effectiveStatus(it, now) }
    val scope = rememberCoroutineScope()
    var valueText by rememberSaveable(config.game.name, config.resourceType.name) { mutableStateOf("") }
    var inputError by remember { mutableStateOf<ManualEntryError?>(null) }
    var saveMessage by remember { mutableStateOf<String?>(null) }
    val errorText = inputError?.toMessage()

    LazyColumn(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item {
            Column {
                Text(title, color = textColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Resource monitor", color = subColor, fontSize = 12.sp)
            }
        }
        item {
            GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    if (snapshot == null) {
                        StatusBadge("Belum ada data", subColor)
                    } else {
                        StatusBadge(effectiveStatus?.name ?: snapshot.syncStatus.name, accent.primary)
                    }
                }
                Spacer(Modifier.height(8.dp))
                ResourceRing(
                    progress = state?.progress ?: 0f,
                    value = state?.currentValue?.toString() ?: "–",
                    suffix = "/ ${config.maximum}",
                    accent = accent,
                    textColor = textColor,
                    size = 150.dp,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Spacer(Modifier.height(12.dp))
                Text(subtitle, color = textColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(rate, color = subColor, fontSize = 12.sp)
                Spacer(Modifier.height(14.dp))
                Text(
                    state?.let { formatDuration(it.secondsToFull) } ?: "--:--:--",
                    color = accent.primary,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Light
                )
                Text("Estimated time until full", color = subColor, fontSize = 11.sp)
                if (snapshot != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Sumber: ${snapshot.sourceId} · diamati ${formatTimestamp(snapshot.observedAt)} · umur data ${formatDuration(SourceFreshness.age(snapshot, now).seconds)}",
                        color = subColor,
                        fontSize = 10.sp
                    )
                    Text(
                        "Nilai dihitung dari timestamp absolut, bukan counter yang dikurangi.",
                        color = subColor,
                        fontSize = 10.sp
                    )
                } else {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Belum ada data tersimpan. Masukkan nilai manual di bawah.",
                        color = subColor,
                        fontSize = 11.sp
                    )
                }
                if (extra.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(extra, color = subColor, fontSize = 11.sp)
                }
                Spacer(Modifier.height(12.dp))
                Text("Status provider", color = textColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                providers.forEach { provider ->
                    Spacer(Modifier.height(7.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            provider.displayName,
                            color = textColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        StatusBadge(
                            provider.availability.toLabel(),
                            if (provider.availability == ProviderAvailability.AVAILABLE) accent.primary else subColor
                        )
                    }
                    Text(
                        "${provider.classification.toLabel()} · ${provider.detail}",
                        color = subColor,
                        fontSize = 10.sp
                    )
                }
            }
        }
        hoYoLab?.let { dependencies ->
            item {
                HoYoLabSyncCard(
                    store = dependencies.store,
                    provider = dependencies.provider,
                    accent = accent,
                    glassMode = glassMode,
                    textColor = textColor,
                    subColor = subColor
                )
            }
        }
        item {
            GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
                Text("Manual input", color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(
                    "Data disimpan lokal dan bertahan setelah aplikasi ditutup.",
                    color = subColor,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = valueText,
                    onValueChange = {
                        valueText = it.filter(Char::isDigit).take(4)
                        inputError = null
                        saveMessage = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Current $subtitle (0–${config.maximum})") },
                    singleLine = true,
                    isError = errorText != null,
                    supportingText = if (errorText == null) null else {
                        { Text(errorText) }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Tersimpan otomatis setelah ditekan Simpan.",
                        color = subColor,
                        fontSize = 10.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            when (val parsed = ManualEntryValidator.resourceValue(valueText, config.maximum)) {
                                is ManualEntryResult.Invalid -> inputError = parsed.error
                                is ManualEntryResult.Valid -> scope.launch {
                                    val result = onSaveValue(parsed.value)
                                    saveMessage = result.fold(
                                        onSuccess = { "Nilai tersimpan." },
                                        onFailure = { it.message ?: "Gagal menyimpan nilai." }
                                    )
                                    if (result.isSuccess) valueText = ""
                                }
                            }
                        },
                        enabled = valueText.isNotBlank()
                    ) { Text("Simpan") }
                }
                saveMessage?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, color = subColor, fontSize = 11.sp)
                }
            }
        }
        item {
            GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
                Text("Notification thresholds", color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("80% · 90% · 100%", color = subColor, fontSize = 12.sp)
                Text(
                    "Pengingat dijadwalkan dari data tersimpan. Atur izin notifikasi dan alarm presisi di Settings.",
                    color = subColor,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun ClashScreen(
    village: String,
    onVillageChange: (String) -> Unit,
    timers: List<UpgradeTimer>,
    onSaveTimer: suspend (UpgradeTimer) -> Result<Long>,
    onDeleteTimer: suspend (Long) -> Result<Unit>,
    onReplaceImported: suspend (List<UpgradeTimer>) -> Result<Unit>,
    onCorrectTimer: suspend (Long, Instant, Instant) -> Result<Unit>,
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color
) {
    val now = rememberNowTicker()
    val engine = UpgradeTimerEngine(Clock { now })
    val villageType = if (village == "Home Village") VillageType.HOME_VILLAGE else VillageType.BUILDER_BASE
    val categories = remember(villageType) {
        if (villageType == VillageType.HOME_VILLAGE) {
            listOf(UpgradeCategory.BUILDER, UpgradeCategory.LABORATORY, UpgradeCategory.PET_HOUSE)
        } else {
            listOf(UpgradeCategory.MASTER_BUILDER, UpgradeCategory.STAR_LABORATORY)
        }
    }
    var selectedCategory by rememberSaveable(village) { mutableStateOf(categories.first().name) }
    var itemName by rememberSaveable(village) { mutableStateOf("") }
    var minutesText by rememberSaveable(village) { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }
    var formMessage by remember { mutableStateOf<String?>(null) }
    var correctingTimer by remember { mutableStateOf<UpgradeTimer?>(null) }
    val scope = rememberCoroutineScope()
    val villageTimers = timers.filter { it.villageType == villageType }.sortedBy { it.finishAt }

    correctingTimer?.let { timer ->
        TimerCorrectionDialog(
            timer = timer,
            onDismiss = { correctingTimer = null },
            onSave = { minutes ->
                val now = Instant.now()
                onCorrectTimer(timer.id, now.plusSeconds(minutes * 60L), now)
            }
        )
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item {
            Column {
                Text("Clash of Clans", color = textColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Upgrade progress monitor", color = subColor, fontSize = 12.sp)
            }
        }
        item {
            GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Home Village", "Builder Base").forEach { option ->
                        val active = village == option
                        Box(
                            Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .background(if (active) accent.primary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.045f))
                                .border(1.dp, if (active) accent.primary.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.08f), CircleShape)
                                .selectable(selected = active, role = Role.RadioButton, onClick = { onVillageChange(option) }),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(option, color = textColor, fontSize = 11.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("$village · active upgrades", color = textColor, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                StatusBadge("${villageTimers.size} timer", accent.primary)
            }
        }
        if (villageTimers.isEmpty()) {
            item {
                GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
                    Text("Belum ada timer tersimpan.", color = textColor, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text(
                        "Tambahkan upgrade manual di bawah. Timer dihitung dari finishAt absolut.",
                        color = subColor,
                        fontSize = 11.sp
                    )
                }
            }
        }
        items(villageTimers, key = { it.id }) { timer ->
            UpgradeTimerCard(
                timer = timer,
                state = engine.stateAt(timer, now),
                accent = accent,
                glassMode = glassMode,
                textColor = textColor,
                subColor = subColor,
                onCorrect = { correctingTimer = timer },
                onDelete = {
                    scope.launch {
                        val result = onDeleteTimer(timer.id)
                        if (result.isFailure) {
                            formError = result.exceptionOrNull()?.message ?: "Gagal menghapus timer."
                        }
                    }
                }
            )
        }
        item {
            GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
                Text("Manual timer", color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(
                    "Catat upgrade yang sedang berjalan. Data disimpan lokal.",
                    color = subColor,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = itemName,
                    onValueChange = {
                        itemName = it
                        formError = null
                        formMessage = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Item / upgrade name") },
                    singleLine = true,
                    isError = formError != null && itemName.isBlank()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    categories.forEach { category ->
                        val active = selectedCategory == category.name
                        Box(
                            Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .background(if (active) accent.primary.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.045f))
                                .border(1.dp, if (active) accent.primary.copy(alpha = 0.60f) else Color.White.copy(alpha = 0.10f), CircleShape)
                                .selectable(selected = active, role = Role.RadioButton, onClick = { selectedCategory = category.name }),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                category.toLabel(),
                                color = textColor,
                                fontSize = 10.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = {
                        minutesText = it.filter(Char::isDigit).take(5)
                        formError = null
                        formMessage = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Finish in (minutes, 1–${ManualEntryValidator.MAX_TIMER_MINUTES})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                formError?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                }
                formMessage?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, color = subColor, fontSize = 11.sp)
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Mulai dihitung dari sekarang.",
                        color = subColor,
                        fontSize = 10.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val name = ManualEntryValidator.itemName(itemName)
                            val minutes = ManualEntryValidator.timerMinutes(minutesText)
                            formError = when {
                                name is ManualEntryResult.Invalid -> name.error.toMessage()
                                minutes is ManualEntryResult.Invalid -> minutes.error.toMessage()
                                else -> null
                            }
                            if (name is ManualEntryResult.Valid && minutes is ManualEntryResult.Valid) {
                                val enteredAt = Instant.now()
                                val category = categories.firstOrNull { it.name == selectedCategory } ?: categories.first()
                                val timer = UpgradeTimer(
                                    villageType = villageType,
                                    category = category,
                                    itemName = name.value,
                                    startedAt = enteredAt,
                                    finishAt = enteredAt.plusSeconds(minutes.value * 60L),
                                    updatedAt = enteredAt,
                                    sourceId = "manual",
                                    confidence = TimerConfidence.HIGH
                                )
                                scope.launch {
                                    val result = onSaveTimer(timer)
                                    result.fold(
                                        onSuccess = {
                                            itemName = ""
                                            minutesText = ""
                                            formMessage = "Timer tersimpan."
                                        },
                                        onFailure = { formError = it.message ?: "Gagal menyimpan timer." }
                                    )
                                }
                            }
                        },
                        enabled = itemName.isNotBlank() && minutesText.isNotBlank()
                    ) { Text("Tambah") }
                }
            }
        }
        item {
            CocImportCard(
                accent = accent,
                glassMode = glassMode,
                textColor = textColor,
                subColor = subColor,
                onApply = onReplaceImported
            )
        }
    }
}

@Composable
private fun UpgradeTimerCard(
    timer: UpgradeTimer,
    state: UpgradeTimerState,
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color,
    onCorrect: () -> Unit,
    onDelete: () -> Unit
) {
    val remaining = when (state) {
        is UpgradeTimerState.Active -> formatDuration(state.remaining.seconds)
        is UpgradeTimerState.Completed -> "Selesai"
        is UpgradeTimerState.Invalid -> "Tidak valid"
    }
    val progress = when (state) {
        is UpgradeTimerState.Active -> state.progress ?: 0f
        is UpgradeTimerState.Completed -> 1f
        is UpgradeTimerState.Invalid -> 0f
    }
    GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(timer.category.toLabel(), color = textColor, style = GamePulseType.headline)
                Text(timer.itemName, color = subColor, style = GamePulseType.caption)
            }
            Text(remaining, color = textColor, style = GamePulseType.readout)
        }
        Spacer(Modifier.height(12.dp))
        val animated by animateFloatAsState(progress.coerceIn(0f, 1f), label = "upgrade-progress-${timer.id}")
        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(textColor.copy(alpha = 0.09f))) {
            Box(Modifier.fillMaxWidth(animated).height(6.dp).clip(CircleShape).background(accent.primary))
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Selesai ${formatTimestamp(timer.finishAt)} · ${timer.sourceId}",
                color = subColor,
                style = GamePulseType.meta,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onCorrect) { Text("Koreksi") }
            TextButton(onClick = onDelete) { Text("Hapus") }
        }
    }
}

@Composable
private fun CocImportCard(
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color,
    onApply: suspend (List<UpgradeTimer>) -> Result<Unit>
) {
    val parser = remember { CocExportParser() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var json by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf<CocExportPreview?>(null) }
    var sectionVillages by remember { mutableStateOf<Map<String, VillageType>>(emptyMap()) }
    var error by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var applying by remember { mutableStateOf(false) }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching { readExportText(context, uri) }.getOrNull()
                }
                if (text == null) {
                    error = "Gagal membaca file export."
                } else {
                    json = text
                    preview = null
                    sectionVillages = emptyMap()
                    error = null
                    status = null
                }
            }
        }
    }

    GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
        Text("Data import", color = textColor, fontWeight = FontWeight.Bold)
        Text(
            "Tempel JSON export dari Settings -> More Settings -> Data Export. Pilih desa untuk setiap bagian yang punya timer. Re-import mengganti timer hasil import, bukan timer manual.",
            color = subColor,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = json,
            onValueChange = {
                json = it
                preview = null
                sectionVillages = emptyMap()
                error = null
                status = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("JSON export") },
            minLines = 4,
            maxLines = 8
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Parser v${CocExportParser.PARSER_VERSION} · struktur diverifikasi sebelum disimpan",
                color = subColor,
                fontSize = 10.sp,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { filePicker.launch(arrayOf("*/*")) }) { Text("Pilih file") }
            TextButton(
                onClick = {
                    when (val result = parser.parse(json)) {
                        is CocParseResult.Failure -> {
                            preview = null
                            error = result.error.toMessage()
                            status = null
                        }
                        is CocParseResult.Success -> {
                            preview = result.preview
                            sectionVillages = result.preview.sections
                                .mapNotNull { section ->
                                    section.suggestedVillage()?.let { section.key to it }
                                }
                                .toMap()
                            error = null
                            status = null
                        }
                    }
                },
                enabled = json.isNotBlank()
            ) { Text("Preview") }
        }
        preview?.let { current ->
            Spacer(Modifier.height(4.dp))
            Text(
                "${current.sections.sumOf { it.entries.size }} timer aktif · ${current.ignoredEntries} entri tanpa timer",
                color = textColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                current.exportedAt?.let { "Export: ${formatTimestamp(it)} · timer dihitung dari timestamp export" }
                    ?: "Timestamp export tidak ada; timer dihitung dari waktu import.",
                color = subColor,
                fontSize = 10.sp
            )
            if (current.unknownEntryKeys.isNotEmpty()) {
                Text(
                    "Field tambahan diabaikan: ${current.unknownEntryKeys.joinToString()}",
                    color = subColor,
                    fontSize = 10.sp
                )
            }
            if (current.sections.isEmpty()) {
                Text(
                    "Tidak ada timer aktif. Import akan menghapus timer hasil import sebelumnya.",
                    color = subColor,
                    fontSize = 10.sp
                )
            }
            current.sections.forEach { section ->
                Spacer(Modifier.height(8.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.045f))
                        .padding(10.dp)
                ) {
                    Text(section.key, color = textColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text("${section.entries.size} timer", color = subColor, fontSize = 10.sp)
                    Text(
                        section.entries.take(3).joinToString { entry ->
                            CocDataCatalog.item(entry.dataId)?.name ?: "Data #${entry.dataId}"
                        } + if (section.entries.size > 3) " +${section.entries.size - 3}" else "",
                        color = subColor,
                        fontSize = 10.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        VillageType.entries.forEach { option ->
                            val active = sectionVillages[section.key] == option
                            Box(
                                Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(CircleShape)
                                    .background(if (active) accent.primary.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.045f))
                                    .border(1.dp, if (active) accent.primary.copy(alpha = 0.60f) else Color.White.copy(alpha = 0.10f), CircleShape)
                                    .selectable(
                                        selected = active,
                                        role = Role.RadioButton,
                                        onClick = {
                                            sectionVillages = sectionVillages + (section.key to option)
                                            error = null
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    option.toVillageLabel(),
                                    color = textColor,
                                    fontSize = 10.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val missingVillage = current.sections.any { sectionVillages[it.key] == null }
                    val incompatible = current.sections.firstNotNullOfOrNull { section ->
                        val village = sectionVillages[section.key] ?: return@firstNotNullOfOrNull null
                        section.incompatibleCategory(village)?.let { section to it }
                    }
                    if (missingVillage) {
                        error = "Pilih Home Village atau Builder Base untuk setiap bagian timer."
                    } else if (incompatible != null) {
                        val (section, category) = incompatible
                        error = "Bagian ${section.key}: ${category.toLabel()} hanya ada di ${category.requiredVillage()?.toVillageLabel()}."
                    } else {
                        try {
                            val now = Instant.now()
                            val timers = current.sections.flatMap { section ->
                                section.toUpgradeTimers(
                                    villageType = sectionVillages.getValue(section.key),
                                    importedAt = now,
                                    exportedAt = current.exportedAt
                                )
                            }
                            applying = true
                            scope.launch {
                                onApply(timers).fold(
                                    onSuccess = {
                                        status = if (timers.isEmpty()) {
                                            "Tidak ada timer aktif. Timer hasil import lama dihapus."
                                        } else {
                                            "${timers.size} timer Clash diimport."
                                        }
                                        json = ""
                                        preview = null
                                        sectionVillages = emptyMap()
                                        error = null
                                    },
                                    onFailure = { error = it.message ?: "Gagal menyimpan hasil import." }
                                )
                                applying = false
                            }
                        } catch (e: RuntimeException) {
                            applying = false
                            error = e.message ?: "Data timer tidak valid."
                        }
                    }
                },
                enabled = !applying
            ) { Text(if (applying) "Menyimpan..." else "Terapkan import") }
        }
        error?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
        }
        status?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, color = subColor, fontSize = 11.sp)
        }
    }
}

private fun readExportText(context: Context, uri: Uri): String {
    val stream = checkNotNull(context.contentResolver.openInputStream(uri)) { "File tidak bisa dibuka." }
    return stream.bufferedReader().use { reader ->
        val out = StringBuilder()
        val buffer = CharArray(8192)
        while (out.length <= CocExportParser.DEFAULT_MAX_CHARS) {
            val read = reader.read(buffer)
            if (read < 0) break
            out.append(buffer, 0, read)
        }
        out.toString()
    }
}

@Composable
private fun TimerCorrectionDialog(
    timer: UpgradeTimer,
    onDismiss: () -> Unit,
    onSave: suspend (Int) -> Result<Unit>
) {
    val scope = rememberCoroutineScope()
    var minutesText by rememberSaveable(timer.id) { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Koreksi timer") },
        text = {
            Column {
                Text(timer.itemName, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = {
                        minutesText = it.filter(Char::isDigit).take(5)
                        error = null
                    },
                    label = { Text("Sisa waktu (menit)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                error?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    when (val parsed = ManualEntryValidator.timerMinutes(minutesText)) {
                        is ManualEntryResult.Invalid -> error = parsed.error.toMessage()
                        is ManualEntryResult.Valid -> {
                            saving = true
                            scope.launch {
                                onSave(parsed.value).fold(
                                    onSuccess = { onDismiss() },
                                    onFailure = { error = it.message ?: "Gagal mengoreksi timer." }
                                )
                                saving = false
                            }
                        }
                    }
                },
                enabled = !saving
            ) { Text(if (saving) "Menyimpan..." else "Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text("Batal") }
        }
    )
}

@Composable
private fun rememberNowTicker(): Instant {
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            now = Instant.now()
        }
    }
    return now
}

private val timestampFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd MMM HH:mm", Locale.getDefault()).withZone(ZoneId.systemDefault())

private fun formatTimestamp(instant: Instant): String = timestampFormatter.format(instant)

private fun VillageType.toVillageLabel(): String = when (this) {
    VillageType.HOME_VILLAGE -> "Home Village"
    VillageType.BUILDER_BASE -> "Builder Base"
}

private fun CocImportError.toMessage(): String = when (this) {
    CocImportError.InvalidJson -> "JSON tidak valid. Tempel seluruh isi export."
    CocImportError.EmptyDocument -> "Tempel data export terlebih dahulu."
    CocImportError.NoEntries -> "Tidak ada entri data/lvl/cnt/timer yang dikenali."
    CocImportError.TooManyEntries -> "Export terlalu besar untuk diproses."
    CocImportError.TooLarge -> "File export melebihi batas ukuran parser."
    CocImportError.TooDeep -> "Struktur export terlalu dalam."
    is CocImportError.InvalidEntry -> "Entri $path · field $field: $reason."
}

private fun ManualEntryError.toMessage(): String = when (this) {
    ManualEntryError.Blank -> "Isi nilai terlebih dahulu."
    ManualEntryError.NotANumber -> "Masukkan angka bulat."
    is ManualEntryError.OutOfRange -> "Nilai harus antara $minimum dan $maximum."
}

private fun UpgradeCategory.toLabel(): String = when (this) {
    UpgradeCategory.BUILDER -> "Builder"
    UpgradeCategory.LABORATORY -> "Laboratory"
    UpgradeCategory.PET_HOUSE -> "Pet House"
    UpgradeCategory.MASTER_BUILDER -> "Master Builder"
    UpgradeCategory.STAR_LABORATORY -> "Star Laboratory"
    UpgradeCategory.OTHER -> "Other"
}

private fun ProviderClassification.toLabel(): String = when (this) {
    ProviderClassification.MANUAL -> "Manual"
    ProviderClassification.OFFICIAL -> "Official"
    ProviderClassification.COMMUNITY -> "Community"
    ProviderClassification.UNOFFICIAL -> "Unofficial"
    ProviderClassification.EXPERIMENTAL -> "Experimental"
    ProviderClassification.UNAVAILABLE -> "Unavailable"
}

private fun ProviderAvailability.toLabel(): String = when (this) {
    ProviderAvailability.AVAILABLE -> "Tersedia"
    ProviderAvailability.CREDENTIALS_REQUIRED -> "Butuh kredensial"
    ProviderAvailability.UNAVAILABLE -> "Tidak tersedia"
}

@Composable
private fun StatusBadge(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(label, color = color, style = GamePulseType.label)
    }
}

@Composable
private fun SettingsScreen(
    glassMode: GlassMode,
    onGlassMode: (GlassMode) -> Unit,
    themeMode: ThemeMode,
    onThemeMode: (ThemeMode) -> Unit,
    accents: Map<String, GameAccent>,
    onAccentChange: (String, GameAccent) -> Unit,
    onExportBackup: suspend (Uri) -> Result<Unit>,
    onRestoreBackup: suspend (Uri) -> Result<BackupRestoreResult>,
    textColor: Color,
    subColor: Color
) {
    val scope = rememberCoroutineScope()
    var backupBusy by remember { mutableStateOf(false) }
    var backupMessage by remember { mutableStateOf<String?>(null) }
    var pendingRestore by remember { mutableStateOf<Uri?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            backupBusy = true
            backupMessage = null
            scope.launch {
                backupMessage = onExportBackup(uri).fold(
                    onSuccess = { "Backup tersimpan ke file yang dipilih." },
                    onFailure = { "Backup gagal: ${it.message ?: "tidak diketahui"}" }
                )
                backupBusy = false
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingRestore = uri
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item {
            Column {
                Text("Settings", color = textColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Personalize your GamePulse", color = subColor, fontSize = 12.sp)
            }
        }
        item {
            GlassCard(glassMode, GameAccent(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary), Modifier.fillMaxWidth()) {
                Text("Liquid Glass intensity", color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("Pilih kekuatan efek visual aplikasi", color = subColor, fontSize = 11.sp)
                Spacer(Modifier.height(12.dp))
                GlassMode.entries.forEach { option ->
                    val active = option == glassMode
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.13f) else Color.Transparent)
                            .selectable(selected = active, role = Role.RadioButton, onClick = { onGlassMode(option) })
                            .padding(11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(option.title, color = textColor, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(option.subtitle, color = subColor, fontSize = 10.sp)
                        }
                        if (active) Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            GlassCard(glassMode, GameAccent(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary), Modifier.fillMaxWidth()) {
                Text("Appearance", color = textColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Ikuti sistem atau pilih tema sendiri", color = subColor, fontSize = 10.sp)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    ThemeMode.entries.forEach { option ->
                        val active = option == themeMode
                        Box(
                            Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.045f))
                                .border(1.dp, if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.60f) else Color.White.copy(alpha = 0.10f), CircleShape)
                                .selectable(selected = active, role = Role.RadioButton, onClick = { onThemeMode(option) }),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(option.label, color = textColor, fontSize = 11.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }
        item {
            NotificationSettingsCard(glassMode, textColor, subColor)
        }
        item {
            GlassCard(glassMode, GameAccent(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary), Modifier.fillMaxWidth()) {
                Text("Backup & restore", color = textColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Simpan data lokal ke file JSON atau pulihkan dari backup.", color = subColor, fontSize = 10.sp)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { exportLauncher.launch("gamepulse-backup-${LocalDate.now()}.json") },
                        enabled = !backupBusy,
                        modifier = Modifier.weight(1f)
                    ) { Text("Backup") }
                    TextButton(
                        onClick = { importLauncher.launch(arrayOf("application/json")) },
                        enabled = !backupBusy,
                        modifier = Modifier.weight(1f)
                    ) { Text("Restore") }
                }
                backupMessage?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, color = subColor, fontSize = 10.sp)
                }
            }
        }
        item {
            Column {
                Text("Game accent colors", color = textColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("Adaptive per game. Kamu bisa mengganti warna primer dan sekunder.", color = subColor, fontSize = 11.sp)
            }
        }
        items(GAME_NAMES) { game ->
            AccentEditor(game, accents.getValue(game), glassMode, textColor, subColor) { value -> onAccentChange(game, value) }
        }
        item {
            GlassCard(glassMode, GameAccent(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary), Modifier.fillMaxWidth()) {
                Text("Performance", color = textColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Lite Mode akan mengurangi ambient glow dan efek blur non-esensial. Pengaturan ini akan ditambahkan setelah profil visual stabil.", color = subColor, fontSize = 10.sp)
            }
        }
        item { Text("Preferences are saved automatically.", color = subColor, fontSize = 9.sp) }
    }
    pendingRestore?.let { uri ->
        AlertDialog(
            onDismissRequest = { if (!backupBusy) pendingRestore = null },
            title = { Text("Restore backup?") },
            text = { Text("Data backup digabungkan dengan data lokal. Snapshot dan timer dengan kunci sama ditimpa, dan pengaturan tampilan diganti.") },
            confirmButton = {
                TextButton(
                    enabled = !backupBusy,
                    onClick = {
                        pendingRestore = null
                        backupBusy = true
                        backupMessage = null
                        scope.launch {
                            backupMessage = onRestoreBackup(uri).fold(
                                onSuccess = { "Restore selesai: ${it.snapshots} snapshot, ${it.timers} timer." },
                                onFailure = { "Restore gagal: ${it.message ?: "tidak diketahui"}" }
                            )
                            backupBusy = false
                        }
                    }
                ) { Text("Restore") }
            },
            dismissButton = {
                TextButton(enabled = !backupBusy, onClick = { pendingRestore = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun NotificationSettingsCard(
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color
) {
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val scheduler = remember(context) { ReminderScheduler(context) }
    var notificationsEnabled by remember {
        mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled())
    }
    var exactAllowed by remember { mutableStateOf(scheduler.canScheduleExactAlarms()) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
                exactAllowed = scheduler.canScheduleExactAlarms()
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }
    GlassCard(
        glassMode,
        GameAccent(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary),
        Modifier.fillMaxWidth()
    ) {
        Text("Notifications", color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(
            "Pengingat resource 80% · 90% · 100% dan upgrade selesai.",
            color = subColor,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(8.dp))
        Text(
            if (notificationsEnabled) "Izin notifikasi aktif." else "Izin notifikasi belum diberikan.",
            color = textColor,
            fontSize = 12.sp
        )
        if (!notificationsEnabled) {
            TextButton(onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    context.startSettings(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    )
                }
            }) {
                Text(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        "Izinkan notifikasi"
                    } else {
                        "Buka pengaturan notifikasi"
                    }
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            if (exactAllowed) {
                "Alarm presisi tersedia."
            } else {
                "Alarm presisi tidak diizinkan. Pengingat memakai jadwal inexact dan bisa tertunda."
            },
            color = subColor,
            fontSize = 11.sp
        )
        if (!exactAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            TextButton(onClick = {
                context.startSettings(
                    Intent(
                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:${context.packageName}")
                    )
                )
            }) { Text("Izinkan alarm presisi") }
        }
    }
}

private fun Context.startSettings(intent: Intent) {
    if (this !is ComponentActivity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startActivity(intent)
}

@Composable
private fun AccentEditor(
    game: String,
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color,
    onApply: (GameAccent) -> Unit
) {
    var primaryHex by rememberSaveable(game) { mutableStateOf(accent.primary.toHex()) }
    var secondaryHex by rememberSaveable(game) { mutableStateOf(accent.secondary.toHex()) }
    val primaryColor = primaryHex.toComposeColor()
    val secondaryColor = secondaryHex.toComposeColor()
    GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(game, color = textColor, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Box(Modifier.size(15.dp).clip(CircleShape).background(accent.primary))
            Spacer(Modifier.width(5.dp))
            Box(Modifier.size(15.dp).clip(CircleShape).background(accent.secondary))
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = primaryHex,
            onValueChange = { primaryHex = it.uppercase().take(7) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Primary HEX") },
            singleLine = true,
            isError = primaryColor == null,
            supportingText = if (primaryColor == null) { { Text("Format: #RRGGBB") } } else null,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, keyboardType = KeyboardType.Ascii)
        )
        OutlinedTextField(
            value = secondaryHex,
            onValueChange = { secondaryHex = it.uppercase().take(7) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Secondary HEX") },
            singleLine = true,
            isError = secondaryColor == null,
            supportingText = if (secondaryColor == null) { { Text("Format: #RRGGBB") } } else null,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, keyboardType = KeyboardType.Ascii)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Contoh: #E8B65C", color = subColor, fontSize = 10.sp, modifier = Modifier.weight(1f))
            TextButton(onClick = {
                val defaults = defaultAccents.getValue(game)
                primaryHex = defaults.primary.toHex()
                secondaryHex = defaults.secondary.toHex()
                onApply(defaults)
            }) { Text("Reset") }
            Button(
                onClick = {
                    if (primaryColor != null && secondaryColor != null) onApply(GameAccent(primaryColor, secondaryColor))
                },
                enabled = primaryColor != null && secondaryColor != null
            ) { Text("Apply") }
        }
    }
}

@Suppress("UNUSED_PARAMETER")
@Composable
private fun GlassCard(
    mode: GlassMode,
    accent: GameAccent,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val surfaceAlpha = when (mode) {
        GlassMode.MINIMAL -> 0.97f
        GlassMode.BALANCE -> 0.88f
        GlassMode.FULL -> 0.76f
    }
    val edgeAlpha = when (mode) {
        GlassMode.MINIMAL -> 0.5f
        GlassMode.BALANCE -> 0.8f
        GlassMode.FULL -> 1f
    }
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = surfaceAlpha))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = edgeAlpha), shape)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        content = content
    )
}

@Composable
private fun ResourceRing(
    progress: Float,
    value: String,
    suffix: String,
    accent: GameAccent,
    textColor: Color,
    size: Dp = 96.dp,
    modifier: Modifier = Modifier
) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), label = "resource-ring")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 6.dp.toPx()
            val inset = stroke / 2f
            drawArc(
                color = textColor.copy(alpha = 0.10f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = androidx.compose.ui.geometry.Size(this.size.width - stroke, this.size.height - stroke),
                style = Stroke(stroke)
            )
            drawArc(
                color = accent.primary,
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = androidx.compose.ui.geometry.Size(this.size.width - stroke, this.size.height - stroke),
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, color = textColor, style = GamePulseType.readout.copy(fontSize = 20.sp, fontWeight = FontWeight.Medium))
            Text(suffix, color = textColor.copy(alpha = 0.62f), style = GamePulseType.meta)
        }
    }
}

@Composable
private fun SmallMetric(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            value,
            color = color,
            style = GamePulseType.readout.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium),
            maxLines = 1
        )
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = GamePulseType.label, maxLines = 1)
    }
}

@Composable
private fun DemoBadge() {
    val shape = RoundedCornerShape(4.dp)
    Box(
        Modifier
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text("DEMO", color = MaterialTheme.colorScheme.onSurfaceVariant, style = GamePulseType.meta, letterSpacing = 0.5.sp)
    }
}

private fun Color.toHex(): String = "#%06X".format(0xFFFFFF and this.value.toLong().toInt())

internal fun parseHexColor(hex: String): Long? {
    val cleaned = hex.removePrefix("#")
    if (cleaned.length != 6 || cleaned.any { it.digitToIntOrNull(16) == null }) return null
    return 0xFF000000L or cleaned.toLong(16)
}

private fun String.toComposeColor(): Color? = parseHexColor(this)?.let { Color(it) }

private data class HoYoLabDependencies(
    val store: HoYoLabCredentialStore,
    val provider: HoYoLabResourceProvider
)

@Composable
private fun HoYoLabSyncCard(
    store: HoYoLabCredentialStore,
    provider: HoYoLabResourceProvider,
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color
) {
    val saved by store.credentials.collectAsState(initial = null)
    var cookieText by rememberSaveable { mutableStateOf("") }
    var uidText by rememberSaveable { mutableStateOf("") }
    var serverName by rememberSaveable { mutableStateOf(HoYoLabServer.ASIA.name) }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val server = HoYoLabServer.entries.firstOrNull { it.name == serverName } ?: HoYoLabServer.ASIA

    GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
        Text("HoYoLAB sync", color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(
            "Endpoint tidak resmi. Cookie sesi disimpan terenkripsi di perangkat ini dan hanya dikirim ke HoYoLAB.",
            color = subColor,
            fontSize = 10.sp
        )
        saved?.let { account ->
            Spacer(Modifier.height(6.dp))
            Text(
                "Akun tersimpan: UID ${account.uid} � server ${account.server.label}",
                color = accent.primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = cookieText,
            onValueChange = {
                cookieText = it
                message = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Cookie HoYoLAB (ltuid_v2; ltoken_v2)") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = uidText,
            onValueChange = {
                uidText = it.filter(Char::isDigit).take(10)
                message = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("UID Genshin") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Spacer(Modifier.height(8.dp))
        Text("Server", color = subColor, fontSize = 10.sp)
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            HoYoLabServer.entries.forEach { option ->
                val active = option == server
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .clip(CircleShape)
                        .background(if (active) accent.primary.copy(alpha = 0.20f) else Color.Transparent)
                        .border(
                            1.dp,
                            if (active) accent.primary else subColor.copy(alpha = 0.25f),
                            CircleShape
                        )
                        .clickable {
                            serverName = option.name
                            message = null
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        option.label,
                        color = if (active) accent.primary else subColor,
                        fontSize = 11.sp
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    val cookie = cookieText.trim()
                    val uid = uidText.trim()
                    val validation = when {
                        !HoYoLabCredentials.isValidCookie(cookie) ->
                            "Cookie harus berisi ltuid dan ltoken."
                        !HoYoLabCredentials.UID_PATTERN.matches(uid) ->
                            "UID harus 8-10 digit."
                        else -> null
                    }
                    if (validation != null) {
                        message = validation
                    } else {
                        scope.launch {
                            runCatching { HoYoLabCredentials(cookie, uid, server) }
                                .onSuccess { credentials ->
                                    store.save(credentials)
                                    cookieText = ""
                                    message = "Kredensial tersimpan terenkripsi."
                                }
                                .onFailure { message = it.message ?: "Kredensial tidak valid." }
                        }
                    }
                },
                enabled = !busy
            ) { Text("Simpan") }
            Button(
                onClick = {
                    val credentials = saved
                    if (credentials == null) {
                        message = "Simpan kredensial terlebih dahulu."
                    } else {
                        scope.launch {
                            busy = true
                            val result = withContext(Dispatchers.IO) { provider.sync(credentials) }
                            busy = false
                            message = when (result) {
                                is HoYoLabResult.Success ->
                                    "Sync berhasil: ${result.value.currentValue}/${result.value.maximumValue} Resin."
                                is HoYoLabResult.Failure -> result.error.toMessage()
                            }
                        }
                    }
                },
                enabled = !busy
            ) { Text(if (busy) "Sync..." else "Sync") }
            if (saved != null) {
                TextButton(
                    onClick = {
                        scope.launch {
                            store.clear()
                            message = "Kredensial HoYoLAB dihapus."
                        }
                    }
                ) { Text("Hapus") }
            }
        }
        message?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, color = subColor, fontSize = 11.sp)
        }
    }
}

private fun HoYoLabError.toMessage(): String = when (this) {
    is HoYoLabError.SessionExpired ->
        "Sesi HoYoLAB kedaluwarsa (kode $retcode). Tempel cookie baru."
    is HoYoLabError.ServerRejected ->
        "HoYoLAB menolak permintaan (kode $retcode): $message"
    is HoYoLabError.MalformedResponse ->
        "Respons HoYoLAB tidak dikenali: $detail"
    is HoYoLabError.Transport ->
        "Koneksi gagal: $detail"
    is HoYoLabError.Storage ->
        "Penyimpanan gagal: $detail"
}
