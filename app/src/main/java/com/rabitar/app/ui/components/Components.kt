package com.rabitar.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabitar.app.data.model.ApplicationItem
import com.rabitar.app.data.model.Job
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.ui.theme.CardShape
import com.rabitar.app.ui.theme.PillShape
import com.rabitar.app.ui.theme.RabitarDark
import com.rabitar.app.ui.theme.RabitarGreen
import com.rabitar.app.ui.theme.RabitarLime
import com.rabitar.app.ui.theme.Spacing
import kotlin.math.abs

@Composable
fun RabitarLogoHeader(title: String = "Rabitar") {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "R",
                color = colors.onSurface,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceVariant)
                .padding(horizontal = 10.dp, vertical = 3.dp)
        ) {
            Text(
                text = "$title ›",
                color = colors.onSurface,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
fun ChatBubble(
    text: String,
    isUser: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val bg = if (isUser) colors.primary else colors.surfaceVariant
    val fg = if (isUser) colors.onPrimary else colors.onSurface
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
                .widthIn(max = 305.dp)
                .clip(shape)
                .background(bg)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = text,
                color = fg,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = if (isUser) FontWeight.Medium else FontWeight.Normal
            )
        }
    }
}

@Composable
fun DashedCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val borderColor = colors.onSurfaceVariant.copy(alpha = 0.35f)
    val clickMod = if (onClick != null) Modifier.clickable { onClick() } else Modifier
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cornerRadius))
            .background(colors.surface.copy(alpha = 0.72f))
            .then(clickMod)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRoundRect(
                color = borderColor,
                style = Stroke(
                    width = 1.3.dp.toPx(),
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
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(324.dp),
        shape = CardShape,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(76.dp)
                    .background(colors.surfaceVariant)
                    .padding(Spacing.md)
            ) {
                val badgeText = if (job.isHiddenJob) "Hidden job" else "${job.matchScore}% match"
                Box(
                    modifier = Modifier
                        .align(if (job.isHiddenJob) Alignment.TopStart else Alignment.TopEnd)
                        .clip(PillShape)
                        .background(colors.surface)
                        .border(1.dp, colors.outline, PillShape)
                        .padding(horizontal = Spacing.md, vertical = Spacing.xs)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurface
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceVariant)
                            .border(1.dp, colors.outline, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = job.company.first().toString(),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = job.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface,
                            minLines = 2,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${job.company} · ${job.location}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TagPill(job.type)
                    val secondTag = if (job.globalPerk.isNotBlank() && !job.globalPerk.equals(job.type, ignoreCase = true)) {
                        job.globalPerk
                    } else {
                        job.regionTag
                    }
                    TagPill(secondTag)
                    TagPill(job.salary)
                }

                Spacer(modifier = Modifier.weight(1f))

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
                        icon = Icons.Rounded.ArrowOutward,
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
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(PillShape)
            .background(colors.surfaceVariant)
            .padding(horizontal = Spacing.md, vertical = Spacing.xs)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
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
    val colors = MaterialTheme.colorScheme
    val bg = if (isPrimary) colors.primary else colors.surfaceVariant
    val fg = if (isPrimary) colors.onPrimary else colors.onSurface
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(PillShape)
            .background(bg)
            .clickable { onClick() }
            .padding(horizontal = Spacing.sm, vertical = Spacing.sm),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = fg
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.width(Spacing.xs))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MiniFillingProgressBar(
    app: ApplicationItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val progress = if (app.totalQuestions > 0) app.filledCount.toFloat() / app.totalQuestions else 0f
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surface)
            .border(1.dp, colors.outline, RoundedCornerShape(24.dp))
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
                color = colors.onSurface,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
            Text(
                text = "Filling in · ${app.filledCount} of ${app.totalQuestions}",
                color = colors.onSurfaceVariant,
                fontSize = 12.sp
            )
        }
        Icon(
            imageVector = Icons.Rounded.OpenInFull,
            contentDescription = "Open form",
            tint = colors.onSurface,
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
    val colors = MaterialTheme.colorScheme
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 3.dp.toPx()
            drawCircle(
                color = colors.surfaceVariant,
                style = Stroke(width = stroke)
            )
            drawArc(
                color = colors.primary,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Text(
            text = centerText,
            color = colors.onSurface,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun SwipeableJobDeck(
    jobs: List<Job>,
    activeFillingJobId: String?,
    onSwipeMatch: (Job) -> Unit,
    onSwipeSkip: (Job) -> Unit,
    onShowLink: () -> Unit,
    onReferral: () -> Unit,
    onResetDeck: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    if (jobs.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CardShape)
                .background(colors.surface)
                .border(1.dp, colors.outline, CardShape)
                .padding(Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Text("All caught up", color = colors.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(PillShape)
                    .background(colors.primary)
                    .clickable { onResetDeck() }
                    .padding(horizontal = Spacing.xl, vertical = Spacing.md),
                contentAlignment = Alignment.Center
            ) {
                Text("Reset deck", color = colors.onPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
        }
        return
    }

    val topJob = jobs.first()
    val nextJob = jobs.getOrNull(1)
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 120.dp.toPx() }
    val velocityThresholdPx = with(density) { 650.dp.toPx() }
    val backLiftPx = with(density) { 10.dp.toPx() }
    val offsetX = remember(topJob.id) { Animatable(0f) }
    var isExiting by remember(topJob.id) { mutableStateOf(false) }
    var dragTargetX by remember(topJob.id) { mutableFloatStateOf(0f) }
    val velocityTracker = remember(topJob.id) { VelocityTracker() }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val flyOffTargetPx = constraints.maxWidth.toFloat() * 1.35f

            // Stacked next card peek behind with smooth draw-phase scale-up
            if (nextJob != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .graphicsLayer {
                            val progress = (abs(offsetX.value) / dismissThresholdPx).coerceIn(0f, 1f)
                            val scale = 0.95f + progress * 0.05f
                            scaleX = scale
                            scaleY = scale
                            translationY = -backLiftPx * progress
                            alpha = 0.6f + progress * 0.4f
                        }
                ) {
                    RabitarJobCard(
                        job = nextJob,
                        isFilling = activeFillingJobId == nextJob.id,
                        onAutoApply = {},
                        onShowLink = {},
                        onReferral = {}
                    )
                }
            }

            // Draggable top card with 1:1 Animatable physics and velocity-seeded fly-off exit
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    // Keep pointerInput in untransformed parent coordinates so outer graphicsLayer
                    // -translationX / inverse rotationZ matrices do not corrupt VelocityTracker or dragAmount.
                    .pointerInput(topJob.id, flyOffTargetPx) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                if (isExiting) return@detectHorizontalDragGestures
                                velocityTracker.resetTracking()
                                dragTargetX = offsetX.value
                            },
                            onDragEnd = {
                                if (isExiting) return@detectHorizontalDragGestures
                                val velocityX = velocityTracker.calculateVelocity().x
                                val currentX = dragTargetX
                                val shouldMatch = currentX > dismissThresholdPx ||
                                    (velocityX > velocityThresholdPx && currentX > dismissThresholdPx * 0.2f)
                                val shouldSkip = currentX < -dismissThresholdPx ||
                                    (velocityX < -velocityThresholdPx && currentX < -dismissThresholdPx * 0.2f)

                                if (shouldMatch || shouldSkip) {
                                    isExiting = true
                                    val exitTarget = if (shouldMatch) flyOffTargetPx else -flyOffTargetPx
                                    scope.launch {
                                        offsetX.animateTo(
                                            targetValue = exitTarget,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessMedium,
                                                visibilityThreshold = 4f
                                            ),
                                            initialVelocity = velocityX
                                        )
                                        if (shouldMatch) {
                                            onSwipeMatch(topJob)
                                        } else {
                                            onSwipeSkip(topJob)
                                        }
                                        offsetX.snapTo(0f)
                                        dragTargetX = 0f
                                        isExiting = false
                                    }
                                } else {
                                    dragTargetX = 0f
                                    scope.launch {
                                        offsetX.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioLowBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        )
                                    }
                                }
                            },
                            onDragCancel = {
                                if (!isExiting) {
                                    dragTargetX = 0f
                                    scope.launch {
                                        offsetX.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioLowBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        )
                                    }
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                if (isExiting) return@detectHorizontalDragGestures
                                change.consume()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                dragTargetX += dragAmount
                                val snapTarget = dragTargetX
                                scope.launch {
                                    offsetX.snapTo(snapTarget)
                                }
                            }
                        )
                    }
                    .graphicsLayer {
                        translationX = offsetX.value
                        rotationZ = (offsetX.value / dismissThresholdPx * 12f).coerceIn(-12f, 12f)
                    }
            ) {
                RabitarJobCard(
                    job = topJob,
                    isFilling = activeFillingJobId == topJob.id,
                    onAutoApply = { if (!isExiting) onSwipeMatch(topJob) },
                    onShowLink = { if (!isExiting) onShowLink() },
                    onReferral = { if (!isExiting) onReferral() }
                )

                // Match stamp (Swipe Right)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(20.dp)
                        .graphicsLayer {
                            alpha = (offsetX.value / dismissThresholdPx).coerceIn(0f, 1f)
                        }
                        .clip(RoundedCornerShape(10.dp))
                        .background(RabitarGreen)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("MATCH · APPLY", color = RabitarDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                // Skip stamp (Swipe Left)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(20.dp)
                        .graphicsLayer {
                            alpha = (-offsetX.value / dismissThresholdPx).coerceIn(0f, 1f)
                        }
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surfaceVariant)
                        .border(1.dp, colors.outline, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("SKIP", color = colors.onSurface, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        // Clean deck only; swipe right/left or use card actions directly
    }
}
