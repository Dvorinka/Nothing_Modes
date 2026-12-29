package com.tdvorak.nothingmodes.ui.theme

import androidx.compose.material.icons.outlined.Check
import androidx.compose.foundation.layout.widthIn
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForwardIos
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.stringResource
import com.tdvorak.nothingmodes.strings.R as StringsR
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tdvorak.nothingmodes.ui.R
import kotlin.math.roundToInt

// Pure Nothing 3.0 shared primitives (zero Classic fallback).

/**
 * Nothing Design System reusable components.
 *
 * Principles:
 * - OLED-black canvas, dark grey (#161616-#1C1C1C) surfaces.
 * - Large, calm corner radii (24-28 dp) on cards and sheets.
 * - Dot-matrix (Doto) for hero numbers and large values.
 * - Monochrome icon chips (rounded square, ~48 dp, surfaceVariant fill).
 * - Nothing Red (#FF3030) used only as accent: selected filters, FAB, toggles, dots.
 */

// ── Cards ────────────────────────────────────────────────────────────────────

@Composable
fun NothingCard(
    modifier: Modifier = Modifier,
    borderless: Boolean = false,
    dotGrid: Boolean = false,
    content: @Composable () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = themeCardShape(),
        tonalElevation = nothingCardTonalElevation(),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier =
                Modifier
                    .then(if (dotGrid) Modifier.nothingDotMatrixBg() else Modifier)
                    .padding(18.dp),
        ) {
            content()
        }
    }
}

@Composable
fun NothingCardLarge(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = themeCardShape(large = true),
        tonalElevation = nothingCardTonalElevation(),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(NothingSpacing.cardPadding)) {
            content()
        }
    }
}

/**
 * Full-height config card: an optional [header] pinned at the top, a spaced
 * divider, and top-aligned scrollable content below.
 */
@Composable
fun NothingConfigCard(
    modifier: Modifier = Modifier,
    header: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = themeCardShape(large = true),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (header != null) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(NothingSpacing.cardPadding),
                    content = header,
                )
                NothingDivider(
                    modifier = Modifier.padding(horizontal = NothingSpacing.cardPadding),
                )
            }
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(NothingSpacing.cardPadding),
                content = content,
            )
        }
    }
}

// ── Section heading + count capsule ───────────────────────────────────────────

@Composable
fun NothingScreenHero(
    title: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontFamily = NothingFonts.sans(),
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (caption != null) {
            Spacer(modifier = Modifier.width(NothingSpacing.sm))
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = NothingShapes.pill,
            ) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                )
            }
        }
    }
}

// ── Section Header ───────────────────────────────────────────────────────────

@Composable
fun NothingSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 0.8.sp,
        modifier =
            modifier.padding(
                top = NothingSpacing.md,
                bottom = NothingSpacing.sm,
            ),
    )
}

// ── Label ────────────────────────────────────────────────────────────────────

@Composable
fun NothingLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        letterSpacing = 0.7.sp,
        modifier = modifier,
    )
}

// ── Info Row (label left, value right) ───────────────────────────────────────

@Composable
fun NothingInfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NothingLabel(text = label)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = valueColor,
            fontFamily = NothingFonts.mono(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.padding(start = NothingSpacing.md),
        )
    }
}

// ── Divider ──────────────────────────────────────────────────────────────────

@Composable
fun NothingDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        color = NothingColors.line,
        thickness = 1.dp,
        modifier = modifier,
    )
}

// ── Red Accent Dot ───────────────────────────────────────────────────────────

@Composable
fun NothingRedDot(
    modifier: Modifier = Modifier,
    size: Float = 5f,
) {
    // 1:1 with showcase .reddot: 5x5px square with 1dp radius in #D71921.
    Box(
        modifier =
            modifier
                .size(size.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(NothingColors.accent),
    )
}

// ── Dot Row Indicator ────────────────────────────────────────────────────────

@Composable
fun NothingDotRow(
    total: Int,
    filled: Int,
    modifier: Modifier = Modifier,
    dotSize: Float = 6f,
    activeColor: Color = Color.Unspecified,
    spacing: Float = 4f,
) {
    val resolvedActive = if (activeColor == Color.Unspecified) NothingColors.accent else activeColor
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing.dp),
    ) {
        val count = total.coerceAtLeast(0)
        val active = filled.coerceIn(0, count)
        repeat(count) { index ->
            Box(
                modifier =
                    Modifier
                        .size(dotSize.dp)
                        .clip(CircleShape)
                        .background(
                            if (index < active) {
                                resolvedActive
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                        ),
            )
        }
    }
}

enum class ModeDotState { ACTIVE, PAUSED, FIRING_SOON, ENABLED, DISABLED }

@Composable
fun ModeDotRow(
    states: List<ModeDotState>,
    modifier: Modifier = Modifier,
    dotSize: Float = 6f,
    spacing: Float = 4f,
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val enabledColor = NothingColors.accent
    val disabledColor = MaterialTheme.colorScheme.surfaceVariant
    val infiniteTransition = rememberInfiniteTransition(label = "dot-pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(1000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dot-pulse",
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing.dp),
    ) {
        states.forEach { state ->
            val color =
                when (state) {
                    ModeDotState.ACTIVE -> activeColor.copy(alpha = pulseAlpha)
                    ModeDotState.PAUSED -> enabledColor.copy(alpha = 0.3f)
                    ModeDotState.FIRING_SOON -> Color.Transparent
                    ModeDotState.ENABLED -> enabledColor
                    ModeDotState.DISABLED -> disabledColor
                }
            Box(
                modifier =
                    Modifier
                        .size(dotSize.dp)
                        .clip(CircleShape)
                        .background(color)
                        .then(
                            if (state == ModeDotState.FIRING_SOON) {
                                Modifier.border(1.5.dp, activeColor, CircleShape)
                            } else {
                                Modifier
                            },
                        ),
            )
        }
    }
}

