package com.reewaaz.tilewise.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.reewaaz.tilewise.core.GameMode

/** Warm cream (or charcoal) wash with two soft mood-coloured glows behind the content. */
@Composable
fun AppBackground(
    modifier: Modifier = Modifier,
    mode: GameMode? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = LocalTileColors.current
    val primaryGlow = mode?.let { colors.mode(it).glow } ?: colors.brandAccent
    val secondaryGlow = mode?.let { colors.mode(it).accentSoft } ?: colors.brandSoft
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(colors.backgroundTop, colors.backgroundBottom)))
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(
                            primaryGlow.copy(alpha = if (colors.isDark) 0.20f else 0.25f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.90f, size.height * 0.07f),
                        radius = size.width * 0.82f,
                    ),
                )
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(
                            secondaryGlow.copy(alpha = if (colors.isDark) 0.55f else 0.75f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.04f, size.height * 0.93f),
                        radius = size.width * 0.70f,
                    ),
                )
            },
        content = content,
    )
}

@Composable
fun AppIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = LocalTileColors.current.ink,
    dotColor: Color? = null,
    buttonSize: Dp = 38.dp,
    iconSize: Dp = 21.dp,
) {
    Box(
        modifier = modifier
            .size(buttonSize)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 7.dp, end = 7.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
        }
    }
}

@Composable
fun SubScreenTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val colors = LocalTileColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIconButton(
            icon = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = "Back",
            onClick = onBack,
        )
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
            ),
            color = colors.ink,
            maxLines = 1,
        )
        if (trailing != null) {
            Row(verticalAlignment = Alignment.CenterVertically, content = trailing)
        } else {
            Spacer(Modifier.width(38.dp))
        }
    }
}

@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(24.dp),
    color: Color = LocalTileColors.current.surface,
    borderColor: Color = LocalTileColors.current.border,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val base = modifier
        .clip(shape)
        .background(color)
        .border(1.dp, borderColor, shape)
    Column(
        modifier = if (onClick != null) {
            base.clickable(role = Role.Button, onClick = onClick)
        } else {
            base
        },
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, color: Color = LocalTileColors.current.inkMuted) {
    Text(
        text = text.uppercase(),
        modifier = modifier,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.9.sp,
        ),
        color = color,
    )
}

@Composable
fun FilledPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    container: Color = LocalTileColors.current.brandAccent,
    contentColor: Color = LocalTileColors.current.onBrandAccent,
    icon: ImageVector? = null,
    height: Dp = 48.dp,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(15.dp)
    Row(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(if (enabled) container else container.copy(alpha = 0.35f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(7.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 14.5.sp),
            color = contentColor,
            maxLines = 1,
        )
    }
}

@Composable
fun OutlinedPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentColor: Color = LocalTileColors.current.ink,
    borderColor: Color = LocalTileColors.current.border,
    container: Color = LocalTileColors.current.surface,
    icon: ImageVector? = null,
    height: Dp = 48.dp,
) {
    val shape = RoundedCornerShape(15.dp)
    Row(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(container)
            .border(1.dp, borderColor, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
            color = contentColor,
            maxLines = 1,
        )
    }
}

@Composable
fun SquareIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    container: Color = LocalTileColors.current.surface,
    contentColor: Color = LocalTileColors.current.ink,
    borderColor: Color = LocalTileColors.current.border,
    size: Dp = 46.dp,
) {
    val shape = RoundedCornerShape(15.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(container)
            .border(1.dp, borderColor, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(20.dp))
    }
}

/** Pill-shaped single-select chip used for mode/library filters. */
@Composable
fun PillChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    activeContainer: Color = LocalTileColors.current.ink,
    activeContent: Color = LocalTileColors.current.backgroundTop,
    inactiveContainer: Color = LocalTileColors.current.surfaceMuted,
    inactiveContent: Color = LocalTileColors.current.inkMuted,
    height: Dp = 34.dp,
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(if (selected) activeContainer else inactiveContainer)
            .border(1.dp, if (selected) activeContainer else LocalTileColors.current.border.copy(alpha = 0.7f), shape)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 12.5.sp,
            ),
            color = if (selected) activeContent else inactiveContent,
            maxLines = 1,
        )
    }
}

