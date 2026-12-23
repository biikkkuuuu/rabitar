package com.rabitar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.ui.components.AppIconTile
import com.rabitar.app.ui.components.PrimaryButton
import com.rabitar.app.ui.theme.CardShape
import com.rabitar.app.ui.theme.RabitarDark
import com.rabitar.app.ui.theme.RabitarLime
import com.rabitar.app.ui.theme.Spacing

@Composable
fun ConnectGmailSheet(onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            AppIconTile(
                icon = Icons.Rounded.Close,
                contentDescription = "Close",
                onClick = onDismiss
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(RabitarDark),
                contentAlignment = Alignment.Center
            ) {
                Text("R", color = RabitarLime, fontWeight = FontWeight.Bold, fontSize = 26.sp)
            }
            Text("•••", color = colors.onSurfaceVariant, fontSize = 18.sp)
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.MailOutline,
                    contentDescription = "Gmail",
                    tint = Color(0xFFEA4335),
                    modifier = Modifier.size(30.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Connect your Gmail",
            style = MaterialTheme.typography.headlineSmall,
            color = colors.onBackground
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "I send your applications from your own Gmail, so recruiters hear from you directly.",
            color = colors.onSurfaceVariant,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CardShape)
                .background(colors.surface)
                .border(1.dp, colors.outline, CardShape)
                .padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF1B8E3E),
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        "Send emails as applications",
                        color = colors.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Text(
                        "Only the ones you see and approve",
                        color = colors.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            }
            HorizontalDivider(color = colors.outline)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Column {
                    Text(
                        "Read your emails or drafts",
                        color = colors.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Text(
                        "I can't open your inbox, ever",
                        color = colors.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        PrimaryButton(
            text = if (JobRepository.isGmailConnected) "Gmail Connected" else "Connect Gmail",
            onClick = {
                JobRepository.isGmailConnected = true
                onDismiss()
            }
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "You only do this once, or connect it later.",
            color = colors.onSurfaceVariant,
            fontSize = 12.sp,
            modifier = Modifier.clickable { onDismiss() }
        )
    }
}
