package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ZevraTheme

enum class ZevraBannerType {
    Success,
    Warning,
    Error,
    Info
}

data class ZevraSegmentTab(
    val title: String,
    val icon: ImageVector? = null,
    val testTag: String? = null
)

/**
 * Standard Zevra card with 16dp (default) or 20dp (hero) corner radius and clean tonal surface
 * without unnecessary heavy borders.
 */
@Composable
fun ZevraCard(
    modifier: Modifier = Modifier,
    hero: Boolean = false,
    highlighted: Boolean = false,
    containerColor: Color? = null,
    contentPadding: Dp? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = ZevraTheme.colors
    val spacing = ZevraTheme.spacing
    val radii = ZevraTheme.radii

    val cornerRadius = if (hero) radii.cardHero else radii.card
    val shape = RoundedCornerShape(cornerRadius)
    val resolvedBg = containerColor ?: if (highlighted) colors.surfaceTint else colors.surface
    val border = if (highlighted) {
        BorderStroke(1.dp, colors.brandPrimary.copy(alpha = 0.45f))
    } else {
        null
    }
    val padding = contentPadding ?: if (hero) spacing.cardPaddingLarge else spacing.cardPadding

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.986f else 1f,
        animationSpec = tween(durationMillis = 90, easing = FastOutSlowInEasing),
        label = "zevra_card_press_scale"
    )

    val cardModifier = if (onClick != null) {
        modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
    } else {
        modifier.fillMaxWidth()
    }

    Card(
        modifier = cardModifier,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = resolvedBg),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (colors.isDark) 0.dp else if (hero) 2.dp else 1.dp
        ),
        border = border
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding),
            content = content
        )
    }
}

/**
 * Subtle tonal container (16dp radius, zero border) for nested items, empty states, or summary strips.
 */
@Composable
fun ZevraSubtleSurface(
    modifier: Modifier = Modifier,
    color: Color = ZevraTheme.colors.surfaceSubtle,
    radius: Dp = ZevraTheme.radii.card,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(radius)
    val mod = if (onClick != null) {
        modifier
            .clip(shape)
            .clickable(onClick = onClick)
    } else {
        modifier
    }

    Surface(
        modifier = mod,
        shape = shape,
        color = color,
        content = content
    )
}

/**
 * Consistent icon badge (12dp rounded square or circle) with subtle tinted backdrop.
 */
