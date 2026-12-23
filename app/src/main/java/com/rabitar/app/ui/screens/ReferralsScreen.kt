package com.rabitar.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabitar.app.data.model.OutreachPersona
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.ui.theme.RabitarDark
import com.rabitar.app.ui.theme.RabitarLime
import com.rabitar.app.ui.theme.RabitarLimeSoft

@Composable
fun ReferralsScreen() {
    val colors = MaterialTheme.colorScheme
    var selectedSegment by remember { mutableIntStateOf(0) } // 0=Ready, 1=In progress, 2=Sent

    val ready = JobRepository.referrals.filter { !it.isSent }
    val sent = JobRepository.referrals.filter { it.isSent }
    val visible = when (selectedSegment) {
        0 -> ready
        1 -> emptyList()
        else -> sent
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Referrals",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onBackground
            )
        }

        // Hero "All caught up" card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(72.dp)
                            .background(if (JobRepository.isDarkMode) Color(0xFF262724) else Color(0xFFE6E7E2))
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surface)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF22A048), modifier = Modifier.size(13.dp))
                            Text("All caught up", color = colors.onSurface, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (ready.isEmpty()) "Nothing is waiting on you" else "${ready.size} referral drafts ready",
                            color = colors.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                        Text(
                            text = "Rabitar will ask here if a referral needs your Gmail or resume.",
                            color = colors.onSurfaceVariant,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                }
            }
        }

        // Segmented tabs
        item {
            val segments = listOf(
                "Ready to send ${ready.size}",
                "In progress 0",
                "Sent ${sent.size}"
            )
            val isDark = JobRepository.isDarkMode
            val trackBg = if (isDark) colors.surface else colors.surfaceVariant
            val activePillBg = if (isDark) Color(0xFF333531) else colors.surface
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(trackBg)
                    .border(1.dp, colors.outline, RoundedCornerShape(18.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                segments.forEachIndexed { index, label ->
                    val selected = selectedSegment == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) activePillBg else Color.Transparent)
                            .clickable { selectedSegment = index }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        if (visible.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.outline, RoundedCornerShape(20.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Nothing ready to send", color = colors.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text("Asks land here when Rabitar finishes drafting them.", color = colors.onSurfaceVariant, fontSize = 13.sp)
                }
            }
        } else {
            items(visible, key = { it.id }) { draft ->
                var selectedPersona by remember(draft.id) { mutableStateOf(OutreachPersona.Recruiter) }
                val activeMessage = draft.messagesByPersona[selectedPersona]
                    ?: draft.messagesByPersona.values.firstOrNull().orEmpty()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.outline, RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(draft.company, color = colors.onSurface, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(draft.role, color = colors.onSurfaceVariant, fontSize = 12.sp)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (draft.isSent) RabitarLimeSoft else colors.surfaceVariant)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (draft.isSent) "Sent" else "Draft",
                                color = RabitarDark,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Outreach Persona Tabs (Recruiter | HR | Hiring Manager | Referral)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(OutreachPersona.entries) { persona ->
                            val isSelected = selectedPersona == persona
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) colors.primary else colors.surfaceVariant)
                                    .clickable { selectedPersona = persona }
                                    .padding(horizontal = 11.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = persona.label,
                                    color = if (isSelected) colors.onPrimary else colors.onSurface,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Text(
                        text = activeMessage,
                        color = colors.onSurfaceVariant,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(if (draft.isSent) colors.surfaceVariant else colors.primary)
                            .clickable(enabled = !draft.isSent) {
                                JobRepository.markReferralSent(draft.id)
                            },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (draft.isSent) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            tint = if (draft.isSent) colors.onSurface else colors.onPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (draft.isSent) "Outreach sent" else "Send to ${selectedPersona.label}",
                            color = if (draft.isSent) colors.onSurface else colors.onPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}
