package com.example.velocimetrognss.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.example.velocimetrognss.speed.SpeedThresholdState
import com.example.velocimetrognss.speed.SpeedometerUiState
import org.junit.Rule
import org.junit.Test

class SpeedRangeIndicatorsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun mixedThresholdStateShowsLabelsAndAccessibleStates() {
        composeRule.setContent {
            SpeedRangeIndicators(
                thresholdState = SpeedThresholdState(
                    over40 = true,
                    over60 = false,
                    over120 = false
                )
            )
        }

        composeRule.onNodeWithText("40Km").assertIsDisplayed()
        composeRule.onNodeWithText("60Km").assertIsDisplayed()
        composeRule.onNodeWithText("120Km").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(
            "40Km: rojo, umbral superado"
        ).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(
            "60Km: verde, umbral no superado"
        ).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(
            "120Km: verde, umbral no superado"
        ).assertIsDisplayed()
    }

    @Test
    fun initialScreenShowsThreeGreenIndicators() {
        composeRule.setContent {
            SpeedometerScreen(SpeedometerUiState())
        }

        composeRule.onNodeWithContentDescription(
            "40Km: verde, umbral no superado"
        ).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(
            "60Km: verde, umbral no superado"
        ).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(
            "120Km: verde, umbral no superado"
        ).assertIsDisplayed()
    }
}
