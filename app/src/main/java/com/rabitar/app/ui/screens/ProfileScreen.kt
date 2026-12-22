package com.rabitar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabitar.app.ui.theme.*

@Composable
fun ProfileScreen() {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(RabitarBackground)
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Settings icon top right
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(RabitarSurfaceMuted),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = RabitarDark)
                }
            }
        }

        // User Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(RabitarDark),
                    contentAlignment = Alignment.Center
                ) {
                    Text("VR", color = RabitarLime, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                }
                Column {
                    Text("Vikash Rana", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Android Developer", fontSize = 13.sp, color = RabitarTextSecondary)
                }
            }
        }

        // Contact rows
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ProfileInfoRow(Icons.Rounded.Phone, "Add Phone Number")
                ProfileInfoRow(Icons.Rounded.LocationOn, "Add Location")
                ProfileInfoRow(Icons.Rounded.Email, "vikash@rabitar.app")
            }
        }

        // My Resume Card
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(RabitarSurface)
                    .padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("My Resume", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = RabitarDark)
                    Text("Here is my PDF", fontSize = 12.sp, color = RabitarTextSecondary)
                }
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Open", tint = RabitarDark)
            }
        }

        // Skills, Work experience, Education
        item { ProfileSectionCard("Skills", "Add skills") }
        item { ProfileSectionCard("Work experience", "Add work experience") }
        item { ProfileSectionCard("Education", "Add education") }
    }
}

@Composable
private fun ProfileInfoRow(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, contentDescription = text, tint = RabitarTextSecondary, modifier = Modifier.size(18.dp))
        Text(text, fontSize = 13.sp, color = RabitarTextSecondary)
    }
}

@Composable
private fun ProfileSectionCard(title: String, placeholder: String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = RabitarDark)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(RabitarSurfaceMuted)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(placeholder, fontSize = 13.sp, color = RabitarTextSecondary)
            Icon(Icons.Rounded.Add, contentDescription = "Add", tint = RabitarDark, modifier = Modifier.size(18.dp))
        }
    }
}