@Composable
fun ZevraIconBadge(
    icon: ImageVector,
    tint: Color = ZevraTheme.colors.accentText,
    containerColor: Color = ZevraTheme.colors.brandPrimary.copy(alpha = 0.14f),
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    circular: Boolean = false,
    contentDescription: String? = null
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(if (circular) CircleShape else RoundedCornerShape(12.dp))
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Enforces clear typographic contrast between section titles and descriptions.
 */
@Composable
fun ZevraSectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    leadingTint: Color = ZevraTheme.colors.accentText,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (leadingIcon != null) {
                ZevraIconBadge(
                    icon = leadingIcon,
                    tint = leadingTint,
                    containerColor = leadingTint.copy(alpha = 0.14f),
                    size = 38.dp,
                    iconSize = 19.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

/**
 * Shared Date Navigator used consistently across Dashboard, Food Diary, and Activity screens.
 */
@Composable
fun ZevraDateNavigator(
    dateLabel: String,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenDatePicker: (() -> Unit)? = null,
    prevTestTag: String? = null,
    nextTestTag: String? = null,
    pickerTestTag: String? = null
) {
    val colors = ZevraTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ZevraTheme.radii.card),
        color = colors.surface,
        tonalElevation = if (colors.isDark) 0.dp else 1.dp,
        shadowElevation = if (colors.isDark) 0.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onPreviousDay,
                modifier = Modifier
                    .size(48.dp)
                    .let { if (prevTestTag != null) it.testTag(prevTestTag) else it }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Föregående dag",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .let { mod ->
                        if (onOpenDatePicker != null) mod.clickable(onClick = onOpenDatePicker) else mod
                    }
                    .let { if (pickerTestTag != null) it.testTag(pickerTestTag) else it }
                    .padding(horizontal = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = if (onOpenDatePicker != null) "Välj datum" else null,
                    tint = colors.accentText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onNextDay,
                modifier = Modifier
                    .size(48.dp)
                    .let { if (nextTestTag != null) it.testTag(nextTestTag) else it }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Nästa dag",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

/**
 * Shared Segmented Tab Bar across Training/Health, Stats, Recipes, Weight, Manual Entry, and Auth.
 */
@Composable
fun ZevraSegmentedTabs(
    tabs: List<ZevraSegmentTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZevraTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ZevraTheme.radii.card),
        color = colors.surfaceSubtle
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = selectedIndex == index
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) colors.brandPrimary else Color.Transparent,
                    animationSpec = tween(200, easing = FastOutSlowInEasing),
                    label = "segment_bg_$index"
                )
                val fgColor by animateColorAsState(
                    targetValue = if (isSelected) colors.onBrandPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(200, easing = FastOutSlowInEasing),
                    label = "segment_fg_$index"
                )

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(index) }
                        .let { if (tab.testTag != null) it.testTag(tab.testTag) else it },
                    shape = RoundedCornerShape(12.dp),
                    color = bgColor
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (tab.icon != null) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                tint = fgColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                        }
                        Text(
                            text = tab.title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = fgColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Shared macro / water stat pill with subtle tonal background (no unnecessary borders).
 */
@Composable
fun ZevraMacroPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
    subtext: String? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = if (ZevraTheme.colors.isDark) 0.14f else 0.10f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum"
                ),
                color = color,
                maxLines = 1
            )
            if (!subtext.isNullOrBlank()) {
                Text(
                    text = subtext,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Primary brand CTA button (#00C274 container + accessible dark ink) with loading state.
 */
@Composable
fun ZevraPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    loadingText: String? = null,
    icon: ImageVector? = null
) {
    val colors = ZevraTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(ZevraTheme.radii.button),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.brandPrimary,
            contentColor = colors.onBrandPrimary,
            disabledContainerColor = colors.surfaceSubtle,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = colors.onBrandPrimary
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = loadingText ?: text,
                style = MaterialTheme.typography.labelLarge
            )
        } else {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Clean secondary tonal / outlined button matching Zevra's 16dp geometry.
 */
@Composable
fun ZevraSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    contentColor: Color = ZevraTheme.colors.accentText
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(ZevraTheme.radii.button),
        border = BorderStroke(1.dp, ZevraTheme.colors.subtleOutline),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = contentColor),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Animated feedback banner supporting Light & Dark themes for success, warning, error, and info.
 */
@Composable
fun ZevraStatusBanner(
    visible: Boolean,
    message: String,
    type: ZevraBannerType,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val colors = ZevraTheme.colors
    val (bg, fg, icon) = when (type) {
        ZevraBannerType.Success -> Triple(
            colors.successContainer,
            colors.onSuccessContainer,
            Icons.Default.CheckCircle
        )
        ZevraBannerType.Warning -> Triple(
            colors.warningContainer,
            colors.onWarningContainer,
            Icons.Default.WarningAmber
        )
        ZevraBannerType.Error -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            Icons.Default.ErrorOutline
        )
        ZevraBannerType.Info -> Triple(
            colors.surfaceSubtle,
            MaterialTheme.colorScheme.onSurface,
            Icons.Default.Info
        )
    }

    AnimatedVisibility(
        visible = visible && message.isNotBlank(),
        enter = fadeIn(tween(180)) + expandVertically(tween(200)),
        exit = fadeOut(tween(150)) + shrinkVertically(tween(180))
    ) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .let { mod -> if (onClick != null) mod.clickable(onClick = onClick) else mod },
            shape = RoundedCornerShape(14.dp),
            color = bg
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = fg,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * Styled Zevra Snackbar with subtle emerald/error accent.
 */
@Composable
fun ZevraSnackbar(
    snackbarData: SnackbarData,
    modifier: Modifier = Modifier
) {
    val colors = ZevraTheme.colors
    val message = snackbarData.visuals.message
    val isError = message.contains("Kunde inte", ignoreCase = true) ||
        message.contains("misslyckades", ignoreCase = true) ||
        message.contains("fel", ignoreCase = true)

    Snackbar(
        snackbarData = snackbarData,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        containerColor = if (isError) MaterialTheme.colorScheme.errorContainer else colors.surfaceElevated,
        contentColor = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
        actionColor = colors.brandPrimary
    )
}

/**
 * Discrete micro-scale spring pulse whenever a registration key changes (e.g., water logged, meal added).
 */
fun Modifier.zevraRegistrationPulse(triggerKey: Any?): Modifier = composed {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(triggerKey) {
        if (triggerKey != null && triggerKey != 0 && triggerKey != 0L && triggerKey != false) {
            scale.animateTo(
                targetValue = 1.022f,
                animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing)
            )
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }
    this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/**
 * Collapsible section card to reduce cognitive load for secondary details while preserving instant access.
 */
@Composable
fun ZevraCollapsibleCard(
    title: String,
    subtitle: String? = null,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    leadingTint: Color = ZevraTheme.colors.accentText,
    summaryBadge: String? = null,
    highlighted: Boolean = false,
    containerColor: Color? = null,
    headerTestTag: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = ZevraTheme.colors
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "collapsible_chevron"
    )

    ZevraCard(
        modifier = modifier,
        hero = false,
        highlighted = highlighted,
        containerColor = containerColor,
        contentPadding = 16.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(
                    role = Role.Button,
                    onClickLabel = if (expanded) "Dölj $title" else "Visa $title",
                    onClick = onToggle
                )
                .let { if (headerTestTag != null) it.testTag(headerTestTag) else it }
                .semantics(mergeDescendants = true) {
                    contentDescription = "$title, ${if (expanded) "utfälld" else "hopfälld"}"
                },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (leadingIcon != null) {
                    ZevraIconBadge(
                        icon = leadingIcon,
                        tint = leadingTint,
                        containerColor = leadingTint.copy(alpha = 0.14f),
                        size = 38.dp,
                        iconSize = 19.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!summaryBadge.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surfaceTint
                    ) {
                        Text(
                            text = summaryBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.accentText,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Fäll ihop" else "Fäll ut",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer { rotationZ = chevronRotation }
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(190, easing = FastOutSlowInEasing)) + fadeOut(tween(140))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                content = content
            )
        }
    }
}

/**
 * Crafted empty state card/panel with icon badge, guidance copy, and optional action button.
 */
@Composable
fun ZevraEmptyState(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    iconTint: Color = ZevraTheme.colors.accentText,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    actionTestTag: String? = null
) {
    val colors = ZevraTheme.colors
    ZevraSubtleSurface(
        color = colors.surfaceSubtle,
        radius = ZevraTheme.radii.cardHero,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ZevraIconBadge(
                icon = icon,
                tint = iconTint,
                containerColor = iconTint.copy(alpha = 0.14f),
                size = 52.dp,
                iconSize = 26.dp,
                circular = true
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Spacer(modifier = Modifier.height(2.dp))
                ZevraSecondaryButton(
                    text = actionLabel,
                    onClick = onAction,
                    contentColor = iconTint,
                    modifier = Modifier.let { if (actionTestTag != null) it.testTag(actionTestTag) else it }
                )
            }
        }
    }
}

