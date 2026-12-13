package com.gamepulse.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamepulse.data.GAME_NAMES
import com.gamepulse.data.SavedSettings
import com.gamepulse.data.SettingsRepository
import com.gamepulse.ui.theme.gamePulseColorScheme
import kotlinx.coroutines.launch

private enum class AppTab(val label: String, val glyph: String) {
    HOME("Home", "⌂"),
    GENSHIN("Genshin", "✦"),
    WUWA("WuWa", "〰"),
    CLASH("Clash", "♜"),
    SETTINGS("Settings", "⚙")
}

private enum class ThemeMode(val label: String) {
    SYSTEM("System"), LIGHT("Light"), DARK("Dark")
}

private enum class GlassMode(val title: String, val subtitle: String) {
    MINIMAL("Minimal", "Clean, blur/glow sangat tipis"),
    BALANCE("Balance", "Glass, gradient, dan glow seimbang"),
    FULL("Full", "Transparansi dan ambient glow lebih kuat")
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
    val scope = rememberCoroutineScope()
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
        val bg = if (darkTheme) Color(0xFF080D18) else Color(0xFFF0F4FB)
        val textColor = if (darkTheme) Color(0xFFF4F7FF) else Color(0xFF111B2C)
        val subColor = if (darkTheme) Color(0xFF9EABC2) else Color(0xFF5F6C82)
        Box(Modifier.fillMaxSize().background(bg)) {
            AmbientBackground(darkTheme = darkTheme, mode = glassMode)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 96.dp)
            ) {
                AppHeader(textColor = textColor, subColor = subColor)
                Spacer(Modifier.height(14.dp))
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
                            title = "Genshin Impact",
                            subtitle = "Original Resin",
                            current = 145,
                            maximum = 200,
                            fullIn = "07:20:00",
                            rate = "+1 Resin setiap 8 menit",
                            accent = accentMap.getValue("Genshin"),
                            glassMode = glassMode,
                            textColor = textColor,
                            subColor = subColor
                        )
                        AppTab.WUWA -> ResourceDetailScreen(
                            title = "Wuthering Waves",
                            subtitle = "Waveplate",
                            current = 180,
                            maximum = 240,
                            fullIn = "06:00:00",
                            rate = "+1 Waveplate setiap 6 menit",
                            extra = "Waveplate Crystal dipantau terpisah setelah data storage tersedia.",
                            accent = accentMap.getValue("WuWa"),
                            glassMode = glassMode,
                            textColor = textColor,
                            subColor = subColor
                        )
                        AppTab.CLASH -> ClashScreen(
                            village = clashVillage,
                            onVillageChange = { clashVillage = it },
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
                            textColor = textColor,
                            subColor = subColor
                        )
                    }
                }
            }
            MorphingPillNavigation(
                selected = selectedTab,
                darkTheme = darkTheme,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 12.dp)
            ) { selectedTabName = it.name }
        }
    }
}

@Composable
private fun AmbientBackground(darkTheme: Boolean, mode: GlassMode) {
    if (mode == GlassMode.MINIMAL) return
    val alpha = when (mode) {
        GlassMode.MINIMAL -> 0f
        GlassMode.BALANCE -> if (darkTheme) 0.16f else 0.28f
        GlassMode.FULL -> if (darkTheme) 0.27f else 0.38f
    }
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .size(300.dp)
                .align(Alignment.TopStart)
                .offsetCompat(x = (-115).dp, y = (-90).dp)
                .blur(if (mode == GlassMode.FULL) 74.dp else 56.dp)
                .background(Color(0xFF347DFF).copy(alpha = alpha), CircleShape)
        )
        Box(
            Modifier
                .size(320.dp)
                .align(Alignment.TopEnd)
                .offsetCompat(x = 120.dp, y = 140.dp)
                .blur(if (mode == GlassMode.FULL) 84.dp else 62.dp)
                .background(Color(0xFFB36BFF).copy(alpha = alpha * 0.82f), CircleShape)
        )
        Box(
            Modifier
                .size(300.dp)
                .align(Alignment.BottomCenter)
                .offsetCompat(x = 0.dp, y = 160.dp)
                .blur(if (mode == GlassMode.FULL) 88.dp else 64.dp)
                .background(Color(0xFF36CFA7).copy(alpha = alpha * 0.78f), CircleShape)
        )
    }
}

private fun Modifier.offsetCompat(x: Dp, y: Dp): Modifier = this.offset(x = x, y = y)

@Composable
private fun AppHeader(textColor: Color, subColor: Color) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("GamePulse", color = textColor, fontSize = 25.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp)
            Text("Your game activity, in one place", color = subColor, fontSize = 12.sp)
        }
        Box(
            Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("◉", color = textColor, fontSize = 20.sp)
        }
    }
}