/** Equal-width segmented control inside a soft track. */
@Composable
fun <T> SegmentedControl(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    activeContainer: Color = LocalTileColors.current.ink,
    activeContent: Color = LocalTileColors.current.backgroundTop,
    height: Dp = 42.dp,
) {
    val colors = LocalTileColors.current
    val trackShape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .height(height)
            .clip(trackShape)
            .background(colors.surfaceMuted)
            .border(1.dp, colors.border.copy(alpha = 0.7f), trackShape)
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val bg by animateColorAsState(
                targetValue = if (isSelected) activeContainer else Color.Transparent,
                animationSpec = tween(180),
                label = "segment-bg",
            )
            val fg by animateColorAsState(
                targetValue = if (isSelected) activeContent else colors.inkMuted,
                animationSpec = tween(180),
                label = "segment-fg",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(height - 8.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(bg)
                    .clickable(role = Role.Tab, onClick = { onSelect(option) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label(option),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                    ),
                    color = fg,
                    maxLines = 1,
                )
            }
        }
    }
}

/** In-window modal overlay (keeps dialogs part of the same composition and easy to test). */
@Composable
fun ModalOverlay(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalTileColors.current
    BackHandler(onBack = onDismiss)
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val alpha by animateFloatAsState(if (shown) 1f else 0f, tween(180), label = "overlay-alpha")
    val scale by animateFloatAsState(
        targetValue = if (shown) 1f else 0.94f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 500f),
        label = "overlay-scale",
    )
    Box(modifier = Modifier.fillMaxSize().zIndex(20f)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(colors.scrim.copy(alpha = colors.scrimAlpha * alpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        )
        BoxWithConstraints(
            modifier = Modifier
                .matchParentSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            val maxCardHeight = maxHeight
            val cardShape = RoundedCornerShape(28.dp)
            Column(
                modifier = Modifier
                    .widthIn(max = 390.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxCardHeight)
                    .graphicsLayer {
                        this.alpha = alpha
                        scaleX = scale
                        scaleY = scale
                    }
                    .shadow(18.dp, cardShape, ambientColor = Color.Black.copy(alpha = 0.25f), spotColor = Color.Black.copy(alpha = 0.32f))
                    .clip(cardShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border, cardShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                content = content,
            )
        }
    }
}

@Composable
fun DonutRing(
    progress: Float,
    color: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 9.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f
            val arcSize = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            if (progress > 0f) {
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * progress.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        content()
    }
}

@Composable
fun DividerLine(modifier: Modifier = Modifier, color: Color = LocalTileColors.current.border) {
    Box(modifier = modifier.fillMaxWidth().height(1.dp).background(color.copy(alpha = 0.75f)))
}

// --------------------------------------------------------------------- intents

fun shareText(context: Context, text: String, chooserTitle: String = "Share result") {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching { context.startActivity(Intent.createChooser(send, chooserTitle)) }
}

fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: ActivityNotFoundException) {
        // No browser installed: ignore quietly.
    } catch (_: Exception) {
        // Ignore unavailable handlers.
    }
}

/** Shared keyboard sizing so the height slider works in every typing game. */
data class KeyboardMetrics(
    val keyHeight: Dp,
    val rowGap: Dp,
    val trayPadding: Dp,
    val blockHeight: Dp,
)

fun keyboardMetrics(compact: Boolean, scale: Float): KeyboardMetrics {
    val base = if (compact) 45f else 52f
    val key = (base * scale).coerceIn(34f, 84f)
    val gap = 6f
    val padding = 9f
    return KeyboardMetrics(
        keyHeight = key.dp,
        rowGap = gap.dp,
        trayPadding = padding.dp,
        blockHeight = (key * 3 + gap * 2 + padding * 2).dp,
    )
}
