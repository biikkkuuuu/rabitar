package com.rabitar.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.rabitar.app.R
import com.rabitar.app.ui.components.PrimaryButton
import com.rabitar.app.ui.theme.CardShape
import com.rabitar.app.ui.theme.RabitarTheme
import com.rabitar.app.ui.theme.Spacing

@Composable
fun OnboardingScreen(onGetStarted: () -> Unit) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.xl, vertical = Spacing.xl),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(Spacing.xl))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = CardShape,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.lg)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(colors.secondary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkOutline,
                        contentDescription = stringResource(R.string.app_name),
                        tint = colors.onSecondary,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            Text(
                text = stringResource(R.string.onboarding_title),
                style = MaterialTheme.typography.displaySmall,
                color = colors.onBackground
            )

            Text(
                text = stringResource(R.string.onboarding_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )

            PrimaryButton(
                text = stringResource(R.string.action_get_started),
                onClick = onGetStarted
            )
        }
    }
}

@Preview(name = "Small Phone", widthDp = 360, heightDp = 640, showBackground = true)
@Composable
private fun OnboardingSmallPreview() {
    RabitarTheme { OnboardingScreen(onGetStarted = {}) }
}

@Preview(name = "Large Phone", widthDp = 412, heightDp = 915, showBackground = true)
@Composable
private fun OnboardingLargePreview() {
    RabitarTheme { OnboardingScreen(onGetStarted = {}) }
}

@Preview(name = "1.5x Font Scale", widthDp = 360, heightDp = 640, fontScale = 1.5f, showBackground = true)
@Composable
private fun OnboardingLargeFontPreview() {
    RabitarTheme { OnboardingScreen(onGetStarted = {}) }
}
