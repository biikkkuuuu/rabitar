package com.rabitar.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.rabitar.app.ui.screens.*
import com.rabitar.app.ui.theme.*

private enum class RabitarTab(val icon: ImageVector, val label: String) {
    Home(Icons.Rounded.Home, "Home"),
    Search(Icons.Rounded.Search, "Search"),
    Tracker(Icons.Rounded.WorkOutline, "Tracker"),
    Profile(Icons.Rounded.PersonOutline, "Profile")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RabitarTheme {
                var showOnboarding by remember { mutableStateOf(true) }
                var currentTab by remember { mutableStateOf(RabitarTab.Home) }

                if (showOnboarding) {
                    OnboardingScreen(onGetStarted = { showOnboarding = false })
                } else {
                    Scaffold(
                        containerColor = RabitarBackground,
                        bottomBar = {
                            RabitarBottomBar(
                                currentTab = currentTab,
                                onSelectTab = { currentTab = it }
                            )
                        }
                    ) { innerPadding ->
                        Box(modifier = Modifier.padding(innerPadding)) {
                            when (currentTab) {
                                RabitarTab.Home -> HomeScreen()
                                RabitarTab.Search -> SearchScreen()
                                RabitarTab.Tracker -> TrackerScreen()
                                RabitarTab.Profile -> ProfileScreen()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RabitarBottomBar(
    currentTab: RabitarTab,
    onSelectTab: (RabitarTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(RabitarSurface)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        RabitarTab.entries.forEach { tab ->
            val selected = tab == currentTab
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(if (selected) RabitarLime else RabitarSurface)
                    .clickable { onSelectTab(tab) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = if (selected) RabitarDark else RabitarTextSecondary
                )
            }
        }
    }
}
