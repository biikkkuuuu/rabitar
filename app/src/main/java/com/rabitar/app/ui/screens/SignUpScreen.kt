package com.rabitar.app.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabitar.app.R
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
private val LoginElevated = Color(0xFF262626)
private val LoginDivider = Color(0xFF2A2A2A)
private val LoginAccent = Color(0xFFF2F2ED)
private val LoginTextPrimary = Color(0xFFF5F5F0)
private val LoginTextSecondary = Color(0xFF9A9A95)
private val HalftoneTileBg = Color(0xFFF5F5F0)
private val HalftoneDotColor = Color(0xFF1A1A1A)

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
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(LoginBg)
                    ) {
                        // Top ~62% 3-column infinite vertical marquee of 14 halftone brand logos + real office photos
                        StaggeredShowcaseGrid(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.62f)
                                .align(Alignment.TopCenter)
                                .clipToBounds()
                        )

                        // Bottom smooth vertical dark gradient scrim fading cleanly above the Rabitar brand mark
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0.0f to Color.Transparent,
                                            0.08f to LoginBg.copy(alpha = 0.78f),
                                            0.16f to LoginBg,
                                            1.0f to LoginBg
                                        )
                                    )
                                )
                                .navigationBarsPadding()
                                .padding(horizontal = 22.dp)
                                .padding(top = 64.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                text = "Your next role\non autopilot.",
                                color = LoginTextPrimary,
                                fontSize = 30.sp,
                                lineHeight = 36.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.4).sp,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )

                            // Full-width off-white "Continue with Google" pill with multi-color Google 'G' vector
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
                                    Image(
                                        painter = painterResource(R.drawable.ic_google_g),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Continue with Google",
                                        color = LoginBg,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            // Dark tonal "Continue with WhatsApp" pill with official #25D366 WhatsApp vector icon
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
                                    Image(
                                        painter = painterResource(R.drawable.ic_whatsapp),
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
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
    data class Logo(@DrawableRes val resId: Int, val invert: Boolean = false) : ShowcaseTileKind
    data class Photo(@DrawableRes val resId: Int) : ShowcaseTileKind
}

@Composable
private fun StaggeredShowcaseGrid(modifier: Modifier = Modifier) {
    val col1 = remember {
        listOf(
            ShowcaseTileKind.Logo(R.drawable.logo_google),
            ShowcaseTileKind.Photo(R.drawable.photo_tile_campus),
            ShowcaseTileKind.Logo(R.drawable.logo_myntra),
            ShowcaseTileKind.Logo(R.drawable.logo_oracle),
            ShowcaseTileKind.Logo(R.drawable.logo_apple, invert = true),
            ShowcaseTileKind.Logo(R.drawable.logo_jiomart)
        )
    }
    val col2 = remember {
        listOf(
            ShowcaseTileKind.Logo(R.drawable.logo_paytm),
            ShowcaseTileKind.Logo(R.drawable.logo_microsoft),
            ShowcaseTileKind.Photo(R.drawable.photo_tile_desk),
            ShowcaseTileKind.Logo(R.drawable.logo_nvidia),
            ShowcaseTileKind.Logo(R.drawable.logo_flipkart),
            ShowcaseTileKind.Logo(R.drawable.logo_asus),
            ShowcaseTileKind.Logo(R.drawable.logo_tcs)
        )
    }
    val col3 = remember {
        listOf(
            ShowcaseTileKind.Logo(R.drawable.logo_swiggy),
            ShowcaseTileKind.Logo(R.drawable.logo_facebook),
            ShowcaseTileKind.Logo(R.drawable.logo_infosys),
            ShowcaseTileKind.Logo(R.drawable.logo_instamart),
            ShowcaseTileKind.Logo(R.drawable.logo_blinkit),
            ShowcaseTileKind.Photo(R.drawable.photo_tile_lounge),
            ShowcaseTileKind.Logo(R.drawable.logo_capgemini)
        )
    }

    Row(
        modifier = modifier
            .statusBarsPadding()
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MarqueeShowcaseColumn(
            items = col1,
            scrollUp = true,
            durationMillis = 22_000,
            initialPhase = 0f,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
        MarqueeShowcaseColumn(
            items = col2,
            scrollUp = false,
            durationMillis = 26_000,
            initialPhase = 0.05f,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
        MarqueeShowcaseColumn(
            items = col3,
            scrollUp = true,
            durationMillis = 24_000,
            initialPhase = 0.025f,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
    }
}

@Composable
private fun MarqueeShowcaseColumn(
    items: List<ShowcaseTileKind>,
    scrollUp: Boolean,
    durationMillis: Int,
    initialPhase: Float,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val spacing = 10.dp
    val spacingPx = with(density) { spacing.roundToPx() }
    var cycleHeightPx by remember { mutableIntStateOf(0) }

    val infiniteTransition = rememberInfiniteTransition(label = "marqueeColumn")
    val rawProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "marqueeProgress"
    )
    val progress = (rawProgress + initialPhase) % 1f

    Box(modifier = modifier.clipToBounds()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(align = Alignment.Top, unbounded = true)
                .graphicsLayer {
                    if (cycleHeightPx > 0) {
                        translationY = if (scrollUp) {
                            -progress * cycleHeightPx
                        } else {
                            -(1f - progress) * cycleHeightPx
                        }
                    }
                },
            verticalArrangement = Arrangement.spacedBy(spacing)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { cycleHeightPx = it.height + spacingPx },
                verticalArrangement = Arrangement.spacedBy(spacing)
            ) {
                items.forEach { ShowcaseTileItem(it) }
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing)
            ) {
                items.forEach { ShowcaseTileItem(it) }
            }
        }
    }
}