// ── Dot Matrix Background ────────────────────────────────────────────────────

@Composable
fun NothingDotGrid(
    modifier: Modifier = Modifier,
    dotSize: Float = 1.5f,
    spacing: Float = 16f,
    alpha: Float = 0.12f,
) {
    val baseColor = MaterialTheme.colorScheme.outline
    val dotColor = baseColor.copy(alpha = alpha.coerceIn(0.10f, 0.20f))
    Canvas(modifier = modifier) {
        val canvasWidth = size.width
        val canvasHeight = size.height
        val spacingPx = spacing.dp.toPx()
        val dotRadiusPx = (dotSize / 2).dp.toPx()

        var x = 0f
        while (x <= canvasWidth) {
            var y = 0f
            while (y <= canvasHeight) {
                drawCircle(
                    color = dotColor,
                    radius = dotRadiusPx,
                    center = Offset(x, y),
                )
                y += spacingPx
            }
            x += spacingPx
        }
    }
}

// ── Toggle / Switch ──────────────────────────────────────────────────────────

@Composable
fun NothingToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    showLabels: Boolean = false,
    onDark: Boolean = false,
) {
    // Pure Nothing 3.0 monochrome hardware switch (.sw: 40x23dp, 3dp inset, 17dp thumb, zero text).
    val thumbOffset by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(150),
        label = "toggle",
    )

    val trackWidth = 40.dp
    val trackHeight = 23.dp
    val thumbSize = 17.dp
    val thumbPadding = 3.dp
    val trackColor =
        when {
            onDark -> if (checked) Color.White else Color.White.copy(alpha = 0.28f)
            checked -> MaterialTheme.colorScheme.primary
            else -> NothingColors.switchOffTrack
        }
    val thumbColor =
        when {
            onDark -> if (checked) Color.Black else Color.White
            checked -> MaterialTheme.colorScheme.onPrimary
            else -> NothingColors.switchOffThumb
        }

    Box(
        modifier =
            modifier
                .width(trackWidth)
                .height(trackHeight)
                .clip(CircleShape)
                .background(trackColor)
                .toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier =
                Modifier
                    .padding(start = thumbPadding + ((trackWidth - thumbSize - thumbPadding * 2) * thumbOffset))
                    .size(thumbSize)
                    .clip(CircleShape)
                    .background(thumbColor),
        )
    }
}

// ── Segmented Control (filter pills) ─────────────────────────────────────────

@Composable
fun NothingSegmentedControl(
    segments: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val material = LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(NothingShapes.pill)
                .background(if (material) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface)
                .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        segments.forEachIndexed { index, label ->
            val isSelected = index == selectedIndex
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .weight(1f)
                        .height(if (material) 40.dp else 38.dp)
                        .clip(NothingShapes.pill)
                        .background(
                            if (isSelected) {
                                if (material) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primary
                            } else {
                                Color.Transparent
                            },
                        )
                        .clickable { onSelected(index) },
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color =
                        if (isSelected) {
                            if (material) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

// ── Button Variants ──────────────────────────────────────────────────────────

@Composable
fun NothingPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val material = LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL
    Surface(
        color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        shape = NothingShapes.pill,
        tonalElevation = if (material) 1.dp else 0.dp,
        modifier =
            modifier
                .height(if (material) 40.dp else 36.dp)
                .clickable(enabled = enabled, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = if (material) 18.dp else 14.dp),
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (enabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(if (material) 16.dp else 14.dp),
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = if (material) 13.sp else 12.sp, fontWeight = FontWeight.SemiBold),
                    color = if (enabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
fun NothingPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    NothingPrimaryButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
    )
}

@Composable
fun NothingCompactPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    danger: Boolean = false,
    horizontalPadding: Dp = 12.dp,
    icon: ImageVector? = null,
) {
    val material = LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL
    val filled = active && enabled
    val content =
        when {
            !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
            filled -> MaterialTheme.colorScheme.onPrimary
            danger -> NothingColors.accent
            else -> MaterialTheme.colorScheme.onSurface
        }
    Surface(
        color =
            when {
                filled -> MaterialTheme.colorScheme.primary
                danger -> NothingColors.accentSubtle
                else -> if (material) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceVariant
            },
        shape = if (material) RoundedCornerShape(12.dp) else NothingShapes.pill,
        modifier =
            modifier
                .clickable(enabled = enabled, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = horizontalPadding, vertical = 7.dp),
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = content,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold),
                    color = content,
                )
            }
        }
    }
}

@Composable
fun NothingSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val material = LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL
    Surface(
        color = if (material) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceVariant,
        shape = NothingShapes.pill,
        modifier =
            modifier
                .height(if (material) 40.dp else 36.dp)
                .clickable(enabled = enabled, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = if (material) 18.dp else 14.dp),
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(if (material) 16.dp else 14.dp),
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = if (material) 13.sp else 12.sp, fontWeight = FontWeight.SemiBold),
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun NothingGhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun NothingDestructiveButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = NothingColors.accentSubtle,
        shape = NothingShapes.pill,
        modifier =
            modifier
                .height(36.dp)
                .clickable(onClick = onClick),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
            color = NothingColors.accent,
            textAlign = TextAlign.Center,
            modifier =
                Modifier
                    .wrapContentSize(Alignment.Center)
                    .padding(horizontal = 14.dp),
        )
    }
}

// ── Tag / Chip (filter pill) ─────────────────────────────────────────────────

