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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.ui.components.AppTextField
import com.rabitar.app.ui.components.BackNavButton
import com.rabitar.app.ui.components.PrimaryButton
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

private val LoginBg = Color(0xFF141414)
private val LoginCard = Color(0xFF1E1E1E)
private val LoginElevated = Color(0xFF262626)
private val LoginDivider = Color(0xFF2A2A2A)
private val LoginAccent = Color(0xFFF2F2ED)
private val LoginTextPrimary = Color(0xFFF5F5F0)
private val LoginTextSecondary = Color(0xFF9A9A95)

@Composable
fun SignUpScreen(
    onBack: () -> Unit,
    onSignUpSuccess: (fullName: String, email: String, phone: String) -> Unit,
    onSkip: (() -> Unit)? = null,
    initialAuthMethod: AuthMethod? = null
) {
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current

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

    RabitarTheme(darkTheme = true) {
        val colors = MaterialTheme.colorScheme
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(LoginBg)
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
                    // Hopin-style Login Screen
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(LoginBg)
                    ) {
                        // Top ~58%: 3-column staggered vertical grid of rounded-square tiles (20.dp radius)
                        StaggeredShowcaseGrid(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.62f)
                                .align(Alignment.TopCenter)
                                .clipToBounds()
                        )

                        // Bottom smooth vertical dark gradient scrim + Auth actions
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0.0f to Color.Transparent,
                                            0.18f to LoginBg.copy(alpha = 0.84f),
                                            0.34f to LoginBg,
                                            1.0f to LoginBg
                                        )
                                    )
                                )
                                .navigationBarsPadding()
                                .padding(horizontal = 20.dp)
                                .padding(top = 52.dp, bottom = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Small Rabitar icon + wordmark
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(LoginElevated)
                                        .border(1.dp, LoginDivider, RoundedCornerShape(7.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "R",
                                        color = LoginTextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                }
                                Text(
                                    text = "Rabitar",
                                    color = LoginTextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Text(
                                text = "Get hired\nat Godspeed.",
                                color = LoginTextPrimary,
                                fontSize = 30.sp,
                                lineHeight = 36.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.4).sp,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )

                            // Full-width off-white "Continue with Google" pill (48.dp height, Google 'G' icon)
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSignUpSuccess(
                                        JobRepository.userProfile.name,
                                        JobRepository.userProfile.email,
                                        JobRepository.userProfile.phone
                                    )
                                },
                                shape = PillShape,
                                color = LoginAccent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(LoginBg.copy(alpha = 0.08f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "G",
                                            color = LoginBg,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Continue with Google",
                                        color = LoginBg,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            // Dark tonal "Continue with WhatsApp" pill (48.dp height, subtle border, WhatsApp icon)
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    JobRepository.isWhatsAppConnected = true
                                    onSignUpSuccess(
                                        JobRepository.userProfile.name,
                                        JobRepository.userProfile.email,
                                        JobRepository.userProfile.phone
                                    )
                                },
                                shape = PillShape,
                                color = LoginElevated,
                                border = BorderStroke(1.dp, LoginDivider),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ChatBubbleOutline,
                                        contentDescription = null,
                                        tint = LoginTextPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Continue with WhatsApp",
                                        color = LoginTextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            // Centered underlined text link: "Sign in with email"
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectMethod(AuthMethod.Email) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Sign in with email",
                                    color = LoginTextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    textDecoration = TextDecoration.Underline
                                )
                            }

                            // Muted footer
                            Text(
                                text = "By continuing you agree to our Terms and Privacy Policy.",
                                color = LoginTextSecondary,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp)
                            )
                        }
                    }
                } else {
                    // Email / Complete Profile Step
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(LoginBg)
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .verticalScroll(rememberScrollState())
                            .imePadding()
                            .padding(horizontal = Spacing.xl, vertical = Spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(Spacing.lg)
                    ) {
                        AuthTopBar(
                            onBack = { returnToAuthGate() },
                            onSkip = onSkip?.let { skip ->
                                {
                                    focusManager.clearFocus()
                                    clearErrors()
                                    skip()
                                }
                            }
                        )

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                        ) {
                            Text(
                                text = "Complete profile",
                                style = MaterialTheme.typography.headlineSmall,
                                color = LoginTextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Sign in with your email to personalize matches and outreach.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = LoginTextSecondary,
                                textAlign = TextAlign.Center
                            )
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
                                )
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
                                                    contentDescription = if (showPassword) "Hide password" else "Show password",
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
}

