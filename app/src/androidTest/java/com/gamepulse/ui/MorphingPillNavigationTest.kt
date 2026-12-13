package com.gamepulse.ui

import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gamepulse.ui.components.MorphingPillNavigation
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MorphingPillNavigationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun exposesEveryDestinationWithAnAccessibleName() {
        composeRule.setContent {
            MorphingPillNavigation(selected = AppTab.HOME, darkTheme = true, onSelect = {})
        }
        AppTab.entries.forEach { tab ->
            composeRule.onNodeWithContentDescription(tab.label).assertExists()
        }
    }

    @Test
    fun marksOnlyTheActiveDestinationAsSelected() {
        composeRule.setContent {
            MorphingPillNavigation(selected = AppTab.WUWA, darkTheme = true, onSelect = {})
        }
        composeRule.onNodeWithContentDescription("WuWa").assertIsSelected()
        composeRule.onNodeWithContentDescription("Home").assertIsNotSelected()
    }

    @Test
    fun selectingADestinationReportsIt() {
        var selected: AppTab? = null
        composeRule.setContent {
            MorphingPillNavigation(
                selected = AppTab.HOME,
                darkTheme = false,
                onSelect = { selected = it }
            )
        }
        composeRule.onNodeWithContentDescription("Clash").performClick()
        assertEquals(AppTab.CLASH, selected)
    }
}
