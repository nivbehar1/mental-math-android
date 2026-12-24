package com.mentalmath.app.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mentalmath.app.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class HomeReturnNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun backArrowThenOpenAnotherCategoryRepeatedly() {
        waitForHome()
        repeat(4) { round ->
            openCategory("Add / Sub", "Addition & Subtraction")
            tapBackArrow()
            waitForHome()

            openCategory("Basic ×", "Basic Multiplication")
            tapBackArrow()
            waitForHome()

            if (round % 2 == 0) {
                openCategory("Division", "Mental Division")
            } else {
                openCategory("Wild Card", "Wild Card Mix")
            }
            tapBackArrow()
            waitForHome()
        }
    }

    @Test
    fun systemBackThenOpenAnotherCategoryRepeatedly() {
        waitForHome()
        repeat(4) { round ->
            openCategory("Add / Sub", "Addition & Subtraction")
            pressSystemBack()
            waitForHome()

            openCategory("Basic ×", "Basic Multiplication")
            pressSystemBack()
            waitForHome()

            if (round % 2 == 0) {
                openCategory("Estimate", "Guesstimation")
            } else {
                openCategory("Convert", "Imperial ↔ Metric Conversions")
            }
            pressSystemBack()
            waitForHome()
        }
    }

    @Test
    fun systemBackThenReopenTheSameCategory() {
        waitForHome()
        repeat(3) {
            openCategory("Add / Sub", "Addition & Subtraction")
            pressSystemBack()
            waitForHome()
        }
        openCategory("Add / Sub", "Addition & Subtraction")
    }

    @Test
    fun mixedBackArrowAndSystemBackKeepHomeInteractive() {
        waitForHome()
        openCategory("Squares", "Squaring & Cubes")
        tapBackArrow()
        waitForHome()
        openCategory("2-by-2", "Intermediate Multiplication")
        pressSystemBack()
        waitForHome()
        openCategory("Add / Sub", "Addition & Subtraction")
        tapBackArrow()
        waitForHome()
        openCategory("Basic ×", "Basic Multiplication")
    }

    private fun waitForHome() {
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Practice").assertIsDisplayed()
        composeRule.onNodeWithText("MENTAL MATH").assertIsDisplayed()
        composeRule.onNodeWithText("Add / Sub").assertIsDisplayed()
    }

    private fun openCategory(tile: String, lobbyTitle: String) {
        composeRule.onNodeWithText(tile).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(lobbyTitle).assertIsDisplayed()
    }

    private fun tapBackArrow() {
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitForIdle()
    }

    private fun pressSystemBack() {
        composeRule.runOnUiThread {
            (composeRule.activity as ComponentActivity).onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
    }
}