@Composable
private fun MorphingPillNavigation(
    selected: AppTab,
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    onSelect: (AppTab) -> Unit
) {
    val fill = if (darkTheme) Color(0xE619263B) else Color(0xEAFBFCFF)
    val border = if (darkTheme) Color.White.copy(alpha = 0.16f) else Color(0xFFB8C5D9)
    Surface(
        modifier = modifier.shadow(22.dp, CircleShape),
        color = fill,
        shape = CircleShape,
        border = androidx.compose.foundation.BorderStroke(1.dp, border)
    ) {
        Row(
            Modifier.padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { tab ->
                val active = selected == tab
                val width by animateDpAsState(
                    targetValue = if (active) 104.dp else 48.dp,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                    label = "nav-width-${tab.name}"
                )
                val activeColor = if (darkTheme) Color.White else Color(0xFF16243A)
                val inactiveColor = if (darkTheme) Color(0xFFB5C2D8) else Color(0xFF6C7890)
                Row(
                    modifier = Modifier
                        .width(width)
                        .height(44.dp)
                        .clip(CircleShape)
                        .background(if (active) Color(0xFF477FD4).copy(alpha = if (darkTheme) 0.36f else 0.17f) else Color.Transparent)
                        .clickable { onSelect(tab) }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(tab.glyph, color = if (active) activeColor else inactiveColor, fontSize = 19.sp)
                    if (active) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            tab.label,
                            color = activeColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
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
private fun HomeScreen(
    glassMode: GlassMode,
    accents: Map<String, GameAccent>,
    textColor: Color,
    subColor: Color,
    onNavigate: (AppTab) -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item {
            Column {
                Text("Overview", color = textColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Ringkasan resource dan progres game", color = subColor, fontSize = 12.sp)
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
                footer = "Waveplate Crystal · data belum disambungkan",
                onClick = { onNavigate(AppTab.WUWA) }
            )
        }
        item {
            GlassCard(glassMode, accents.getValue("Clash"), Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Clash of Clans", color = textColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Village upgrade overview", color = subColor, fontSize = 11.sp)
                    }
                    DemoBadge()
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallMetric("3", "Active", accents.getValue("Clash").primary, Modifier.weight(1f))
                    SmallMetric("2", "Available", textColor, Modifier.weight(1f))
                    SmallMetric("05:32", "Next finish", textColor, Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = { onNavigate(AppTab.CLASH) }) { Text("Open Clash monitor  →") }
            }
        }
        item {
            Text("Preview data only. API sync, imports, and live timers are not connected yet.", color = subColor, fontSize = 10.sp)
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
    GlassCard(glassMode, accent, Modifier.fillMaxWidth().clickable { onClick() }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(subtitle, color = subColor, fontSize = 11.sp)
            }
            DemoBadge()
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ResourceRing(current.toFloat() / maximum, current.toString(), "/ $maximum", accent, textColor)
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Text(fullIn, color = textColor, fontSize = 27.sp, fontWeight = FontWeight.Light, letterSpacing = (-1).sp)
                Text("estimated until full", color = subColor, fontSize = 11.sp)
                Spacer(Modifier.height(7.dp))
                Text("${maximum - current} remaining", color = accent.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        if (footer.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(footer, color = subColor, fontSize = 10.sp)
        }
    }
}

@Composable
private fun ResourceDetailScreen(
    title: String,
    subtitle: String,
    current: Int,
    maximum: Int,
    fullIn: String,
    rate: String,
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color,
    extra: String = ""
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item {
            Column {
                Text(title, color = textColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Resource monitor", color = subColor, fontSize = 12.sp)
            }
        }
        item {
            GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { DemoBadge() }
                Spacer(Modifier.height(8.dp))
                ResourceRing(current.toFloat() / maximum, current.toString(), "/ $maximum", accent, textColor, size = 150.dp, modifier = Modifier.align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(12.dp))
                Text(subtitle, color = textColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(rate, color = subColor, fontSize = 12.sp)
                Spacer(Modifier.height(14.dp))
                Text("$fullIn", color = accent.primary, fontSize = 34.sp, fontWeight = FontWeight.Light)
                Text("Estimated time until full", color = subColor, fontSize = 11.sp)
                if (extra.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(extra, color = subColor, fontSize = 11.sp)
                }
            }
        }
        item {
            GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
                Text("Notification thresholds", color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("80% · 90% · 100%", color = subColor, fontSize = 12.sp)
                Text("Customization and Android notification scheduling will be implemented in a later phase.", color = subColor, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun ClashScreen(
    village: String,
    onVillageChange: (String) -> Unit,
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color
) {
    val homeItems = listOf(
        Triple("Builder 1", "Inferno Tower · Lv. 5 → 6", "05:32:10"),
        Triple("Laboratory", "Electro Titan · Lv. 1 → 2", "12:45:30"),
        Triple("Pet House", "Pet upgrade · level target pending", "18:20:00")
    )
    val builderItems = listOf(
        Triple("Master Builder", "Multi Mortar upgrade", "07:15:00"),
        Triple("Star Laboratory", "Troop research", "1d 03:20:00")
    )
    val itemsToShow = if (village == "Home Village") homeItems else builderItems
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
                                .clip(CircleShape)
                                .background(if (active) accent.primary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.045f))
                                .border(1.dp, if (active) accent.primary.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.08f), CircleShape)
                                .clickable { onVillageChange(option) }
                                .padding(vertical = 11.dp),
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
                DemoBadge()
            }
        }
        items(itemsToShow) { item ->
            UpgradeCard(item.first, item.second, item.third, accent, glassMode, textColor, subColor)
        }
        item {
            GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
                Text("Data import", color = textColor, fontWeight = FontWeight.Bold)
                Text("Village export importer and parser are not connected yet. Import flow will be built after the timer engine.", color = subColor, fontSize = 11.sp)
                Spacer(Modifier.height(8.dp))
                Button(onClick = {}, enabled = false) { Text("Import village data · planned") }
            }
        }
    }
}

@Composable
private fun UpgradeCard(
    category: String,
    item: String,
    remaining: String,
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color
) {
    GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(category, color = textColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(item, color = subColor, fontSize = 11.sp)
            }
            Text(remaining, color = accent.primary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }
        Spacer(Modifier.height(12.dp))
        val progress = when (category) {
            "Builder 1" -> 0.68f
            "Laboratory" -> 0.42f
            "Pet House" -> 0.25f
            "Master Builder" -> 0.55f
            else -> 0.31f
        }
        val animated by animateFloatAsState(progress, label = "demo-upgrade-progress")
        Box(Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(textColor.copy(alpha = 0.09f))) {
            Box(Modifier.fillMaxWidth(animated).height(7.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(accent.primary, accent.secondary))))
        }
        Spacer(Modifier.height(5.dp))
        Text("Demo progress · data source belum terhubung", color = subColor, fontSize = 9.sp)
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
    textColor: Color,
    subColor: Color
) {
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
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.13f) else Color.Transparent)
                            .clickable { onGlassMode(option) }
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
                                .clip(CircleShape)
                                .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.045f))
                                .border(1.dp, if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.60f) else Color.White.copy(alpha = 0.10f), CircleShape)
                                .clickable { onThemeMode(option) }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(option.label, color = textColor, fontSize = 11.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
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

@Composable
private fun GlassCard(
    mode: GlassMode,
    accent: GameAccent,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val (surfaceAlpha, edgeAlpha, glowAlpha, elevation) = when (mode) {
        GlassMode.MINIMAL -> listOf(0.94f, 0.10f, 0.04f, 3f)
        GlassMode.BALANCE -> listOf(0.78f, 0.24f, 0.13f, 8f)
        GlassMode.FULL -> listOf(0.63f, 0.42f, 0.25f, 14f)
    }
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier
            .shadow(elevation.dp, shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = surfaceAlpha))
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = surfaceAlpha * 0.19f),
                        Color(0xFF6B8FCD).copy(alpha = surfaceAlpha * 0.08f),
                        Color.White.copy(alpha = surfaceAlpha * 0.035f)
                    )
                )
            )
            .border(
                androidx.compose.foundation.BorderStroke(
                    1.dp,
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = edgeAlpha + 0.12f),
                            accent.primary.copy(alpha = edgeAlpha),
                            Color.White.copy(alpha = edgeAlpha * 0.35f)
                        )
                    )
                ),
                shape
            )
            .background(accent.primary.copy(alpha = glowAlpha * 0.055f))
            .padding(17.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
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
    size: Dp = 94.dp,
    modifier: Modifier = Modifier
) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), label = "resource-ring")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 8.dp.toPx()
            val inset = stroke / 2f
            drawArc(
                color = textColor.copy(alpha = 0.10f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = androidx.compose.ui.geometry.Size(this.size.width - stroke, this.size.height - stroke),
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(accent.primary, accent.secondary, accent.primary)),
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = androidx.compose.ui.geometry.Size(this.size.width - stroke, this.size.height - stroke),
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, color = textColor, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            Text(suffix, color = textColor.copy(alpha = 0.62f), fontSize = 9.sp)
        }
    }
}

@Composable
private fun SmallMetric(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text(label, color = color.copy(alpha = 0.65f), fontSize = 9.sp, maxLines = 1)
    }
}

@Composable
private fun DemoBadge() {
    Box(
        Modifier
            .clip(CircleShape)
            .background(Color(0xFFFFB547).copy(alpha = 0.15f))
            .border(1.dp, Color(0xFFFFB547).copy(alpha = 0.48f), CircleShape)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text("DEMO", color = Color(0xFFFFC46B), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
    }
}

private fun Color.toHex(): String = "#%06X".format(0xFFFFFF and this.value.toLong().toInt())

internal fun parseHexColor(hex: String): Long? {
    val cleaned = hex.removePrefix("#")
    if (cleaned.length != 6 || cleaned.any { it.digitToIntOrNull(16) == null }) return null
    return 0xFF000000L or cleaned.toLong(16)
}

private fun String.toComposeColor(): Color? = parseHexColor(this)?.let { Color(it) }
