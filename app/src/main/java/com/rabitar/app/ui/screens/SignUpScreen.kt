package com.rabitar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.rabitar.app.R
import com.rabitar.app.ui.components.AppIconTile
import com.rabitar.app.ui.components.AppTextField
import com.rabitar.app.ui.components.PrimaryButton
import com.rabitar.app.ui.components.SecondaryButton
import com.rabitar.app.ui.components.SegmentedPillBar
import com.rabitar.app.ui.theme.RabitarTheme
import com.rabitar.app.ui.theme.Spacing

private val EmailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
private val PhoneRegex = Regex("^[0-9]{10}$")

@Composable
fun SignUpScreen(
    onBack: () -> Unit,
    onSignUpSuccess: (fullName: String, email: String, phone: String) -> Unit,
    onSkip: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current

    var authTab by remember { mutableIntStateOf(0) } // 0 = Register, 1 = Sign In
    val isRegister = authTab == 0

    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }

    fun submit() {
        focusManager.clearFocus()
        val trimmedName = fullName.trim()
        val trimmedEmail = email.trim()
        val digitsPhone = phone.filter { it.isDigit() }

        val nextNameError = if (isRegister && trimmedName.length < 2) "Enter your full name" else null
        val nextEmailError = if (!EmailRegex.matches(trimmedEmail)) "Enter a valid email" else null
        val nextPhoneError = if (isRegister && !PhoneRegex.matches(digitsPhone)) "Enter 10-digit mobile number" else null
        val nextPasswordError = if (password.length < 8) "Use at least 8 characters" else null

        nameError = nextNameError
        emailError = nextEmailError
        phoneError = nextPhoneError
        passwordError = nextPasswordError

        if (
            nextNameError == null &&
            nextEmailError == null &&
            nextPhoneError == null &&
            nextPasswordError == null
        ) {
            val resolvedName = if (isRegister) trimmedName else trimmedEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
            onSignUpSuccess(resolvedName, trimmedEmail, digitsPhone)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = Spacing.xl, vertical = Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconTile(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack
            )
            if (onSkip != null) {
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(
                        text = "Skip",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(colors.secondary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.WorkOutline,
                    contentDescription = stringResource(R.string.app_name),
                    tint = colors.onSecondary,
                    modifier = Modifier.size(26.dp)
                )
            }

            Text(
                text = if (isRegister) "Create account" else "Welcome back",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onBackground,
                textAlign = TextAlign.Center
            )
        }

        SegmentedPillBar(
            labels = listOf("Register", "Sign In"),
            selectedIndex = authTab,
            onSelect = {
                authTab = it
                nameError = null
                emailError = null
                phoneError = null
                passwordError = null
            }
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            if (isRegister) {
                AppTextField(
                    value = fullName,
                    onValueChange = {
                        fullName = it
                        if (nameError != null) nameError = null
                    },
                    label = "Full name",
                    placeholder = "Vikash Rana",
                    errorMessage = nameError,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    )
                )
            }

            AppTextField(
                value = email,
                onValueChange = {
                    email = it
                    if (emailError != null) emailError = null
                },
                label = "Email",
                placeholder = "you@domain.com",
                errorMessage = emailError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                )
            )

            if (isRegister) {
                AppTextField(
                    value = phone,
                    onValueChange = { input ->
                        val filtered = input.filter { it.isDigit() }.take(10)
                        phone = filtered
                        if (phoneError != null) phoneError = null
                    },
                    label = "Mobile number",
                    placeholder = "9876543210",
                    errorMessage = phoneError,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Next
                    )
                )
            }

            AppTextField(
                value = password,
                onValueChange = {
                    password = it
                    if (passwordError != null) passwordError = null
                },
                label = "Password",
                placeholder = "Minimum 8 characters",
                errorMessage = passwordError,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(
                        onClick = { showPassword = !showPassword },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (showPassword) "Hide password" else "Show password",
                            tint = colors.onSurfaceVariant
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { submit() })
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            PrimaryButton(
                text = if (isRegister) "Register & continue" else "Sign in",
                onClick = { submit() }
            )

            SecondaryButton(
                text = "Continue with Google",
                onClick = {
                    onSignUpSuccess(
                        fullName.trim().ifBlank { "Vikash Rana" },
                        email.trim().ifBlank { "vikash@rabitar.app" },
                        phone.trim()
                    )
                }
            )
        }
    }
}

@Preview(name = "Small Phone", widthDp = 360, heightDp = 640, showBackground = true)
@Composable
private fun SignUpSmallPhonePreview() {
    RabitarTheme {
        SignUpScreen(onBack = {}, onSignUpSuccess = { _, _, _ -> })
    }
}

@Preview(name = "Large Phone", widthDp = 412, heightDp = 915, showBackground = true)
@Composable
private fun SignUpLargePhonePreview() {
    RabitarTheme {
        SignUpScreen(onBack = {}, onSignUpSuccess = { _, _, _ -> })
    }
}

@Preview(name = "1.5x Font Scale", widthDp = 360, heightDp = 640, fontScale = 1.5f, showBackground = true)
@Composable
private fun SignUpLargeFontPreview() {
    RabitarTheme {
        SignUpScreen(onBack = {}, onSignUpSuccess = { _, _, _ -> })
    }
}
