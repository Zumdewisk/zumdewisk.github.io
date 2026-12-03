package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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

    val cardModifier = if (onClick != null) {
        modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
    } else {
        modifier.fillMaxWidth()
    }

    Card(
        modifier = cardModifier,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = resolvedBg),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (colors.isDark) 0.dp else 1.dp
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
