package com.gamepulse.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gamepulse.ui.components.GameSegmentedControl
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GameSegmentedControlTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val options = listOf("Home Village", "Builder Base")

    @Test
    fun exposesRadioRoleSelectionAndMinimumTouchTarget() {
        composeRule.setContent {
            GameSegmentedControl(
                options = options,
                selected = "Builder Base",
                onSelect = {},
                label = { it },
                accent = Color(0xFF77CB72),
                textColor = Color.White
            )
        }
        composeRule.onNodeWithText("Builder Base")
            .assertIsSelected()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Home Village").assertIsNotSelected()
    }

    @Test
    fun selectingAnOptionReportsIt() {
        var selected: String? = null
        composeRule.setContent {
            GameSegmentedControl(
                options = options,
                selected = null,
                onSelect = { selected = it },
                label = { it },
                accent = Color(0xFF77CB72),
                textColor = Color.White
            )
        }
        composeRule.onNodeWithText("Home Village").performClick()
        assertEquals("Home Village", selected)
    }
}