private sealed interface ShowcaseTileKind {
    data class Company(val label: String, val mono: String) : ShowcaseTileKind
    data class Symbol(val icon: ImageVector, val caption: String) : ShowcaseTileKind
    data object OfficeArt : ShowcaseTileKind
}

@Composable
private fun StaggeredShowcaseGrid(modifier: Modifier = Modifier) {
    val col1 = listOf(
        ShowcaseTileKind.Company("Stripe", "S"),
        ShowcaseTileKind.OfficeArt,
        ShowcaseTileKind.Symbol(Icons.Outlined.Terminal, "Backend"),
        ShowcaseTileKind.Company("Figma", "F")
    )
    val col2 = listOf(
        ShowcaseTileKind.Symbol(Icons.Outlined.WorkOutline, "Remote"),
        ShowcaseTileKind.Company("Linear", "L"),
        ShowcaseTileKind.Company("Razorpay", "R"),
        ShowcaseTileKind.OfficeArt
    )
    val col3 = listOf(
        ShowcaseTileKind.Company("Notion", "N"),
        ShowcaseTileKind.Symbol(Icons.Outlined.RocketLaunch, "Startups"),
        ShowcaseTileKind.Company("Vercel", "▲"),
        ShowcaseTileKind.Symbol(Icons.Outlined.Apartment, "Studios")
    )

    Row(
        modifier = modifier
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ShowcaseColumn(items = col1, topOffset = 0.dp, modifier = Modifier.weight(1f))
        ShowcaseColumn(items = col2, topOffset = 28.dp, modifier = Modifier.weight(1f))
        ShowcaseColumn(items = col3, topOffset = 10.dp, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun ShowcaseColumn(
    items: List<ShowcaseTileKind>,
    topOffset: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(top = topOffset),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items.forEach { item ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(LoginCard)
                    .border(1.dp, LoginDivider, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                when (item) {
                    is ShowcaseTileKind.Company -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(LoginElevated),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = item.mono,
                                    color = LoginTextPrimary.copy(alpha = 0.8f),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = item.label,
                                color = LoginTextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    is ShowcaseTileKind.Symbol -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = LoginTextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = item.caption,
                                color = LoginTextSecondary.copy(alpha = 0.85f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    ShowcaseTileKind.OfficeArt -> {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val lineColor = LoginTextPrimary.copy(alpha = 0.08f)
                            val w = size.width
                            val h = size.height
                            drawRect(
                                brush = Brush.radialGradient(
                                    listOf(LoginTextPrimary.copy(alpha = 0.07f), Color.Transparent),
                                    center = Offset(w * 0.7f, h * 0.3f),
                                    radius = w * 0.8f
                                )
                            )
                            drawLine(lineColor, Offset(w * 0.25f, 0f), Offset(w * 0.25f, h), strokeWidth = 1.dp.toPx())
                            drawLine(lineColor, Offset(w * 0.7f, 0f), Offset(w * 0.7f, h), strokeWidth = 1.dp.toPx())
                            drawLine(lineColor, Offset(0f, h * 0.52f), Offset(w, h * 0.52f), strokeWidth = 1.dp.toPx())
                        }
                    }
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
                    style = MaterialTheme.typography.bodyLarge,
                    color = LoginTextSecondary
                )
            }
        }
    }
}

@Preview(name = "Hopin Login", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun SignUpLoginPreview() {
    RabitarTheme(darkTheme = true) {
        SignUpScreen(
            onBack = {},
            onSignUpSuccess = { _, _, _ -> },
            onSkip = {},
            initialAuthMethod = null
        )
    }
}

@Preview(name = "Email Sign In", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun SignUpEmailPreview() {
    RabitarTheme(darkTheme = true) {
        SignUpScreen(
            onBack = {},
            onSignUpSuccess = { _, _, _ -> },
            onSkip = {},
            initialAuthMethod = AuthMethod.Email
        )
    }
}
