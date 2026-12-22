package com.rabitar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.HelpOutline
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
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.ui.theme.*

@Composable
fun TrackerScreen() {
    val featuredJob = JobRepository.jobs.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(RabitarBackground)
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Text(
                text = "Applications",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        // Timeline items matching Dribbble reference
        items(JobRepository.applications) { app ->
            TimelineRow(
                icon = if (app.stage == "Interview") Icons.Rounded.ChatBubbleOutline else Icons.Rounded.HelpOutline,
                title = "${app.stage} • ${app.jobTitle}",
                date = app.date
            )
        }

        // Dark Featured Job Card with Lime "Apply Now" pill
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(RabitarDark)
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Web Developer", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Remote • India", color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
                        }
                        Icon(Icons.Rounded.Bookmark, contentDescription = "Saved", tint = RabitarLime)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Web Developer", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Full time • ₹10L - ₹12L", color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(RabitarLime)
                                    .clickable { featuredJob?.let { JobRepository.applyToJob(it) } }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Text("Apply Now", color = RabitarDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowOutward, contentDescription = "Open", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    date: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(RabitarSurfaceMuted),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = RabitarDark, modifier = Modifier.size(20.dp))
        }
        Column {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = RabitarDark)
            Text(date, fontSize = 12.sp, color = RabitarTextSecondary)
        }
    }
}