@Composable
private fun ShowcaseTileItem(item: ShowcaseTileKind) {
    val shape = RoundedCornerShape(20.dp)
    when (item) {
        is ShowcaseTileKind.Logo -> {
            HalftoneLogoTile(
                logoRes = item.resId,
                invert = item.invert,
                modifier = Modifier.fillMaxWidth()
            )
        }
        is ShowcaseTileKind.Photo -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(shape)
                    .background(LoginElevated)
            ) {
                Image(
                    painter = painterResource(item.resId),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.14f))
                )
            }
        }
    }
}

@Composable
private fun HalftoneLogoTile(
    @DrawableRes logoRes: Int,
    modifier: Modifier = Modifier,
    invert: Boolean = false,
    gridSize: Int = 28
) {
    val context = LocalContext.current
    val gridPixels = remember(logoRes, invert, gridSize) {
        val decoded = BitmapFactory.decodeResource(context.resources, logoRes) ?: return@remember null
        val srcW = decoded.width
        val srcH = decoded.height
        val rawPixels = IntArray(srcW * srcH)
        decoded.getPixels(rawPixels, 0, srcW, 0, 0, srcW, srcH)

        // Auto-detect solid colored background logos (e.g., Swiggy orange background + white pin/wordmark)
        val corners = intArrayOf(
            rawPixels[0],
            rawPixels[(srcW - 1).coerceAtLeast(0)],
            rawPixels[((srcH - 1).coerceAtLeast(0)) * srcW],
            rawPixels[((srcH - 1).coerceAtLeast(0)) * srcW + (srcW - 1).coerceAtLeast(0)]
        )
        val isColoredBgLogo = !invert && corners.count { argb ->
            val a = android.graphics.Color.alpha(argb) / 255f
            val r = android.graphics.Color.red(argb)
            val g = android.graphics.Color.green(argb)
            val b = android.graphics.Color.blue(argb)
            val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
            a >= 0.8f && lum < 0.82f
        } >= 3

        val sourceBitmap: Bitmap = if (isColoredBgLogo) {
            val normalized = IntArray(rawPixels.size)
            for (i in rawPixels.indices) {
                val argb = rawPixels[i]
                val a = android.graphics.Color.alpha(argb) / 255f
                val r = android.graphics.Color.red(argb)
                val g = android.graphics.Color.green(argb)
                val b = android.graphics.Color.blue(argb)
                val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                if (a >= 0.2f && lum > 0.78f) {
                    val fgAlpha = (((lum - 0.74f) / 0.26f) * 255f).toInt().coerceIn(0, 255)
                    normalized[i] = android.graphics.Color.argb(fgAlpha, 26, 26, 26)
                } else {
                    normalized[i] = android.graphics.Color.TRANSPARENT
                }
            }
            Bitmap.createBitmap(normalized, srcW, srcH, Bitmap.Config.ARGB_8888)
        } else {
            decoded
        }

        val scanPixels = IntArray(srcW * srcH)
        sourceBitmap.getPixels(scanPixels, 0, srcW, 0, 0, srcW, srcH)

        var minX = srcW
        var minY = srcH
        var maxX = -1
        var maxY = -1
        for (y in 0 until srcH) {
            val rowOffset = y * srcW
            for (x in 0 until srcW) {
                val argb = scanPixels[rowOffset + x]
                val alpha = android.graphics.Color.alpha(argb) / 255f
                if (alpha >= 0.2f) {
                    val r = android.graphics.Color.red(argb)
                    val g = android.graphics.Color.green(argb)
                    val b = android.graphics.Color.blue(argb)
                    val luminance = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                    val isForeground = if (invert) luminance >= 0.25f else luminance <= 0.92f
                    if (isForeground) {
                        if (x < minX) minX = x
                        if (x > maxX) maxX = x
                        if (y < minY) minY = y
                        if (y > maxY) maxY = y
                    }
                }
            }
        }
        if (maxX < minX || maxY < minY) {
            minX = 0
            minY = 0
            maxX = (srcW - 1).coerceAtLeast(0)
            maxY = (srcH - 1).coerceAtLeast(0)
        }

        val contentW = (maxX - minX + 1).coerceAtLeast(1)
        val contentH = (maxY - minY + 1).coerceAtLeast(1)
        val stageSize = gridSize * 4
        val scale = minOf(stageSize.toFloat() / contentW, stageSize.toFloat() / contentH)
        val dstW = contentW * scale
        val dstH = contentH * scale
        val dstLeft = (stageSize - dstW) / 2f
        val dstTop = (stageSize - dstH) / 2f

        val stage4x = Bitmap.createBitmap(stageSize, stageSize, Bitmap.Config.ARGB_8888)
        val androidCanvas = android.graphics.Canvas(stage4x)
        if (invert) {
            androidCanvas.drawColor(android.graphics.Color.BLACK)
        }
        val paint = android.graphics.Paint(
            android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG
        )
        androidCanvas.drawBitmap(
            sourceBitmap,
            android.graphics.Rect(minX, minY, maxX + 1, maxY + 1),
            android.graphics.RectF(dstLeft, dstTop, dstLeft + dstW, dstTop + dstH),
            paint
        )
        val stage2x = Bitmap.createScaledBitmap(stage4x, gridSize * 2, gridSize * 2, true)
        val scaledBitmap = Bitmap.createScaledBitmap(stage2x, gridSize, gridSize, true)

        val sampled = IntArray(gridSize * gridSize)
        scaledBitmap.getPixels(sampled, 0, gridSize, 0, 0, gridSize, gridSize)
        stage4x.recycle()
        stage2x.recycle()
        scaledBitmap.recycle()
        if (sourceBitmap !== decoded) {
            sourceBitmap.recycle()
        }
        decoded.recycle()
        sampled
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(20.dp))
            .background(HalftoneTileBg)
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val side = minOf(size.width, size.height)
            val cellSize = side / gridSize
            val offsetX = (size.width - side) / 2f
            val offsetY = (size.height - side) / 2f
            val maxRadius = cellSize * 0.45f
            val bgDotColor = HalftoneDotColor.copy(alpha = 0.04f)
            val bgDotRadius = maxRadius * 0.35f

            for (y in 0 until gridSize) {
                val rowOffset = y * gridSize
                val cy = offsetY + (y + 0.5f) * cellSize
                for (x in 0 until gridSize) {
                    val cx = offsetX + (x + 0.5f) * cellSize
                    val pixel = gridPixels?.get(rowOffset + x) ?: 0
                    val alpha = android.graphics.Color.alpha(pixel) / 255f
                    val r = android.graphics.Color.red(pixel)
                    val g = android.graphics.Color.green(pixel)
                    val b = android.graphics.Color.blue(pixel)
                    val luminance = (0.299f * r + 0.587f * g + 0.114f * b) / 255f

                    val isBackground = if (invert) {
                        alpha < 0.2f || luminance < 0.25f
                    } else {
                        alpha < 0.2f || luminance > 0.92f
                    }

                    if (isBackground) {
                        drawCircle(
                            color = bgDotColor,
                            radius = bgDotRadius,
                            center = Offset(cx, cy)
                        )
                    } else {
                        val rawStrength = if (invert) {
                            luminance * alpha
                        } else {
                            (1f - luminance * 0.65f) * alpha
                        }
                        val factor = rawStrength.coerceIn(0.62f, 1f)
                        drawCircle(
                            color = HalftoneDotColor,
                            radius = maxRadius * factor,
                            center = Offset(cx, cy)
                        )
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
