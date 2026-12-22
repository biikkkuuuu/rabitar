package com.rabitar.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabitar.app.data.model.ApplicationItem
import com.rabitar.app.data.model.Job
import com.rabitar.app.ui.theme.*

@Composable
fun RabitarLogoHeader(title: String = "Rabitar") {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(RabitarDark),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "R",
                color = RabitarLime,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            )
        }
        Text(
            text = title,
            color = RabitarDark,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp
        )
    }
}

@Composable
fun ChatBubble(
    text: String,
    isUser: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bg = if (isUser) RabitarDark else RabitarSurfaceMuted
    val fg = if (isUser) Color.White else RabitarDark
    val shape = if (isUser) {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp)
    } else {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 20.dp)
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 300.dp)
                .clip(shape)
                .background(bg)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = text,
                color = fg,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                fontWeight = if (isUser) FontWeight.Medium else FontWeight.Normal
            )
        }
    }
}

@Composable
fun DashedCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    borderColor: Color = RabitarTextSecondary.copy(alpha = 0.35f),
    backgroundColor: Color = RabitarSurface.copy(alpha = 0.65f),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val clickMod = if (onClick != null) Modifier.clickable { onClick() } else Modifier
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cornerRadius))
            .background(backgroundColor)
            .then(clickMod)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRoundRect(
                color = borderColor,
                style = Stroke(
                    width = 1.4.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                ),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius.toPx())
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            content = content
        )
    }
}

@Composable
fun RabitarJobCard(
    job: Job,
    isFilling: Boolean,
    onAutoApply: () -> Unit,
    onShowLink: () -> Unit,
    onReferral: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = RabitarSurface,
        border = BorderStroke(1.dp, RabitarSurfaceMuted)
    ) {
        Column {
            // Subtle cover banner matching the video card style
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = if (job.isHiddenJob) {
                                listOf(RabitarDark, Color(0xFF282B22))
                            } else {
                                listOf(RabitarLimeSoft, RabitarLime.copy(alpha = 0.55f))
                            }
                        )
                    )
                    .padding(12.dp)
            ) {
                if (job.isHiddenJob) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.92f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Hidden job",
                            color = RabitarDark,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .clip(RoundedCornerShape(12.dp))
                            .background(RabitarDark)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${job.matchScore}% match",
                            color = RabitarLime,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(RabitarSurfaceMuted),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = job.company.first().toString(),
                            color = RabitarDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = job.title,
                            color = RabitarDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${job.company} · ${job.location}",
                            color = RabitarTextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }

                // Tags
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TagPill(job.type)
                    TagPill(job.source)
                }

                // Personalized reason
                if (job.matchReason.isNotBlank()) {
                    Text(
                        text = job.matchReason,
                        color = RabitarTextSecondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }

                // 3-button action bar matching the clean video card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActionPillButton(
                        label = if (isFilling) "Filling" else "Auto apply",
                        icon = Icons.Rounded.AutoAwesome,
                        isPrimary = !isFilling,
                        isLoading = isFilling,
                        onClick = onAutoApply,
                        modifier = Modifier.weight(1f)
                    )
                    ActionPillButton(
                        label = "Show link",
                        icon = Icons.AutoMirrored.Rounded.ArrowOutward,
                        onClick = onShowLink,
                        modifier = Modifier.weight(1f)
                    )
                    ActionPillButton(
                        label = "Referral",
                        icon = Icons.Rounded.GroupAdd,
                        onClick = onReferral,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TagPill(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(RabitarSurfaceMuted)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            color = RabitarDark,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun ActionPillButton(
    label: String,
    icon: ImageVector,
    isPrimary: Boolean = false,
    isLoading: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (isPrimary) RabitarLime else RabitarSurfaceMuted
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = RabitarDark
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = RabitarDark,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = label,
            color = RabitarDark,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun MiniFillingProgressBar(
    app: ApplicationItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = if (app.totalQuestions > 0) app.filledCount.toFloat() / app.totalQuestions else 0f
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(RabitarSurface)
            .border(1.dp, RabitarSurfaceMuted, RoundedCornerShape(24.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircularProgressRing(
            progress = progress,
            centerText = "${app.filledCount}/${app.totalQuestions}",
            size = 38.dp
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${app.company} form",
                color = RabitarDark,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
            Text(
                text = "Filling in · ${app.filledCount} of ${app.totalQuestions}",
                color = RabitarTextSecondary,
                fontSize = 12.sp
            )
        }
        Icon(
            imageVector = Icons.Rounded.OpenInFull,
            contentDescription = "Open form",
            tint = RabitarDark,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun CircularProgressRing(
    progress: Float,
    centerText: String,
    size: Dp = 44.dp
) {
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 3.dp.toPx()
            drawCircle(
                color = RabitarSurfaceMuted,
                style = Stroke(width = stroke)
            )
            drawArc(
                color = RabitarDark,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Text(
            text = centerText,
            color = RabitarDark,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
