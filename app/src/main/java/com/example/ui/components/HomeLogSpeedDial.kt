package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MacroCarbs
import com.example.ui.theme.MacroFat
import com.example.ui.theme.MacroFiber
import com.example.ui.theme.MacroProtein
import com.example.ui.theme.OnEmeraldPrimary
import com.example.ui.theme.ZevraTheme

private data class LogSpeedDialOption(
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val containerColor: Color,
    val iconTint: Color,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun HomeLogSpeedDial(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelectAiCamera: () -> Unit,
    onSelectBarcode: () -> Unit,
    onSelectNutritionTable: () -> Unit,
    onSelectManual: () -> Unit,
    onSelectVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (expanded) {
        BackHandler {
            onExpandedChange(false)
        }
    }

    val options = remember(
        onSelectAiCamera,
        onSelectBarcode,
        onSelectNutritionTable,
        onSelectManual,
        onSelectVoice
    ) {
        listOf(
            LogSpeedDialOption(
                label = "AI-kamera",
                subtitle = "Fota tallrik eller maträtt",
                icon = Icons.Default.PhotoCamera,
                containerColor = EmeraldPrimary,
                iconTint = OnEmeraldPrimary,
                testTag = "log_option_ai_camera",
                onClick = onSelectAiCamera
            ),
            LogSpeedDialOption(
                label = "Streckkod",
                subtitle = "Skanna EAN på förpackning",
                icon = Icons.Default.QrCodeScanner,
                containerColor = MacroProtein,
                iconTint = Color.White,
                testTag = "log_option_barcode",
                onClick = onSelectBarcode
            ),
            LogSpeedDialOption(
                label = "Näringstabell",
                subtitle = "Läs av näringsvärde per 100g",
                icon = Icons.Default.ReceiptLong,
                containerColor = MacroCarbs,
                iconTint = OnEmeraldPrimary,
                testTag = "log_option_table",
                onClick = onSelectNutritionTable
            ),
            LogSpeedDialOption(
                label = "Sök & manuellt",
                subtitle = "Svensk databas, favoriter & eget",
                icon = Icons.Default.EditNote,
                containerColor = MacroFiber,
                iconTint = Color.White,
                testTag = "log_option_manual",
                onClick = onSelectManual
            ),
            LogSpeedDialOption(
                label = "Röstläge",
                subtitle = "Berätta vad du åt med AI",
                icon = Icons.Default.Mic,
                containerColor = MacroFat,
                iconTint = Color.White,
                testTag = "log_option_voice",
                onClick = onSelectVoice
            )
        )
    }

    val rotation by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "fab_rotation"
    )

    Box(modifier = modifier.fillMaxSize()) {
        // Dimmed backdrop when expanded
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(animationSpec = tween(180)),
            exit = fadeOut(animationSpec = tween(150))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        onExpandedChange(false)
                    }
                    .testTag("home_log_backdrop")
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(150)) + slideInVertically(initialOffsetY = { it / 2 }),
                exit = fadeOut(tween(100))
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ZevraTheme.colors.surfaceElevated,
                    border = BorderStroke(1.dp, ZevraTheme.colors.brandPrimary.copy(alpha = 0.35f)),
                    shadowElevation = 4.dp
                ) {
                    Text(
                        text = "Välj sätt att registrera mat",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = ZevraTheme.colors.accentText,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }

            // Staggered Lifesum-style speed-dial options
            options.forEachIndexed { index, option ->
                val reverseOrder = options.size - 1 - index
                val delayMs = reverseOrder * 25
                AnimatedVisibility(
                    visible = expanded,
                    enter = fadeIn(animationSpec = tween(durationMillis = 160, delayMillis = delayMs)) +
                        slideInVertically(
                            initialOffsetY = { it / 2 },
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) +
                        scaleIn(
                            initialScale = 0.86f,
                            animationSpec = tween(durationMillis = 160, delayMillis = delayMs)
                        ),
                    exit = fadeOut(animationSpec = tween(durationMillis = 110)) +
                        slideOutVertically(
                            targetOffsetY = { it / 3 },
                            animationSpec = tween(durationMillis = 110)
                        ) +
                        scaleOut(targetScale = 0.9f, animationSpec = tween(durationMillis = 110))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(28.dp))
                            .clickable {
                                onExpandedChange(false)
                                option.onClick()
                            }
                            .testTag(option.testTag)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ZevraTheme.colors.surface,
                            tonalElevation = 2.dp,
                            shadowElevation = 6.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Text(
                                    text = option.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .shadow(8.dp, CircleShape)
                                .clip(CircleShape)
                                .background(option.containerColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = option.label,
                                tint = option.iconTint,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            // Primary "+" FAB at bottom-right
            FloatingActionButton(
                onClick = { onExpandedChange(!expanded) },
                shape = CircleShape,
                containerColor = if (expanded) ZevraTheme.colors.surface else ZevraTheme.colors.brandPrimary,
                contentColor = if (expanded) MaterialTheme.colorScheme.onSurface else ZevraTheme.colors.onBrandPrimary,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 8.dp,
                    pressedElevation = 12.dp
                ),
                modifier = Modifier
                    .size(58.dp)
                    .testTag("home_log_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = if (expanded) "Stäng loggningsmeny" else "Logga mat",
                    modifier = Modifier
                        .size(28.dp)
                        .rotate(rotation)
                )
            }
        }
    }
}
