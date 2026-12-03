package com.example.ui.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.ZevraCard
import com.example.ui.components.ZevraIconBadge
import com.example.ui.components.zevraRegistrationPulse
import com.example.ui.theme.MacroWater
import com.example.ui.theme.ZevraTheme
import com.example.ui.util.triggerConfirmationHaptic
import kotlin.math.roundToInt

@Composable
fun WaterTrackingCard(
    currentMl: Int,
    targetMl: Int,
    onAddWater: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onUndoWater: (Int) -> Unit = {},
    steps: Long = 0L,
    workoutsCount: Int = 0
) {
    val view = LocalView.current
    val safeTarget = targetMl.coerceAtLeast(1)
    val progress = (currentMl.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
    val percentage = ((currentMl.toFloat() / safeTarget.toFloat()) * 100f).roundToInt()

    val smartAdvice = remember(currentMl, targetMl, steps, workoutsCount) {
        WaterReminderManager.evaluateSmartWaterAdvice(currentMl, targetMl, steps, workoutsCount)
    }

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 550),
        label = "water_progress"
    )
    val animatedMl by animateIntAsState(
        targetValue = currentMl,
        animationSpec = tween(durationMillis = 320),
        label = "water_ml_counter"
    )
    val zevraColors = ZevraTheme.colors

    ZevraCard(
        modifier = modifier.zevraRegistrationPulse(currentMl),
        hero = true,
        contentPadding = 16.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ZevraIconBadge(
                    icon = Icons.Default.WaterDrop,
                    tint = MacroWater,
                    containerColor = MacroWater.copy(alpha = 0.14f),
                    size = 38.dp,
                    iconSize = 19.dp,
                    circular = true
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Vattenintag",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$animatedMl / $targetMl ml",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MacroWater
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MacroWater.copy(alpha = 0.14f)
            ) {
                AnimatedContent(
                    targetState = percentage,
                    transitionSpec = {
                        (fadeIn(tween(180)) + scaleIn(initialScale = 0.9f, animationSpec = tween(180)))
                            .togetherWith(fadeOut(tween(120)))
                    },
                    label = "water_percentage_badge"
                ) { pct ->
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = MacroWater,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp),
            color = MacroWater,
            trackColor = MacroWater.copy(alpha = 0.14f),
            strokeCap = StrokeCap.Round
        )

        if (smartAdvice.shouldRemind) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = MacroWater.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "${smartAdvice.suggestionTitle}: ${smartAdvice.suggestionMessage}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = {
                    triggerConfirmationHaptic(view)
                    onUndoWater(250)
                },
                enabled = currentMl > 0,
                modifier = Modifier
                    .weight(0.95f)
                    .height(48.dp)
                    .semantics { contentDescription = "Ångra eller ta bort 250 ml vatten" }
                    .testTag("undo_water_250_button"),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 6.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = zevraColors.surfaceSubtle,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "250 ml",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            FilledTonalButton(
                onClick = {
                    triggerConfirmationHaptic(view)
                    onAddWater(250)
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("add_water_250_button"),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 6.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MacroWater.copy(alpha = 0.14f),
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = MacroWater
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "250 ml",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            FilledTonalButton(
                onClick = {
                    triggerConfirmationHaptic(view)
                    onAddWater(500)
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("add_water_500_button"),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 6.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MacroWater.copy(alpha = 0.20f),
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = MacroWater
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "500 ml",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
