package com.rabitar.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.rabitar.app.ui.components.AppTextField
import com.rabitar.app.ui.components.BackNavButton
import com.rabitar.app.ui.components.PrimaryButton
import com.rabitar.app.ui.components.SecondaryButton
import com.rabitar.app.ui.theme.PillShape
import com.rabitar.app.ui.theme.RabitarTheme
import com.rabitar.app.ui.theme.Spacing

enum class AuthMethod {
    Google,
    Phone,
    Email
}

private val EmailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
private val PhoneRegex = Regex("^[0-9]{10}$")
private val OtpRegex = Regex("^[0-9]{6}$")

@Composable
fun SignUpScreen(
    onBack: () -> Unit,
    onSignUpSuccess: (fullName: String, email: String, phone: String) -> Unit,
    onSkip: (() -> Unit)? = null,
    initialAuthMethod: AuthMethod? = null
) {
    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current

    var selectedMethod by rememberSaveable { mutableStateOf(initialAuthMethod) }
    var fullName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var otpCode by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var otpError by remember { mutableStateOf<String?>(null) }

    fun clearErrors() {
        nameError = null
        emailError = null
        phoneError = null
        passwordError = null
        otpError = null
    }

    fun selectMethod(method: AuthMethod) {
        focusManager.clearFocus()
        clearErrors()
        fullName = ""
        email = ""
        phone = ""
        password = ""
        otpCode = ""
        showPassword = false
        selectedMethod = method
    }

    val handleSkip: (() -> Unit)? = onSkip?.let { skip ->
        {
            focusManager.clearFocus()
            clearErrors()
            fullName = ""
            email = ""
            phone = ""
            password = ""
            otpCode = ""
            showPassword = false
            skip()
        }
    }

    fun returnToAuthGate() {
        focusManager.clearFocus()
        clearErrors()
        selectedMethod = null
    }

    fun submit(method: AuthMethod) {
        focusManager.clearFocus()
        val trimmedName = fullName.trim()
        val trimmedEmail = email.trim()
        val digitsPhone = phone.filter { it.isDigit() }
        val digitsOtp = otpCode.filter { it.isDigit() }

        val nextNameError = if (trimmedName.length < 2) "Enter your full name" else null
        val nextEmailError = if (!EmailRegex.matches(trimmedEmail)) "Enter a valid email" else null
        val nextPhoneError = if (!PhoneRegex.matches(digitsPhone)) "Enter 10-digit mobile number" else null
        val nextPasswordError = if (method == AuthMethod.Email && password.length < 8) {
            "Use at least 8 characters"
        } else {
            null
        }
        val nextOtpError = if (method == AuthMethod.Phone && !OtpRegex.matches(digitsOtp)) {
            "Enter 6-digit OTP code"
        } else {
            null
        }

        nameError = nextNameError
        emailError = nextEmailError
        phoneError = nextPhoneError
        passwordError = nextPasswordError
        otpError = nextOtpError

        if (
            nextNameError == null &&
            nextEmailError == null &&
            nextPhoneError == null &&
            nextPasswordError == null &&
            nextOtpError == null
        ) {
            onSignUpSuccess(trimmedName, trimmedEmail, digitsPhone)
        }
    }

    BackHandler(enabled = selectedMethod != null) {
        returnToAuthGate()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        AnimatedContent(
            targetState = selectedMethod,
            transitionSpec = {
                when {
                    initialState == null && targetState != null -> {
                        (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 6 } +
                            fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -it / 8 } +
                                fadeOut(tween(140)))
                    }
                    initialState != null && targetState == null -> {
                        (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it / 6 } +
                            fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { it / 8 } +
                                fadeOut(tween(140)))
                    }
                    else -> fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                }
            },
            label = "authStep"
        ) { method ->
            if (method == null) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.background)
                        .imePadding()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .heightIn(min = maxHeight)
                            .padding(horizontal = Spacing.xl, vertical = Spacing.lg),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        AuthTopBar(
                            onBack = { if (selectedMethod == null) onBack() },
                            onSkip = handleSkip
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = Spacing.xxl),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Spacing.md)
                        ) {
                            RabitarBadge()
                            Text(
                                text = "Get started",
                                style = MaterialTheme.typography.headlineSmall,
                                color = colors.onBackground,
                                textAlign = TextAlign.Center
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = Spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(Spacing.md)
                        ) {
                            PrimaryButton(
                                text = "Continue with Google",
                                onClick = { selectMethod(AuthMethod.Google) }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                            ) {
                                HorizontalDivider(
                                    modifier = Modifier.weight(1f),
                                    thickness = 1.dp,
                                    color = colors.outline
                                )
                                Text(
                                    text = "or",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSurfaceVariant
                                )
                                HorizontalDivider(
                                    modifier = Modifier.weight(1f),
                                    thickness = 1.dp,
                                    color = colors.outline
                                )
                            }
                            SecondaryButton(
                                text = "Continue with Phone",
                                onClick = { selectMethod(AuthMethod.Phone) }
                            )
                            SecondaryButton(
                                text = "Continue with Email",
                                onClick = { selectMethod(AuthMethod.Email) }
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.background)
                        .verticalScroll(rememberScrollState())
                        .imePadding()
                        .padding(horizontal = Spacing.xl, vertical = Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.lg)
                ) {
                    AuthTopBar(onBack = { returnToAuthGate() }, onSkip = handleSkip)

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        RabitarBadge()
                        Text(
                            text = "Complete profile",
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Box(
                            modifier = Modifier
                                .clip(PillShape)
                                .background(colors.surfaceVariant)
                                .padding(horizontal = Spacing.md, vertical = Spacing.xs),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = method.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        AppTextField(
                            value = fullName,
                            onValueChange = {
                                fullName = it
                                if (nameError != null) nameError = null
                            },
                            label = "Full name",
                            placeholder = "Your full name",
                            errorMessage = nameError,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            )
                        )

                        AppTextField(
                            value = email,
                            onValueChange = {
                                email = it
                                if (emailError != null) emailError = null
                            },
                            label = "Email",
                            placeholder = "name@email.com",
                            errorMessage = emailError,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            )
                        )

                        AppTextField(
                            value = phone,
                            onValueChange = { input ->
                                phone = input.filter { it.isDigit() }.take(10)
                                if (phoneError != null) phoneError = null
                            },
                            label = "Mobile number",
                            placeholder = "10-digit number",
                            errorMessage = phoneError,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Phone,
                                imeAction = if (method == AuthMethod.Google) ImeAction.Done else ImeAction.Next
                            ),
                            keyboardActions = if (method == AuthMethod.Google) {
                                KeyboardActions(onDone = { submit(method) })
                            } else {
                                KeyboardActions.Default
                            }
                        )

                        when (method) {
                            AuthMethod.Email -> {
                                AppTextField(
                                    value = password,
                                    onValueChange = {
                                        password = it
                                        if (passwordError != null) passwordError = null
                                    },
                                    label = "Password",
                                    placeholder = "Minimum 8 characters",
                                    errorMessage = passwordError,
                                    visualTransformation = if (showPassword) {
                                        VisualTransformation.None
                                    } else {
                                        PasswordVisualTransformation()
                                    },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { showPassword = !showPassword },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (showPassword) {
                                                    Icons.Rounded.VisibilityOff
                                                } else {
                                                    Icons.Rounded.Visibility
                                                },
                                                contentDescription = if (showPassword) {
                                                    "Hide password"
                                                } else {
                                                    "Show password"
                                                },
                                                tint = colors.onSurfaceVariant
                                            )
                                        }
                                    },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { submit(method) })
                                )
                            }

                            AuthMethod.Phone -> {
                                AppTextField(
                                    value = otpCode,
                                    onValueChange = { input ->
                                        otpCode = input.filter { it.isDigit() }.take(6)
                                        if (otpError != null) otpError = null
                                    },
                                    label = "OTP code",
                                    placeholder = "6-digit code",
                                    errorMessage = otpError,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { submit(method) })
                                )
                            }

                            AuthMethod.Google -> Unit
                        }
                    }

                    PrimaryButton(
                        text = "Continue",
                        onClick = { submit(method) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthTopBar(
    onBack: () -> Unit,
    onSkip: (() -> Unit)?
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BackNavButton(onClick = onBack)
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
}

@Composable
private fun RabitarBadge() {
    val colors = MaterialTheme.colorScheme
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
}

@Preview(name = "Small Phone", widthDp = 360, heightDp = 640, showBackground = true)
@Composable
private fun SignUpSmallPhonePreview() {
    RabitarTheme {
        SignUpScreen(
            onBack = {},
            onSignUpSuccess = { _, _, _ -> },
            onSkip = {},
            initialAuthMethod = null
        )
    }
}

@Preview(name = "Large Phone", widthDp = 412, heightDp = 915, showBackground = true)
@Composable
private fun SignUpLargePhonePreview() {
    RabitarTheme {
        SignUpScreen(
            onBack = {},
            onSignUpSuccess = { _, _, _ -> },
            onSkip = {},
            initialAuthMethod = AuthMethod.Email
        )
    }
}

@Preview(name = "1.5x Font Scale", widthDp = 360, heightDp = 640, fontScale = 1.5f, showBackground = true)
@Composable
private fun SignUpLargeFontPreview() {
    RabitarTheme {
        SignUpScreen(
            onBack = {},
            onSignUpSuccess = { _, _, _ -> },
            onSkip = {},
            initialAuthMethod = AuthMethod.Email
        )
    }
}
