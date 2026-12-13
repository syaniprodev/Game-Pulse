package com.gamepulse.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gamepulse.core.time.Clock
import com.gamepulse.domain.model.TimerConfidence
import com.gamepulse.domain.model.UpgradeCategory
import com.gamepulse.domain.model.UpgradeTimer
import com.gamepulse.domain.model.VillageType
import com.gamepulse.domain.timer.UpgradeTimerEngine
import com.gamepulse.ui.components.UpgradeTimerCard
import com.gamepulse.ui.model.GameAccent
import com.gamepulse.ui.model.GlassMode
import java.time.Instant
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UpgradeTimerCardTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val now: Instant = Instant.parse("2026-12-13T10:00:00Z")

    private fun timer(finishAt: Instant) = UpgradeTimer(
        id = 7L,
        villageType = VillageType.HOME_VILLAGE,
        category = UpgradeCategory.BUILDER,
        itemName = "Archer Tower",
        startedAt = finishAt.minusSeconds(3_600),
        finishAt = finishAt,
        updatedAt = finishAt.minusSeconds(3_600),
        sourceId = "manual",
        confidence = TimerConfidence.HIGH
    )

    @Test
    fun showsTimerIdentityAndRemainingTime() {
        val timer = timer(now.plusSeconds(90))
        val state = UpgradeTimerEngine(Clock { now }).stateAt(timer, now)
        composeRule.setContent {
            UpgradeTimerCard(
                timer = timer,
                state = state,
                accent = GameAccent(Color(0xFF77CB72), Color(0xFFE9B44E)),
                glassMode = GlassMode.BALANCE,
                textColor = Color.White,
                subColor = Color.LightGray,
                onCorrect = {},
                onDelete = {}
            )
        }
        composeRule.onNodeWithText("Builder").assertExists()
        composeRule.onNodeWithText("Archer Tower").assertExists()
        composeRule.onNodeWithText("00:01:30").assertExists()
    }

    @Test
    fun correctionAndDeleteActionsAreReachableWithMinimumTouchTargets() {
        var corrected = false
        var deleted = false
        val timer = timer(now.plusSeconds(90))
        val state = UpgradeTimerEngine(Clock { now }).stateAt(timer, now)
        composeRule.setContent {
            UpgradeTimerCard(
                timer = timer,
                state = state,
                accent = GameAccent(Color(0xFF77CB72), Color(0xFFE9B44E)),
                glassMode = GlassMode.MINIMAL,
                textColor = Color.White,
                subColor = Color.LightGray,
                onCorrect = { corrected = true },
                onDelete = { deleted = true }
            )
        }
        composeRule.onNodeWithText("Koreksi").assertHeightIsAtLeast(48.dp).performClick()
        composeRule.onNodeWithText("Hapus").assertHeightIsAtLeast(48.dp).performClick()
        assertTrue(corrected)
        assertTrue(deleted)
    }
}
