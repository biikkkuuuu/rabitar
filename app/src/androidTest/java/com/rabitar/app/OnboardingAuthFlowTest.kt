package com.rabitar.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rabitar.app.ui.screens.OnboardingScreen
import com.rabitar.app.ui.screens.SignUpScreen
import com.rabitar.app.ui.theme.RabitarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OnboardingAuthFlowTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun onboarding_getStarted_opensAuthGate() {
        var started = false

        composeTestRule.setContent {
            RabitarTheme {
                OnboardingScreen(onGetStarted = { started = true })
            }
        }

        composeTestRule.onNodeWithText("Get started")
            .performScrollTo()
            .performClick()

        assertTrue(started)
    }

    @Test
    fun signUp_emailValidation_blocksEmptyAndAcceptsValidInput() {
        var submittedName: String? = null
        var submittedEmail: String? = null
        var submittedPhone: String? = null

        composeTestRule.setContent {
            RabitarTheme {
                SignUpScreen(
                    onBack = {},
                    onSignUpSuccess = { fullName, email, phone ->
                        submittedName = fullName
                        submittedEmail = email
                        submittedPhone = phone
                    }
                )
            }
        }

        composeTestRule.onNodeWithText("Continue with Email")
            .performScrollTo()
            .performClick()

        composeTestRule.onNodeWithText("Complete profile")
            .performScrollTo()
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Continue")
            .performScrollTo()
            .performClick()

        composeTestRule.onNodeWithText("Enter your full name")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Enter a valid email")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Enter 10-digit mobile number")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Use at least 8 characters")
            .performScrollTo()
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Your full name")
            .performScrollTo()
            .performTextInput("Aarav Test")
        composeTestRule.onNodeWithText("name@email.com")
            .performScrollTo()
            .performTextInput("aarav@example.com")
        composeTestRule.onNodeWithText("10-digit number")
            .performScrollTo()
            .performTextInput("9876543210")
        composeTestRule.onNodeWithText("Minimum 8 characters")
            .performScrollTo()
            .performTextInput("strongpass1")

        composeTestRule.onNodeWithText("Continue")
            .performScrollTo()
            .performClick()

        assertEquals("Aarav Test", submittedName)
        assertEquals("aarav@example.com", submittedEmail)
        assertEquals("9876543210", submittedPhone)
    }

    @Test
    fun signUp_stepTwoBack_returnsToAuthGate() {
        var backCalls = 0

        composeTestRule.setContent {
            RabitarTheme {
                SignUpScreen(
                    onBack = { backCalls++ },
                    onSignUpSuccess = { _, _, _ -> }
                )
            }
        }

        composeTestRule.onNodeWithText("Continue with Email")
            .performScrollTo()
            .performClick()

        composeTestRule.onNodeWithText("Complete profile")
            .performScrollTo()
            .assertIsDisplayed()

        composeTestRule.onNodeWithContentDescription("Back")
            .performScrollTo()
            .performClick()

        composeTestRule.onNodeWithText("Continue with Google")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Continue with Phone")
            .performScrollTo()
            .assertIsDisplayed()

        assertEquals(0, backCalls)
    }
}
