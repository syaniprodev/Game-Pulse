package com.gamepulse.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gamepulse.domain.model.GameMechanics
import com.gamepulse.domain.model.ResourceSnapshot
import com.gamepulse.domain.model.ResourceType
import com.gamepulse.domain.model.SyncStatus
import com.gamepulse.domain.model.UpgradeCategory
import com.gamepulse.domain.model.UpgradeTimer
import com.gamepulse.domain.model.VillageType
import com.gamepulse.ui.model.GlassMode
import com.gamepulse.ui.model.defaultAccents
import com.gamepulse.ui.screens.HomeScreen
import com.gamepulse.ui.util.formatTimestamp
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {
    @get:Rule val rule = createComposeRule()
    private val now = Instant.parse("2026-12-14T12:00:00Z")

    private fun showHome(
        snapshots: List<ResourceSnapshot> = emptyList(),
        timers: List<UpgradeTimer> = emptyList(),
        onNavigate: (AppTab) -> Unit = {}
    ) {
        rule.setContent {
            Box(Modifier.width(284.dp)) {
                HomeScreen(
                    snapshots, timers, GlassMode.BALANCE, defaultAccents,
                    Color.White, Color.LightGray, now, onNavigate
                )
            }
        }
    }

    @Test
    fun emptyCardsOpenTheCorrectMonitorsWithoutDemoData() {
        val opened = mutableListOf<AppTab>()
        showHome { opened.add(it) }
        rule.onNodeWithText("DEMO").assertDoesNotExist()
        rule.onNodeWithText("Waveplate Crystal", substring = true).assertDoesNotExist()
        val list = rule.onNode(hasScrollToIndexAction())
        for (label in listOf("Genshin Impact", "Wuthering Waves", "Buka monitor Clash")) {
            list.performScrollToNode(hasText(label))
            rule.onNodeWithText(label).assertHasClickAction().assertHeightIsAtLeast(48.dp).performClick()
        }
        rule.runOnIdle { assertEquals(listOf(AppTab.GENSHIN, AppTab.WUWA, AppTab.CLASH), opened) }
    }

    @Test
    fun showsEstimatedResinAndOnlyTheRecordedCrystalValue() {
        val resin = GameMechanics.GenshinResin.snapshot(190, now.minusSeconds(3600), "hoyolab", SyncStatus.SYNCED)
        val crystal = GameMechanics.WuwaWaveplate.snapshot(0, now, "manual", SyncStatus.MANUAL)
            .copy(resourceType = ResourceType.WAVEPLATE_CRYSTAL)
        showHome(listOf(resin, crystal))
        rule.onNodeWithContentDescription("197 / 200", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("00:20:00").assertExists()
        rule.onNodeWithText("STALE").assertExists()
        rule.onNodeWithText("Sumber: hoyolab · diamati ${formatTimestamp(resin.observedAt)}").assertExists()
        rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Wuthering Waves"))
        rule.onNodeWithText("Waveplate Crystal: 0 / 240", substring = true).assertExists()
    }

    @Test
    fun nextFinishIncludesVillageAndImportTime() {
        val timer = UpgradeTimer(
            villageType = VillageType.BUILDER_BASE, category = UpgradeCategory.MASTER_BUILDER,
            itemName = "Clock Tower", finishAt = now.plusSeconds(90), importedAt = now,
            updatedAt = now, sourceId = "coc-export"
        )
        showHome(timers = listOf(timer))
        rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Buka monitor Clash"))
        rule.onNodeWithText("00:01:30").assertExists()
        rule.onNodeWithText("Clock Tower · Builder Base").assertExists()
        rule.onNodeWithText("Diimpor ${formatTimestamp(now)}", substring = true).assertExists()
        rule.onNodeWithText("Available").assertDoesNotExist()
    }
}