/**
 * Crafted error state card with clear recovery / retry CTA.
 */
@Composable
fun ZevraErrorState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    retryLabel: String? = "Försök igen",
    onRetry: (() -> Unit)? = null,
    retryTestTag: String? = null
) {
    ZevraSubtleSurface(
        color = MaterialTheme.colorScheme.errorContainer,
        radius = ZevraTheme.radii.card,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ZevraIconBadge(
                    icon = Icons.Default.ErrorOutline,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    containerColor = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.12f),
                    size = 38.dp,
                    iconSize = 20.dp,
                    circular = true
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.90f)
                    )
                }
            }
            if (!retryLabel.isNullOrBlank() && onRetry != null) {
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.onErrorContainer,
                        contentColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .let { if (retryTestTag != null) it.testTag(retryTestTag) else it }
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(retryLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/**
 * Lightweight horizontal shimmer skeleton bar for AI and async loading states.
 */
@Composable
fun ZevraShimmerBox(
    modifier: Modifier = Modifier,
    radius: Dp = 12.dp
) {
    val colors = ZevraTheme.colors
    val transition = rememberInfiniteTransition(label = "zevra_shimmer")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_shift"
    )
    val base = colors.surfaceSubtle
    val highlight = if (colors.isDark) colors.surfaceElevated else Color.White.copy(alpha = 0.85f)
    val brush = Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(shift - 320f, 0f),
        end = Offset(shift, 120f)
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(radius))
            .background(brush)
    )
}

