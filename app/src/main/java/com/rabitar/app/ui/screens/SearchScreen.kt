package com.rabitar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabitar.app.ui.theme.*

@Composable
fun SearchScreen() {
    val sources = listOf("LinkedIn", "Upwork", "Indeed", "Fiverr", "Wellfound")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(RabitarBackground)
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(25.dp))
                    .background(RabitarSurface)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, contentDescription = "Search", tint = RabitarTextSecondary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Search Job...", color = RabitarTextSecondary, fontSize = 14.sp)
            }
        }

        // 80% Job seeker match card
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(RabitarSurface)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(RabitarLime),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("80%", fontWeight = FontWeight.Bold, color = RabitarDark)
                    }
                    Column {
                        Text("Job seeker", fontWeight = FontWeight.Bold, color = RabitarDark)
                        Text("Profile Match", fontSize = 12.sp, color = RabitarTextSecondary)
                    }
                }
                Text("Live", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = RabitarDark)
            }
        }

        // Platform sources
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(sources) { source ->
                    val isPrimary = source == "LinkedIn"
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (isPrimary) RabitarDark else RabitarSurface)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = source,
                            color = if (isPrimary) Color.White else RabitarDark,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // Jobs for you
        item {
            Text("Jobs for you", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(RabitarLime)
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Product Manager", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = RabitarDark)
                        Text("Remote • Full-time", fontSize = 12.sp, color = RabitarTextSecondary)
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(RabitarDark),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowOutward, contentDescription = "Open", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Expertise dark card
        item {
            Text("Expertise", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(RabitarDark)
                    .padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Android / Kotlin Developer", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("Full-time • Verified", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                }
                Text("Fresher", color = RabitarLime, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}
