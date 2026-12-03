package com.example.ui.scanner

import android.graphics.Bitmap
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AiFoodCorrection
import com.example.data.model.AiMealCorrectionResult
import com.example.data.model.FoodIngredient
import com.example.data.repository.AiNutritionService
import com.example.ui.components.KeyboardAwareModalBottomSheet
import com.example.ui.components.ZevraAiLoadingCard
import com.example.ui.components.ZevraErrorState
import com.example.ui.components.ZevraIconBadge
import com.example.ui.components.ZevraPrimaryButton
import com.example.ui.components.ZevraSubtleSurface
import com.example.ui.theme.ZevraTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiCorrectionSheet(
    originalMealName: String,
    currentCalories: Int,
    currentIngredients: List<FoodIngredient>,
    imageBitmap: Bitmap? = null,
    learnedCorrections: List<AiFoodCorrection>,
    aiNutritionService: AiNutritionService,
    onDismiss: () -> Unit,
    onApplyCorrection: suspend (AiMealCorrectionResult, AiFoodCorrection?) -> Result<Unit>,
    onDeleteLearnedRule: ((String) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    val zevraColors = ZevraTheme.colors
    val zevraRadii = ZevraTheme.radii

    var feedbackText by remember { mutableStateOf("") }
    var saveToMemory by remember { mutableStateOf(true) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showLearnedMemory by remember { mutableStateOf(false) }

    val quickSuggestions = listOf(
        "Det här är egentligen " to "Fel maträtt",
        "Köttet/proteinet är egentligen " to "Fel protein",
        "Såsen/tillbehöret är " to "Annan sås/tillbehör",
        "Portionsvikten är ca " to "Fel mängd (g)"
    )

    KeyboardAwareModalBottomSheet(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        sheetState = sheetState,
        containerColor = zevraColors.surface,
        shape = RoundedCornerShape(topStart = zevraRadii.sheet, topEnd = zevraRadii.sheet),
        dismissOnBackWhenKeyboardClosed = !isSubmitting
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    ZevraIconBadge(
                        icon = Icons.Default.Psychology,
                        size = 42.dp,
                        iconSize = 22.dp,
                        circular = true
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Rätta AI:n & lär den",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${originalMealName.ifBlank { "Måltid" }} • $currentCalories kcal",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = { if (!isSubmitting) onDismiss() },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Stäng")
                }
            }

            // Explanation banner
            ZevraSubtleSurface(
                modifier = Modifier.fillMaxWidth(),
                radius = zevraRadii.card,
                color = zevraColors.surfaceTint
            ) {
                Text(
                    text = "Beskriv vad som blev fel. AI:n räknar direkt om rätten, uppdaterar ingredienser och makron, och kommer ihåg din rättelse inför framtida måltider.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }

            // Quick suggestion chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Snabbstart",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickSuggestions.forEach { (prefix, label) ->
                        ZevraSubtleSurface(
                            radius = zevraRadii.pill,
                            color = zevraColors.surfaceSubtle,
                            onClick = {
                                if (!isSubmitting) {
                                    feedbackText = if (feedbackText.isBlank()) {
                                        prefix
                                    } else {
                                        "${feedbackText.trimEnd()} $prefix"
                                    }
                                    errorMessage = null
                                }
                            }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            // Feedback Input Field
            OutlinedTextField(
                value = feedbackText,
                onValueChange = {
                    feedbackText = it
                    if (errorMessage != null) errorMessage = null
                },
                label = { Text("Vad ska AI:n ändra och lära sig?") },
                placeholder = {
                    Text("T.ex. 'Det är kycklingfärs istället för nötfärs och ca 150 g kokt ris'")
                },
                minLines = 3,
                maxLines = 5,
                enabled = !isSubmitting,
                shape = RoundedCornerShape(zevraRadii.card),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_correction_feedback_input")
            )

            // Save to memory switch
            ZevraSubtleSurface(
                modifier = Modifier.fillMaxWidth(),
                radius = zevraRadii.card,
                color = zevraColors.surfaceSubtle
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = "Spara i AI:ns minne",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Kom ihåg denna rättelse för framtida fotoanalyser",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = saveToMemory,
                        onCheckedChange = { if (!isSubmitting) saveToMemory = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = zevraColors.onBrandPrimary,
                            checkedTrackColor = zevraColors.brandPrimary
                        ),
                        modifier = Modifier.testTag("ai_correction_save_memory_switch")
                    )
                }
            }

            if (isSubmitting) {
                ZevraAiLoadingCard(
                    title = "AI:n uppdaterar måltiden",
                    subtitle = "Räknar om ingredienser, vikt och makron enligt din rättelse..."
                )
            } else if (!errorMessage.isNullOrBlank()) {
                ZevraErrorState(
                    title = "Rättelsen kunde inte slutföras",
                    message = errorMessage.orEmpty()
                )
            }

            // Submit Button
            ZevraPrimaryButton(
                text = "Rätta måltiden med AI",
                loadingText = "AI:n rättar och lär sig...",
                isLoading = isSubmitting,
                enabled = !isSubmitting,
                icon = Icons.Default.AutoAwesome,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("submit_ai_correction_button"),
                onClick = {
                    val trimmedFeedback = feedbackText.trim()
                    if (trimmedFeedback.length < 3) {
                        errorMessage = "Beskriv kort vad som blev fel innan du skickar."
                        return@ZevraPrimaryButton
                    }
                    isSubmitting = true
                    errorMessage = null
                    coroutineScope.launch {
                        val result = aiNutritionService.correctMealWithFeedback(
                            originalMealName = originalMealName,
                            currentIngredients = currentIngredients,
                            userFeedback = trimmedFeedback,
                            imageBitmap = imageBitmap,
                            existingRules = learnedCorrections
                        )
                        if (result.isSuccess) {
                            val correctionResult = result.getOrThrow()
                            val learnedEntry = if (saveToMemory) {
                                correctionResult.toAiFoodCorrection(
                                    originalDish = originalMealName.ifBlank { "Måltid" },
                                    userFeedback = trimmedFeedback
                                )
                            } else {
                                null
                            }
                            val applyRes = onApplyCorrection(correctionResult, learnedEntry)
                            isSubmitting = false
                            applyRes.onFailure { throwable ->
                                errorMessage = throwable.localizedMessage
                                    ?: "Kunde inte spara ändringen. Försök igen."
                            }
                        } else {
                            isSubmitting = false
                            errorMessage = result.exceptionOrNull()?.localizedMessage
                                ?: "Kunde inte kontakta Gemini AI just nu. Försök igen."
                        }
                    }
                }
            )

            // Expandable AI Learned Memory Section
            ZevraSubtleSurface(
                modifier = Modifier.fillMaxWidth(),
                radius = zevraRadii.card,
                color = zevraColors.surfaceSubtle,
                onClick = { showLearnedMemory = !showLearnedMemory }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "AI:ns inlärda regler (${learnedCorrections.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = if (showLearnedMemory) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (showLearnedMemory) "Dölj regler" else "Visa regler",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (showLearnedMemory) {
                        Spacer(modifier = Modifier.height(10.dp))
                        if (learnedCorrections.isEmpty()) {
                            Text(
                                text = "Inga inlärda regler ännu. När du rättar en måltid sparas regeln här så AI:n blir smartare för just dina rätter.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                learnedCorrections.forEach { corr ->
                                    val ruleId = corr.id.ifBlank { corr.correctionId }
                                    ZevraSubtleSurface(
                                        modifier = Modifier.fillMaxWidth(),
                                        radius = zevraRadii.pill,
                                        color = zevraColors.surface
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = corr.learningRule,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                if (corr.originalDish.isNotBlank() && corr.correctedDish.isNotBlank()) {
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Text(
                                                        text = "${corr.originalDish} → ${corr.correctedDish}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = zevraColors.accentText
                                                    )
                                                }
                                            }
                                            if (onDeleteLearnedRule != null && ruleId.isNotBlank()) {
                                                IconButton(
                                                    onClick = { onDeleteLearnedRule(ruleId) },
                                                    modifier = Modifier.size(48.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Delete,
                                                        contentDescription = "Ta bort inlärd regel",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
