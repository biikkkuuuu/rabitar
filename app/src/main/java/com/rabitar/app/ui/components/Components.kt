package com.rabitar.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.GroupAdd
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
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
fun ChatBubble(
    text: String,
    isUser: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val bg = if (isUser) colors.primary else colors.surface
    val fg = if (isUser) colors.onPrimary else colors.onSurface
    val shape = if (isUser) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)
    } else {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)
    }
    val borderMod = if (isUser) Modifier else Modifier.border(1.dp, colors.outline, shape)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 305.dp)
                .clip(shape)
                .background(bg)
                .then(borderMod)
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
fun TypingDotsBubble(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "typing_dots")
    val shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Row(
            modifier = Modifier
                .clip(shape)
                .background(colors.surface)
                .border(1.dp, colors.outline, shape)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(3) { index ->
                val pulse by transition.animateFloat(
                    initialValue = 0.3f,
                    targetValue = 1.0f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 600, delayMillis = index * 140),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "dot_$index"
                )
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .graphicsLayer {
                            alpha = pulse
                            val s = 0.8f + pulse * 0.25f
                            scaleX = s
                            scaleY = s
                        }
                        .clip(CircleShape)
                        .background(colors.onSurfaceVariant)
                )
            }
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
fun EditorialBanner(
    height: Dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(colors.surfaceVariant)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            // Soft top-right radial architectural glow
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.onSurface.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.78f, h * 0.25f),
                    radius = w * 0.65f
                )
            )
            // Subtle editorial architectural grid lines
            val lineColor = colors.onSurface.copy(alpha = 0.06f)
            val strokePx = 1.dp.toPx()
            drawLine(lineColor, Offset(w * 0.12f, 0f), Offset(w * 0.12f, h), strokeWidth = strokePx)
            drawLine(lineColor, Offset(w * 0.42f, 0f), Offset(w * 0.42f, h), strokeWidth = strokePx)
            drawLine(lineColor, Offset(w * 0.74f, 0f), Offset(w * 0.74f, h), strokeWidth = strokePx)
            drawLine(lineColor, Offset(0f, h * 0.46f), Offset(w, h * 0.46f), strokeWidth = strokePx)
            // Subtle diagonal structural accent
            drawLine(
                color = colors.onSurface.copy(alpha = 0.045f),
                start = Offset(w * 0.55f, h),
                end = Offset(w, h * 0.15f),
                strokeWidth = strokePx
            )
        }
        // Smooth dark bottom scrim blending into card surface
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            colors.surface.copy(alpha = 0.55f),
                            colors.surface
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(Spacing.md),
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
    val haptic = LocalHapticFeedback.current
    val pitchText = job.matchReason.ifBlank {
        val perk = job.globalPerk.ifBlank { job.regionTag }
        "${job.level} role at ${job.company} · $perk opportunity matched to your skills."
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 368.dp),
        shape = CardShape,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline)
    ) {
        Column {
            // 120.dp editorial textured banner + overlapping 48.dp rounded-square company logo
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp)
            ) {
                EditorialBanner(height = 120.dp) {
                    val badgeText = if (job.isHiddenJob) "Hidden job" else "${job.matchScore}% match"
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .clip(PillShape)
                            .background(colors.surface.copy(alpha = 0.92f))
                            .border(1.dp, colors.outline, PillShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurface
                        )
                    }

                    // Translucent flag icon top-right
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(colors.surface.copy(alpha = 0.52f))
                            .border(1.dp, colors.outline.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Flag,
                            contentDescription = "Flag role",
                            tint = colors.onSurface.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // 48.dp rounded-square company logo overlapping bottom-left edge with 2.dp border
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp)
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceVariant)
                        .border(2.dp, colors.surface, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = job.company.firstOrNull()?.uppercase() ?: "R",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = job.title,
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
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

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TagPill(job.type)
                    TagPill(job.salary)
                    TagPill(job.source)
                }

                Text(
                    text = pitchText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    lineHeight = 19.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActionPillButton(
                        label = if (isFilling) "Filling" else "Auto apply",
                        icon = Icons.Outlined.AutoAwesome,
                        isPrimary = !isFilling,
                        isLoading = isFilling,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAutoApply()
                        },
                        modifier = Modifier.weight(1.15f)
                    )
                    ActionPillButton(
                        label = "Show link",
                        icon = Icons.AutoMirrored.Outlined.OpenInNew,
                        onClick = onShowLink,
                        modifier = Modifier.weight(1f)
                    )
                    ActionPillButton(
                        label = "Referral",
                        icon = Icons.Outlined.GroupAdd,
                        onClick = onReferral,
                        modifier = Modifier.weight(0.95f)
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
            .height(38.dp)
            .clip(PillShape)
            .background(bg)
            .clickable { onClick() }
            .padding(horizontal = Spacing.sm),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedContent(
            targetState = Pair(isLoading, label),
            transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
            label = "action_pill_swap"
        ) { (loading, text) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        strokeWidth = 2.dp,
                        color = fg
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = text,
                        tint = fg,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Spacer(modifier = Modifier.width(Spacing.xs))
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelMedium,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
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
    val haptic = LocalHapticFeedback.current
    val dismissThresholdPx = with(density) { 120.dp.toPx() }
    val velocityThresholdPx = with(density) { 650.dp.toPx() }
    val offsetX = remember(topJob.id) { Animatable(0f) }
    var isExiting by remember(topJob.id) { mutableStateOf(false) }
    var dragTargetX by remember(topJob.id) { mutableFloatStateOf(0f) }
    val velocityTracker = remember(topJob.id) { VelocityTracker() }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = if (nextJob != null) 24.dp else 0.dp)
        ) {
            val flyOffTargetPx = constraints.maxWidth.toFloat() * 1.35f

            // Subtle right-edge peek of next card
            if (nextJob != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            val progress = (abs(offsetX.value) / dismissThresholdPx).coerceIn(0f, 1f)
                            val scale = 0.96f + progress * 0.04f
                            scaleX = scale
                            scaleY = scale
                            translationX = with(density) { (18.dp * (1f - progress)).toPx() }
                            alpha = 0.65f + progress * 0.35f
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
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    val exitTarget = if (shouldMatch) flyOffTargetPx else -flyOffTargetPx
                                    scope.launch {
                                        offsetX.animateTo(
                                            targetValue = exitTarget,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessMediumLow,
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
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(20.dp)
                        .graphicsLayer {
                            alpha = (offsetX.value / dismissThresholdPx).coerceIn(0f, 1f)
                        }
                        .clip(PillShape)
                        .background(colors.primary)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = RabitarGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Text("MATCH · APPLY", color = colors.onPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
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