@Composable
fun NothingTag(
    text: String,
    active: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val material = LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL
    val clickable = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Surface(
        color =
            if (active) {
                if (material) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primary
            } else {
                if (material) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceVariant
            },
        shape = if (material) RoundedCornerShape(12.dp) else NothingShapes.pill,
        modifier = modifier.then(clickable),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium),
            color =
                if (active) {
                    if (material) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}

// ── Status Indicator ─────────────────────────────────────────────────────────

@Composable
fun NothingStatusDot(
    color: Color,
    modifier: Modifier = Modifier,
    size: Float = 6f,
) {
    Canvas(modifier = modifier.size(size.dp)) {
        drawCircle(
            color = color,
            radius = (size / 2).dp.toPx(),
        )
    }
}

/** Pulsing live status dot matching showcase .dot.red.pulse (1900ms, 1.0 -> 0.35 alpha). */
@Composable
fun NothingPulsingDot(
    color: Color,
    modifier: Modifier = Modifier,
    size: Float = 6f,
    pulse: Boolean = true,
) {
    val alpha =
        if (pulse) {
            val transition = rememberInfiniteTransition(label = "live-dot")
            transition.animateFloat(
                initialValue = 1f,
                targetValue = 0.35f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(durationMillis = 950, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                label = "live-dot-alpha",
            ).value
        } else {
            1f
        }
    NothingStatusDot(color = color.copy(alpha = color.alpha * alpha), modifier = modifier, size = size)
}

// ── Empty State ──────────────────────────────────────────────────────────────

@Composable
fun NothingEmptyState(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    action: @Composable (() -> Unit)? = null,
) {
    NothingCard(
        dotGrid = true,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (icon != null) {
                NothingIconCircle(size = 48f) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 21.sp, lineHeight = 25.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.4.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 260.dp),
                )
            }
            action?.invoke()
        }
    }
}

// ── Top Bar Action ───────────────────────────────────────────────────────────

data class TopBarAction(
    val label: String,
    val icon: ImageVector? = null,
    val accent: Boolean = false,
    val enabled: Boolean = true,
    val solid: Boolean = false,
    val showDot: Boolean = false,
    val inlineIcon: Boolean = false,
    val onClick: () -> Unit,
)

// ── Nothing Top Bar ──────────────────────────────────────────────────────────

@Composable
fun NothingTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: List<TopBarAction> = emptyList(),
    overflowActions: List<TopBarAction> = emptyList(),
    showLeadingDot: Boolean = false,
    centerTitle: Boolean = false,
    trailing: @Composable () -> Unit = {},
) {
    val material = LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL
    Column(modifier.background(MaterialTheme.colorScheme.background).windowInsetsPadding(WindowInsets.statusBars)) {
        Box(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onBack != null) {
                        NothingCircleIconButton(
                            icon = ImageVector.vectorResource(R.drawable.showcase_back),
                            contentDescription = stringResource(StringsR.string.ui_back),
                            onClick = onBack,
                            sizeDp = 36f,
                            subtle = true,
                            iconSizeDp = 18f,
                        )
                    }
                    if (showLeadingDot) NothingRedDot(size = 5f)
                    if (title.isNotEmpty() && !centerTitle) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = if (material) 20.sp else 18.sp),
                            fontWeight = if (material) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                NothingHeaderActions(actions, overflowActions, compact = false)
                trailing()
            }
            if (centerTitle) {
                Text(
                    text = title,
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 90.dp),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!material) {
            HorizontalDivider(thickness = 1.dp, color = NothingColors.line)
        }
    }
}

@Composable
fun NothingEditorialHeader(
    actions: List<TopBarAction> = emptyList(),
    overflowActions: List<TopBarAction> = emptyList(),
    overflowAlert: Boolean = false,
    trailing: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Box(Modifier.weight(1f)) { content() }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            NothingHeaderActions(actions, overflowActions, compact = true, overflowAlert = overflowAlert)
            trailing()
        }
    }
}

@Composable
fun NothingEditorialTab(
    label: String,
    selected: Boolean = true,
    count: Int? = null,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = if (onClick == null) Modifier else Modifier.selectable(selected, role = Role.Tab, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        val size = if (compact) 16.sp else 22.sp
        Text(
            text = label,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = size,
                lineHeight = size * 1.05f,
                letterSpacing = size * -0.03f,
            ),
            color = if (selected) MaterialTheme.colorScheme.onBackground else NothingColors.muted,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.alignByBaseline(),
        )
        if (count != null) {
            Text(
                text = count.toString(),
                fontFamily = NothingFonts.mono(),
                fontSize = 9.sp,
                color = if (selected) MaterialTheme.colorScheme.onSurfaceVariant else NothingColors.muted,
                modifier = Modifier.alignByBaseline(),
            )
        }
    }
}

@Composable
internal fun NothingPopover(
    expanded: Boolean,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val material = LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(min = 212.dp, max = 268.dp),
        containerColor = NothingColors.popoverBg,
        shape = if (material) RoundedCornerShape(16.dp) else NothingShapes.cardCompact,
        tonalElevation = if (material) 2.dp else 0.dp,
        shadowElevation = if (material) 6.dp else 0.dp,
        border = if (material) null else BorderStroke(1.dp, NothingColors.lineStrong),
    ) {
        Column(
            Modifier.padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            content = content,
        )
    }
}

@Composable
internal fun NothingPopoverLabel(text: String) {
    Text(
        text = text.uppercase(),
        fontFamily = NothingFonts.mono(),
        fontSize = 8.sp,
        lineHeight = 10.sp,
        letterSpacing = 0.72.sp,
        color = NothingColors.muted,
        modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 4.dp),
    )
}

