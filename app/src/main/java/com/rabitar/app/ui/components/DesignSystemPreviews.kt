package com.rabitar.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.rabitar.app.R
import com.rabitar.app.data.model.Job
import com.rabitar.app.ui.theme.RabitarTheme
import com.rabitar.app.ui.theme.Spacing

@Composable
private fun DesignSystemShowcase() {
    val sampleJob = Job(
        id = "1",
        title = "Android Developer Intern",
        company = "Rabitar Labs",
        level = "Fresher",
        type = "Internship",
        location = "Remote",
        salary = "₹20K / Mo"
    )
    var email by remember { mutableStateOf("") }
    var selectedChip by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            RabitarFilterChip(label = "Remote", selected = selectedChip, onClick = { selectedChip = !selectedChip })
            RabitarFilterChip(label = "Internship", selected = false, onClick = {})
        }

        AppTextField(
            value = email,
            onValueChange = { email = it },
            label = "Email",
            placeholder = "you@domain.com"
        )

        JobCard(
            job = sampleJob,
            onApplyClick = {},
            onSaveClick = {}
        )

        BottomBar(
            tabs = listOf(
                BottomBarTab("Home", R.drawable.ic_nav_home),
                BottomBarTab("Applications", R.drawable.ic_nav_applications, badgeCount = 1),
                BottomBarTab("Referrals", R.drawable.ic_nav_referrals),
                BottomBarTab("Profile", R.drawable.ic_nav_profile)
            ),
            selectedIndex = 0,
            onSelect = {}
        )
    }
}

@Preview(name = "Small Phone", widthDp = 360, heightDp = 640, showBackground = true)
@Composable
private fun DesignSystemSmallPhonePreview() {
    RabitarTheme { DesignSystemShowcase() }
}

@Preview(name = "Large Phone", widthDp = 412, heightDp = 915, showBackground = true)
@Composable
private fun DesignSystemLargePhonePreview() {
    RabitarTheme { DesignSystemShowcase() }
}

@Preview(name = "1.5x Font Scale", widthDp = 360, heightDp = 640, fontScale = 1.5f, showBackground = true)
@Composable
private fun DesignSystemLargeFontPreview() {
    RabitarTheme { DesignSystemShowcase() }
}
