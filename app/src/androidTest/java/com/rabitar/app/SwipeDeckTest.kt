package com.rabitar.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rabitar.app.data.model.Job
import com.rabitar.app.ui.components.SwipeableJobDeck
import com.rabitar.app.ui.theme.RabitarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SwipeDeckTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val sampleJobs = listOf(
        Job(
            id = "j1",
            title = "Junior Android Engineer",
            company = "Acme Corp",
            level = "Junior",
            type = "Full-time",
            location = "Bengaluru, India",
            regionTag = "India",
            countryFormat = "India",
            salary = "INR 12 LPA"
        ),
        Job(
            id = "j2",
            title = "Kotlin Developer",
            company = "Globex",
            level = "Mid",
            type = "Full-time",
            location = "Remote",
            regionTag = "Global",
            globalPerk = "Remote",
            countryFormat = "EU",
            salary = "EUR 58k"
        )
    )

    @Test
    fun swipeRight_triggersMatchCallback() {
        var matchedId: String? = null

        composeTestRule.setContent {
            RabitarTheme {
                SwipeableJobDeck(
                    jobs = sampleJobs,
                    activeFillingJobId = null,
                    onSwipeMatch = { matchedId = it.id },
                    onSwipeSkip = {},
                    onShowLink = {},
                    onReferral = {},
                    onResetDeck = {}
                )
            }
        }

        composeTestRule.onRoot().performTouchInput {
            swipeRight(startX = width * 0.2f, endX = width * 0.95f)
        }

        composeTestRule.waitUntil(timeoutMillis = 2000) {
            matchedId != null
        }

        assertEquals("j1", matchedId)
    }

    @Test
    fun swipeLeft_triggersSkipCallback() {
        var skippedId: String? = null

        composeTestRule.setContent {
            RabitarTheme {
                SwipeableJobDeck(
                    jobs = sampleJobs,
                    activeFillingJobId = null,
                    onSwipeMatch = {},
                    onSwipeSkip = { skippedId = it.id },
                    onShowLink = {},
                    onReferral = {},
                    onResetDeck = {}
                )
            }
        }

        composeTestRule.onRoot().performTouchInput {
            swipeLeft(startX = width * 0.8f, endX = width * 0.05f)
        }

        composeTestRule.waitUntil(timeoutMillis = 2000) {
            skippedId != null
        }

        assertEquals("j1", skippedId)
    }

    @Test
    fun autoApplyButton_triggersMatch() {
        var matchedId: String? = null

        composeTestRule.setContent {
            RabitarTheme {
                SwipeableJobDeck(
                    jobs = sampleJobs,
                    activeFillingJobId = null,
                    onSwipeMatch = { matchedId = it.id },
                    onSwipeSkip = {},
                    onShowLink = {},
                    onReferral = {},
                    onResetDeck = {}
                )
            }
        }

        // Top draggable card is composed after the peeking next card.
        composeTestRule.onAllNodesWithText("Auto apply")
            .onLast()
            .performClick()

        assertEquals("j1", matchedId)
    }

    @Test
    fun emptyDeck_showsAllCaughtUpAndReset() {
        var resetClicked = false

        composeTestRule.setContent {
            RabitarTheme {
                SwipeableJobDeck(
                    jobs = emptyList(),
                    activeFillingJobId = null,
                    onSwipeMatch = {},
                    onSwipeSkip = {},
                    onShowLink = {},
                    onReferral = {},
                    onResetDeck = { resetClicked = true }
                )
            }
        }

        composeTestRule.onNodeWithText("All caught up").assertIsDisplayed()
        composeTestRule.onNodeWithText("Reset deck")
            .assertIsDisplayed()
            .performClick()

        assertTrue(resetClicked)
    }
}