@Composable
internal fun NothingPopoverItem(
    label: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    checked: Boolean = false,
    danger: Boolean = false,
    enabled: Boolean = true,
    trailingIcon: ImageVector? = null,
) {
    val ink = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        danger -> NothingColors.accent
        else -> MaterialTheme.colorScheme.onSurface
    }
    Row(
        Modifier.fillMaxWidth().clip(NothingShapes.compact)
            .background(if (checked) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { Icon(it, contentDescription = null, tint = ink, modifier = Modifier.size(15.dp)) }
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
            fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Medium,
            color = ink,
            modifier = Modifier.weight(1f),
        )
        when {
            checked -> Icon(Icons.Outlined.Check, contentDescription = stringResource(StringsR.string.ui_selected), modifier = Modifier.size(14.dp))
            trailingIcon != null -> Icon(trailingIcon, contentDescription = null, tint = ink, modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
private fun NothingHeaderActions(
    actions: List<TopBarAction>,
    overflowActions: List<TopBarAction>,
    compact: Boolean,
    overflowAlert: Boolean = false,
) {
    val size = if (compact) 30f else 36f
    Row(
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        actions.forEach { action ->
            if (action.icon != null && !action.inlineIcon) {
                NothingCircleIconButton(
                    icon = action.icon,
                    contentDescription = action.label,
                    onClick = action.onClick,
                    sizeDp = size,
                    subtle = !compact,
                    active = action.solid,
                    alertDot = action.showDot,
                    enabled = action.enabled,
                    tint = if (action.accent) NothingColors.accent else null,
                )
            } else {
                NothingCompactPillButton(
                    text = action.label,
                    onClick = action.onClick,
                    active = action.solid,
                    enabled = action.enabled,
                    icon = action.icon.takeIf { action.inlineIcon },
                )
            }
        }
        if (overflowActions.isNotEmpty()) {
            var open by remember { mutableStateOf(false) }
            Box {
                NothingCircleIconButton(
                    icon = ImageVector.vectorResource(R.drawable.showcase_more),
                    contentDescription = stringResource(StringsR.string.ui_more_options),
                    onClick = { open = true },
                    sizeDp = size,
                    subtle = !compact,
                    alertDot = overflowAlert,
                )
                NothingPopover(open, { open = false }) {
                    overflowActions.forEach { action ->
                        NothingPopoverItem(
                            label = action.label,
                            onClick = {
                                open = false
                                action.onClick()
                            },
                            icon = action.icon,
                            danger = action.accent,
                            enabled = action.enabled,
                        )
                    }
                }
            }
        }
    }
}

// ── Circle Button (icon + label) ─────────────────────────────────────────────

@Composable
fun NothingCircleButton(
    icon: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    Column(
        modifier = modifier.width(56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier =
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .border(1.dp, if (enabled) color else MaterialTheme.colorScheme.outline, CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = icon,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) color else MaterialTheme.colorScheme.outline,
                fontFamily = NothingFonts.mono(),
                textAlign = TextAlign.Center,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.outline,
            fontFamily = NothingFonts.mono(),
            textAlign = TextAlign.Center,
        )
    }
}

// ── Nothing Input ────────────────────────────────────────────────────────────

@Composable
fun NothingInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    infoText: String? = null,
    keyboardOptions: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default,
    keyboardActions: androidx.compose.foundation.text.KeyboardActions = androidx.compose.foundation.text.KeyboardActions.Default,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation = androidx.compose.ui.text.input.VisualTransformation.None,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (infoText != null) {
            com.tdvorak.nothingmodes.ui.components.InfoFieldLabel(
                text = label,
                infoTitle = label,
                infoText = infoText,
                modifier = Modifier.padding(bottom = NothingSpacing.xs),
            )
        } else {
            NothingLabel(
                text = label,
                modifier = Modifier.padding(bottom = NothingSpacing.xs),
            )
        }
        val material = LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL
        androidx.compose.material3.OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder =
                if (placeholder.isNotEmpty()) {
                    { Text(placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                } else {
                    null
                },
            singleLine = singleLine,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = NothingFonts.mono()),
            colors =
                OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = if (material) Color.Transparent else MaterialTheme.colorScheme.outline,
                    focusedContainerColor = if (material) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.background,
                    unfocusedContainerColor = if (material) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.background,
                    cursorColor = MaterialTheme.colorScheme.primary,
                ),
            shape = if (material) RoundedCornerShape(16.dp) else NothingShapes.input,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

// ── Enum Selector (inline accordion with Nothing borders) ─────────────────────

@Composable
fun NothingEnumSelector(
    label: String,
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    infoText: String? = null,
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        if (infoText != null) {
            com.tdvorak.nothingmodes.ui.components.InfoFieldLabel(
                text = label,
                infoTitle = label,
                infoText = infoText,
                modifier = Modifier.padding(bottom = NothingSpacing.xs),
            )
        } else {
            NothingLabel(
                text = label,
                modifier = Modifier.padding(bottom = NothingSpacing.xs),
            )
        }
        val material = LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL
        Surface(
            color = if (material) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.background,
            shape = if (material) RoundedCornerShape(16.dp) else NothingShapes.input,
            border =
                BorderStroke(
                    1.dp,
                    if (expanded) {
                        MaterialTheme.colorScheme.primary
                    } else if (material) {
                        Color.Transparent
                    } else {
                        MaterialTheme.colorScheme.outline
                    },
                ),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = NothingSpacing.md, vertical = NothingSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = NothingFonts.mono(),
                )
                Icon(
                    imageVector =
                        if (expanded) {
                            Icons.Outlined.ExpandLess
                        } else {
                            Icons.Outlined.ExpandMore
                        },
                    contentDescription = stringResource(if (expanded) StringsR.string.action_close else StringsR.string.action_open),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        if (expanded) {
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = NothingShapes.input,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    options.forEachIndexed { index, option ->
                        if (index > 0) NothingDivider()
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelect(option)
                                        expanded = false
                                    }.padding(
                                        horizontal = NothingSpacing.md,
                                        vertical = NothingSpacing.md,
                                    ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = option,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontFamily = NothingFonts.mono(),
                            )
                            if (option.equals(value, ignoreCase = true)) {
                                NothingRedDot(size = 6f)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Type-safe inline selector so translated labels never break enum selection. */
@Composable
fun <T> NothingTypedSelector(
    label: String,
    selected: T,
    options: List<T>,
    optionLabel: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    infoText: String? = null,
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        if (infoText != null) {
            com.tdvorak.nothingmodes.ui.components.InfoFieldLabel(
                text = label,
                infoTitle = label,
                infoText = infoText,
                modifier = Modifier.padding(bottom = NothingSpacing.xs),
            )
        } else {
            NothingLabel(
                text = label,
                modifier = Modifier.padding(bottom = NothingSpacing.xs),
            )
        }
        Surface(
            color = MaterialTheme.colorScheme.background,
            shape = NothingShapes.input,
            border =
                BorderStroke(
                    1.dp,
                    if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                ),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = NothingSpacing.md, vertical = NothingSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = optionLabel(selected),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = NothingFonts.mono(),
                )
                Icon(
                    imageVector =
                        if (expanded) {
                            Icons.Outlined.ExpandLess
                        } else {
                            Icons.Outlined.ExpandMore
                        },
                    contentDescription = stringResource(if (expanded) StringsR.string.action_close else StringsR.string.action_open),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        if (expanded) {
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = NothingShapes.input,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    options.forEachIndexed { index, option ->
                        if (index > 0) NothingDivider()
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelect(option)
                                        expanded = false
                                    }.padding(
                                        horizontal = NothingSpacing.md,
                                        vertical = NothingSpacing.md,
                                    ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = optionLabel(option),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontFamily = NothingFonts.mono(),
                            )
                            if (option == selected) {
                                NothingRedDot(size = 6f)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Segmented Progress Bar ───────────────────────────────────────────────────

@Composable
fun NothingSegmentedBar(
    total: Int,
    filled: Int,
    modifier: Modifier = Modifier,
    fillColor: Color = Color.Unspecified,
    height: Float = 8f,
) {
    val resolvedFill = if (fillColor == Color.Unspecified) NothingColors.accent else fillColor
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(height.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        for (i in 0 until total) {
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .height(height.dp)
                        .background(
                            if (i < filled) {
                                resolvedFill
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
            )
        }
    }
}

// ── Icon Chip (rounded square, 48 dp, surfaceVariant fill) ───────────────────

enum class NothingPodTone { DEFAULT, INVERTED, RED, GREEN, AMBER }

enum class NothingBadgeTone { NEUTRAL, GREEN, AMBER, RED }

@Composable
fun NothingIconCircle(
    modifier: Modifier = Modifier,
    size: Float = 38f,
    accent: Boolean = false,
    tone: NothingPodTone? = null,
    backgroundColor: Color? = null,
    content: @Composable () -> Unit,
) {
    val resolvedTone = tone ?: if (accent) NothingPodTone.RED else NothingPodTone.DEFAULT
    val bg =
        backgroundColor
            ?: when (resolvedTone) {
                NothingPodTone.DEFAULT -> MaterialTheme.colorScheme.surfaceVariant
                NothingPodTone.INVERTED -> NothingColors.invPill
                NothingPodTone.RED -> NothingColors.accentSubtle
                NothingPodTone.GREEN -> NothingColors.successSubtle
                NothingPodTone.AMBER -> NothingColors.warningSubtle
            }
    Box(
        modifier =
            modifier
                .size(size.dp)
                .clip(CircleShape)
                .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
fun NothingIconChip(
    modifier: Modifier = Modifier,
    size: Float = 48f,
    accent: Boolean = false,
    backgroundColor: Color? = null,
    content: @Composable () -> Unit,
) {
    NothingIconCircle(
        modifier = modifier,
        size = size,
        accent = accent,
        backgroundColor = backgroundColor,
        content = content,
    )
}

@Composable
fun NothingRequirementBadge(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
) {
    val resolvedColor = if (color == Color.Unspecified) NothingColors.accent else color
    Surface(
        color = resolvedColor.copy(alpha = 0.14f),
        shape = NothingShapes.pill,
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = resolvedColor,
            fontFamily = NothingFonts.mono(),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

// ── List Row (icon chip + title + subtitle + chevron) ────────────────────────

@Composable
fun NothingListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
    infoText: String? = null,
    titleColor: androidx.compose.ui.graphics.Color? = null,
    subtitleMaxLines: Int = 2,
) {
    val rowModifier =
        if (onClick != null) {
            modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
        } else {
            modifier.fillMaxWidth()
        }
    Row(
        modifier =
            rowModifier
                .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (leading != null) {
            leading()
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (infoText != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp, lineHeight = 17.5.sp, fontWeight = FontWeight.Medium),
                        color =
                            titleColor
                                ?: if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    var showInfo by remember { mutableStateOf(false) }
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = stringResource(StringsR.string.ui_about_title, title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier =
                            Modifier
                                .padding(start = NothingSpacing.sm)
                                .size(16.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { showInfo = true },
                    )
                    if (showInfo) {
                        com.tdvorak.nothingmodes.ui.components.InfoDialog(
                            title = title,
                            text = infoText,
                        ) { showInfo = false }
                    }
                }
            } else {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp, lineHeight = 17.5.sp, fontWeight = FontWeight.Medium),
                    color =
                        titleColor
                            ?: if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = subtitleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            trailing()
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForwardIos,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

// ── Selection Top Bar ────────────────────────────────────────────────────────

@Composable
fun NothingSelectionTopBar(
    count: Int,
    modifier: Modifier = Modifier,
    onCancel: () -> Unit = {},
    actions: List<TopBarAction> = emptyList(),
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = NothingSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "[$count]",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            letterSpacing = 1.2.sp,
        )
        Spacer(modifier = Modifier.width(NothingSpacing.sm))
        Text(
            text = stringResource(StringsR.string.ui_selected_upper),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.0.sp,
            modifier = Modifier.weight(1f),
        )
        actions.forEach { action ->
            Text(
                text = action.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 1.0.sp,
                modifier =
                    Modifier
                        .clickable(onClick = action.onClick)
                        .padding(horizontal = NothingSpacing.sm),
            )
        }
        Text(
            text = "[X]",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.0.sp,
            modifier =
                Modifier
                    .clickable(onClick = onCancel)
                    .padding(start = NothingSpacing.sm),
        )
    }
}

// ── Checkbox (monoline square, red dot when checked) ─────────────────────────

@Composable
fun NothingCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    size: Float = 20f,
) {
    Box(
        modifier =
            modifier
                .size(size.dp)
                .clip(NothingShapes.technical)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline, NothingShapes.technical)
                .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            NothingRedDot(size = size * 0.5f)
        }
    }
}

// ── Radio (monoline circle, red dot when selected) ───────────────────────────

@Composable
fun NothingRadio(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Float = 20f,
) {
    Box(
        modifier =
            modifier
                .size(size.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            NothingRedDot(size = size * 0.5f)
        }
    }
}

// ── Circular Add Button (red fill, white +) ──────────────────────────────────

@Composable
fun NothingAddCircle(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Float = 56f,
) {
    Box(
        modifier =
            modifier
                .size(size.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = stringResource(StringsR.string.ui_add),
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(26.dp),
        )
    }
}

// ── Bottom Sheet Drag Handle ─────────────────────────────────────────────────

@Composable
fun NothingDragHandle(modifier: Modifier = Modifier) {
    Box(
        modifier =
            modifier
                .padding(vertical = NothingSpacing.sm)
                .size(38.dp, 4.dp)
                .clip(
                    androidx.compose.foundation.shape
                        .RoundedCornerShape(2.dp),
                ).background(NothingColors.muted.copy(alpha = 0.5f)),
    )
}

// ── Bottom Action Bar (Done / Add) ───────────────────────────────────────────

@Composable
fun NothingBottomActionBar(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    subtitle: String = "",
    containerColor: Color = MaterialTheme.colorScheme.background,
) {
    Surface(
        color = containerColor,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
        ) {
            NothingDivider()
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = NothingSpacing.md)
                        .padding(top = NothingSpacing.md, bottom = NothingSpacing.md),
            ) {
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = NothingColors.accent,
                        fontFamily = NothingFonts.mono(),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = NothingSpacing.sm),
                    )
                }
                NothingPillButton(
                    text = text,
                    onClick = onClick,
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

// ponytail: two-button bottom bar for config sheets; background color + nav bar padding fix the gap
@Composable
fun NothingBottomActionBar(
    primaryText: String,
    onPrimaryClick: () -> Unit,
    secondaryText: String,
    onSecondaryClick: () -> Unit,
    modifier: Modifier = Modifier,
    primaryEnabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.background,
) {
    Surface(
        color = containerColor,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
        ) {
            NothingDivider()
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = NothingSpacing.md)
                        .padding(top = NothingSpacing.md, bottom = NothingSpacing.md),
                horizontalArrangement = Arrangement.spacedBy(NothingSpacing.md),
            ) {
                NothingSecondaryButton(
                    text = secondaryText,
                    onClick = onSecondaryClick,
                    modifier = Modifier.weight(1f),
                )
                NothingPillButton(
                    text = primaryText,
                    onClick = onPrimaryClick,
                    enabled = primaryEnabled,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

// Pure Nothing 3.0 hardware motifs shared across Home, Quick Deck, Studio, and Settings.

/** Subtle 14dp radial dot-matrix background matching showcase .dot-bg. */
@Composable
fun Modifier.nothingDotMatrixBg(
    spacingDp: Float = 14f,
    radiusDp: Float = 1f,
): Modifier {
    if (LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL) return this
    val dotColor = NothingColors.dotGrid
    return this.drawBehind {
        val step = spacingDp.dp.toPx()
        val r = radiusDp.dp.toPx()
        var y = step / 2f
        while (y < size.height) {
            var x = step / 2f
            while (x < size.width) {
                drawCircle(color = dotColor, radius = r, center = Offset(x, y))
                x += step
            }
            y += step
        }
    }
}

/** Uppercase Space Mono eyebrow with optional 5x5 .reddot square marker. */
@Composable
fun NothingEyebrow(
    text: String,
    modifier: Modifier = Modifier,
    showRedDot: Boolean = false,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (showRedDot) {
            NothingRedDot(size = 5f)
        }
        val material = LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL
        Text(
            text = if (material) text else text.uppercase(),
            style =
                MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (material) 11.sp else 9.sp,
                    letterSpacing = if (material) 0.15.sp else 0.72.sp,
                ),
            color = color,
            fontFamily = NothingFonts.mono(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Rounded-6dp micro status/capability badge matching showcase .micro-tag. */
@Composable
fun NothingMicroTag(
    text: String,
    modifier: Modifier = Modifier,
    tone: NothingBadgeTone = NothingBadgeTone.NEUTRAL,
) {
    val material = LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL
    val (bg, fg) =
        when (tone) {
            NothingBadgeTone.NEUTRAL ->
                (if (material) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceVariant) to
                    MaterialTheme.colorScheme.onSurfaceVariant
            NothingBadgeTone.GREEN -> NothingColors.successSubtle to NothingColors.success
            NothingBadgeTone.AMBER -> NothingColors.warningSubtle to NothingColors.warning
            NothingBadgeTone.RED -> NothingColors.accentSubtle to NothingColors.accent
        }
    Surface(
        color = bg,
        shape = if (material) RoundedCornerShape(8.dp) else NothingShapes.microTag,
        modifier = modifier,
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 0.48.sp),
            color = fg,
            fontFamily = NothingFonts.mono(),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

/** Pill diff readout matching showcase .diff-pill. */
@Composable
fun NothingDiffPill(
    text: String,
    modifier: Modifier = Modifier,
    tone: NothingBadgeTone = NothingBadgeTone.NEUTRAL,
) {
    val (bg, fg) =
        when (tone) {
            NothingBadgeTone.NEUTRAL -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
            NothingBadgeTone.GREEN -> NothingColors.successSubtle to NothingColors.success
            NothingBadgeTone.AMBER -> NothingColors.warningSubtle to NothingColors.warning
            NothingBadgeTone.RED -> NothingColors.accentSubtle to NothingColors.accent
        }
    Surface(
        color = bg,
        shape = NothingShapes.pill,
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = fg,
            fontFamily = NothingFonts.mono(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

/** Borderless matte pill search input matching showcase .search-pill. */
@Composable
fun NothingSearchPill(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val material = LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL
    Surface(
        color = if (material) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
        shape = if (material) RoundedCornerShape(16.dp) else NothingShapes.pill,
        modifier = modifier.fillMaxWidth().height(if (material) 44.dp else 38.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.showcase_search),
                contentDescription = null,
                tint = NothingColors.muted,
                modifier = Modifier.size(16.dp),
            )
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = NothingColors.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle =
                        MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFamily = if (material) NothingFonts.sans() else SpaceGrotesk,
                        ),
                    cursorBrush = SolidColor(NothingColors.accent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (value.isNotEmpty()) {
                Box(
                    modifier =
                        Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onValueChange("") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.showcase_close),
                        contentDescription = stringResource(StringsR.string.ui_clear_search),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

/** Circular header/action icon button matching showcase .circle-btn. */
@Composable
fun NothingCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sizeDp: Float = 36f,
    active: Boolean = false,
    subtle: Boolean = false,
    inverted: Boolean = false,
    alertDot: Boolean = false,
    badgeCount: Int = 0,
    enabled: Boolean = true,
    tint: Color? = null,
    backgroundColor: Color? = null,
    iconSizeDp: Float? = null,
) {
    val bg =
        backgroundColor
            ?: when {
                active -> MaterialTheme.colorScheme.primary
                inverted -> NothingColors.invPill
                subtle -> MaterialTheme.colorScheme.surfaceVariant
                else -> MaterialTheme.colorScheme.surface
            }
    val fg =
        when {
            !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
            tint != null -> tint
            active -> MaterialTheme.colorScheme.onPrimary
            inverted -> MaterialTheme.colorScheme.inverseOnSurface
            else -> MaterialTheme.colorScheme.onSurface
        }
    Box(modifier = modifier) {
        Box(
            modifier =
                Modifier
                    .size(sizeDp.dp)
                    .clip(CircleShape)
                    .background(bg)
                    .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = fg,
                modifier = Modifier.size((iconSizeDp ?: minOf(16f, sizeDp * 0.62f)).dp),
            )
        }
        if (badgeCount > 0) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                        .defaultMinSize(minWidth = 14.dp)
                        .height(14.dp)
                        .clip(CircleShape)
                        .background(NothingColors.accent)
                        .padding(horizontal = 3.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = badgeCount.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                    color = Color.White,
                    fontFamily = NothingFonts.mono(),
                    fontWeight = FontWeight.Bold,
                )
            }
        } else if (alertDot) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-4).dp, y = 4.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(NothingColors.accent)
                        .border(1.5.dp, MaterialTheme.colorScheme.background, CircleShape),
            )
        }
    }
}

/** Compact 20dp-radius matte card matching showcase .tile.compact. */
@Composable
fun NothingCardCompact(
    modifier: Modifier = Modifier,
    dotGrid: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = themeCardShape(compact = true),
        tonalElevation = nothingCardTonalElevation(),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier =
                Modifier
                    .then(if (dotGrid) Modifier.nothingDotMatrixBg() else Modifier)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            content = content,
        )
    }
}

/** Vertical signal-rail item matching showcase .rail-item. */
@Composable
fun NothingSignalRailItem(
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    iconTone: NothingPodTone = NothingPodTone.DEFAULT,
    lineLit: Boolean = false,
    isLast: Boolean = false,
    onCardClick: (() -> Unit)? = null,
    iconBitmap: ImageBitmap? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val lineColor = if (lineLit) NothingColors.success else NothingColors.lineStrong
    val iconTint =
        when (iconTone) {
            NothingPodTone.DEFAULT -> MaterialTheme.colorScheme.onSurface
            NothingPodTone.INVERTED -> MaterialTheme.colorScheme.inverseOnSurface
            NothingPodTone.RED -> NothingColors.accent
            NothingPodTone.GREEN -> NothingColors.success
            NothingPodTone.AMBER -> NothingColors.warning
        }
    Row(
        modifier = modifier.fillMaxWidth().drawBehind {
            if (!isLast) {
                val x = 16.dp.toPx()
                drawLine(lineColor, Offset(x, 36.dp.toPx()), Offset(x, size.height + 4.dp.toPx()), strokeWidth = 1.dp.toPx())
            }
        },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        NothingIconCircle(size = 32f, tone = iconTone, backgroundColor = if (iconBitmap != null) MaterialTheme.colorScheme.surfaceVariant else null) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)),
                )
            } else if (icon != null) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
            }
        }
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = NothingShapes.railCard,
            modifier =
                Modifier
                    .weight(1f)
                    .padding(bottom = if (isLast) 0.dp else 12.dp)
                    .then(if (onCardClick != null) Modifier.clickable(onClick = onCardClick) else Modifier),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                content = content,
            )
        }
    }
}

/** Shared Ultra Dim calibrated hardware ruler card matching showcase renderDimRuler(). */
@Composable
fun UltraDimRulerCard(
    dimPercent: Int,
    dimPaused: Boolean,
    onDimChange: (Int) -> Unit,
    onPause5m: () -> Unit,
    onPause15m: () -> Unit,
    onPauseIndefinite: () -> Unit,
    onResume: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clamped = dimPercent.coerceIn(0, 75)
    NothingCard(dotGrid = true, modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = if (clamped == 0) stringResource(StringsR.string.ui_off_upper) else stringResource(StringsR.string.cfg_n_percent, clamped),
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = NothingFonts.doto(),
            )
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                NothingEyebrow(
                    text =
                        when {
                            clamped == 0 -> stringResource(StringsR.string.ui_idle)
                            dimPaused -> stringResource(StringsR.string.ui_paused)
                            else -> stringResource(StringsR.string.ui_ultra_dim)
                        },
                    showRedDot = clamped > 0 && !dimPaused,
                    color = if (dimPaused) NothingColors.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                NothingMicroTag(text = stringResource(StringsR.string.ui_swipe_repost_on), tone = NothingBadgeTone.GREEN)
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        NothingDimRuler(percent = clamped, onPercentChange = onDimChange)
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(0, 25, 50, 75).forEach { step ->
                val selected = clamped == step
                Surface(
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    shape = NothingShapes.pill,
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(32.dp)
                            .clickable { onDimChange(step) },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (step == 0) stringResource(StringsR.string.state_off) else stringResource(StringsR.string.cfg_n_percent, step),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = SpaceGrotesk, fontSize = 11.sp),
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        NothingDivider()
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(StringsR.string.ui_auto_repost_note),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (dimPaused) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = NothingShapes.pill,
                        modifier = Modifier.clickable(onClick = onResume),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = stringResource(StringsR.string.ui_resume),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = SpaceGrotesk, fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = NothingShapes.pill,
                        modifier = Modifier.clickable(onClick = onPause5m),
                    ) {
                        Text(
                            text = "+5m",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = SpaceGrotesk, fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = NothingShapes.pill,
                        modifier = Modifier.clickable(onClick = onPause15m),
                    ) {
                        Text(
                            text = "+15m",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = SpaceGrotesk, fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = NothingShapes.pill,
                        modifier = Modifier.clickable(onClick = onPauseIndefinite),
                    ) {
                        Text(
                            text = stringResource(StringsR.string.dim_pause_until_on),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = SpaceGrotesk, fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Circular LED dot progress bar with optional crimson leading edge. */
@Composable
fun NothingLedBar(
    total: Int,
    filled: Int,
    modifier: Modifier = Modifier,
    inverted: Boolean = false,
    activeColor: Color = Color.Unspecified,
    dotSizeDp: Float = 6f,
    spreadAcross: Boolean = false,
) {
    val resolvedActive = if (activeColor == Color.Unspecified) NothingColors.accent else activeColor
    val safeTotal = total.coerceAtLeast(1)
    val safeFilled = filled.coerceIn(0, safeTotal)
    val litColor = if (inverted) MaterialTheme.colorScheme.inverseOnSurface else MaterialTheme.colorScheme.onSurface
    val unlitColor =
        if (inverted) {
            NothingColors.invDotOff
        } else {
            MaterialTheme.colorScheme.outlineVariant
        }
    Row(
        modifier = if (spreadAcross) modifier.fillMaxWidth() else modifier,
        horizontalArrangement = if (spreadAcross) Arrangement.SpaceBetween else Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 0 until safeTotal) {
            val isHead = i == safeFilled - 1 && safeFilled > 0
            val color =
                when {
                    isHead -> resolvedActive
                    i < safeFilled -> litColor
                    else -> unlitColor
                }
            Box(
                modifier =
                    Modifier
                        .size((if (isHead) dotSizeDp + 1f else dotSizeDp).dp)
                        .clip(CircleShape)
                        .background(color),
            )
        }
    }
}

/** Calibrated 21-tick dimmer ruler (0..100% in 5% steps) with crimson needle dot. */
@Composable
fun NothingDimRuler(
    percent: Int,
    onPercentChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clamped = percent.coerceIn(0, 75)
    val activeStep = (clamped * 20f / 75f).roundToInt().coerceIn(0, 20)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(44.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            for (step in 0..20) {
                val value = (step * 75f / 20f).roundToInt()
                val major = step % 5 == 0
                val isCurrent = step == activeStep
                val isLit = step < activeStep && clamped > 0
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { onPercentChange(value) },
                ) {
                    if (isCurrent) {
                        Box(
                            modifier =
                                Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(NothingColors.accent),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Box(
                        modifier =
                            Modifier
                                .width(if (isCurrent) 2.5.dp else 1.5.dp)
                                .height(
                                    when {
                                        isCurrent -> 28.dp
                                        major -> 22.dp
                                        else -> 11.dp
                                    },
                                ).clip(NothingShapes.pill)
                                .background(
                                    when {
                                        isCurrent -> NothingColors.accent
                                        isLit -> MaterialTheme.colorScheme.onSurface
                                        major -> MaterialTheme.colorScheme.onSurfaceVariant
                                        else -> NothingColors.muted
                                    },
                                ),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            listOf("0", "25", "50", "75").forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = NothingColors.muted,
                    fontFamily = NothingFonts.mono(),
                )
            }
        }
    }
}

/** Calm monochrome/semantic filter pill matching showcase .fchip. */
@Composable
fun NothingFilterChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onCard: Boolean = false,
    tone: NothingBadgeTone = NothingBadgeTone.NEUTRAL,
    compact: Boolean = false,
) {
    val material = LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL
    val bg =
        when {
            selected && tone == NothingBadgeTone.NEUTRAL ->
                if (material) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primary
            tone == NothingBadgeTone.GREEN -> NothingColors.successSubtle
            tone == NothingBadgeTone.AMBER -> NothingColors.warningSubtle
            tone == NothingBadgeTone.RED -> NothingColors.accentSubtle
            onCard -> if (material) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceVariant
            else -> if (material) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface
        }
    val fg =
        when {
            selected && tone == NothingBadgeTone.NEUTRAL ->
                if (material) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimary
            tone == NothingBadgeTone.GREEN -> NothingColors.success
            tone == NothingBadgeTone.AMBER -> NothingColors.warning
            tone == NothingBadgeTone.RED -> NothingColors.accent
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
    Surface(
        color = bg,
        shape = if (material) RoundedCornerShape(12.dp) else NothingShapes.pill,
        modifier =
            modifier
                .defaultMinSize(minHeight = if (compact) 22.dp else if (material) 32.dp else 28.dp)
                .selectable(selected, role = Role.Tab, onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = if (compact) 10.dp else 14.dp, vertical = if (compact) 5.dp else 6.dp),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = if (compact) 10.sp else 12.sp, lineHeight = 15.sp, fontFamily = NothingFonts.sans()),
                color = fg,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
