package com.gamepulse.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gamepulse.ui.components.ResourceRing
import com.gamepulse.ui.model.GameAccent
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ResourceRingTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun exposesValueAndProgressToAccessibilityServices() {
        composeRule.setContent {
            ResourceRing(
                progress = 0.5f,
                value = "100",
                suffix = "/ 200",
                accent = GameAccent(Color(0xFFE8B65C), Color(0xFFD88C42)),
                textColor = Color.White
            )
        }
        composeRule.onNodeWithContentDescription("100 / 200")
            .assertExists()
            .assertRangeInfoEquals(ProgressBarRangeInfo(0.5f, 0f..1f))
    }

    @Test
    fun clampsOutOfRangeProgress() {
        composeRule.setContent {
            ResourceRing(
                progress = 1.8f,
                value = "240",
                suffix = "/ 240",
                accent = GameAccent(Color(0xFF4FD0C3), Color(0xFF568BEF)),
                textColor = Color.White
            )
        }
        composeRule.onNodeWithContentDescription("240 / 240")
            .assertRangeInfoEquals(ProgressBarRangeInfo(1f, 0f..1f))
    }
}