/**
 * Polished AI loading skeleton card used during Gemini analysis or meal-plan generation.
 */
@Composable
fun ZevraAiLoadingCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val colors = ZevraTheme.colors
    ZevraCard(
        hero = true,
        highlighted = true,
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ZevraIconBadge(
                    icon = Icons.Default.AutoAwesome,
                    tint = colors.accentText,
                    containerColor = colors.brandPrimary.copy(alpha = 0.16f),
                    size = 40.dp,
                    iconSize = 20.dp,
                    circular = true
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = colors.brandPrimary
                )
            }
            ZevraShimmerBox(modifier = Modifier.fillMaxWidth().height(16.dp), radius = 8.dp)
            ZevraShimmerBox(modifier = Modifier.fillMaxWidth(0.78f).height(16.dp), radius = 8.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ZevraShimmerBox(modifier = Modifier.weight(1f).height(44.dp), radius = 14.dp)
                ZevraShimmerBox(modifier = Modifier.weight(1f).height(44.dp), radius = 14.dp)
                ZevraShimmerBox(modifier = Modifier.weight(1f).height(44.dp), radius = 14.dp)
            }
        }
    }
}

data class ZevraMealSavedEvent(
    val id: Long = System.currentTimeMillis(),
    val mealName: String,
    val mealType: String,
    val calories: Int,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0
)

/**
 * Celebratory floating confirmation toast displayed at the top of the screen when a meal is
 * successfully saved in Firestore. Auto-dismisses smoothly and never blocks interaction.
 */
@Composable
fun ZevraMealSavedConfirmationToast(
    event: ZevraMealSavedEvent?,
    showViewDiaryAction: Boolean,
    onViewDiary: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZevraTheme.colors
    val radii = ZevraTheme.radii

    AnimatedVisibility(
        visible = event != null,
        enter = fadeIn(tween(180)) + androidx.compose.animation.slideInVertically(
            initialOffsetY = { -it },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ),
        exit = fadeOut(tween(160)) + androidx.compose.animation.slideOutVertically(
            targetOffsetY = { -it },
            animationSpec = tween(160)
        ),
        modifier = modifier
    ) {
        if (event != null) {
            val categoryLabel = when (event.mealType.lowercase()) {
                "frukost" -> "Frukost"
                "lunch" -> "Lunch"
                "middag" -> "Middag"
                "mellanmal" -> "Mellanmål"
                else -> "Dagbok"
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .zevraRegistrationPulse(event.id)
                    .clip(RoundedCornerShape(radii.cardHero))
                    .clickable(onClick = onDismiss)
                    .testTag("meal_saved_confirmation_banner"),
                shape = RoundedCornerShape(radii.cardHero),
                colors = CardDefaults.cardColors(containerColor = colors.surfaceElevated),
                border = BorderStroke(1.2.dp, colors.brandPrimary.copy(alpha = 0.55f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ZevraIconBadge(
                        icon = Icons.Default.CheckCircle,
                        tint = colors.onBrandPrimary,
                        containerColor = colors.brandPrimary,
                        size = 42.dp,
                        iconSize = 24.dp,
                        circular = true,
                        contentDescription = "Måltid sparad"
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Registrerad!",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.surfaceTint
                            ) {
                                Text(
                                    text = categoryLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.accentText,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = event.mealName,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = "+${event.calories} kcal • P ${event.proteinG.toInt()}g • K ${event.carbsG.toInt()}g • F ${event.fatG.toInt()}g",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = colors.accentText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (showViewDiaryAction) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.brandPrimary.copy(alpha = 0.14f),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onDismiss()
                                    onViewDiary()
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Dagbok",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.accentText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

