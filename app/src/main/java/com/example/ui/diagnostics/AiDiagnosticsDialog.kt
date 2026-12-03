package com.example.ui.diagnostics

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.data.diagnostics.AiDiagnosticsService
import com.example.data.diagnostics.AppCheckDiagnostics
import com.example.data.diagnostics.VisionTestResult
import com.example.data.repository.AiNutritionService
import com.example.ui.components.KeyboardAwareDialogBackHandler
import com.example.ui.components.ZevraCard
import com.example.ui.components.ZevraIconBadge
import com.example.ui.components.ZevraPrimaryButton
import com.example.ui.components.ZevraSecondaryButton
import com.example.ui.components.ZevraSegmentTab
import com.example.ui.components.ZevraSegmentedTabs
import com.example.ui.components.ZevraSubtleSurface
import com.example.ui.theme.ZevraTheme
import kotlinx.coroutines.launch

@Composable
fun AiDiagnosticsDialog(
    aiNutritionService: AiNutritionService,
    lastCameraBitmap: Bitmap? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val diagnosticsService = remember { AiDiagnosticsService(aiNutritionService) }
    val zevraColors = ZevraTheme.colors
    val zevraRadii = ZevraTheme.radii

    var selectedTab by remember { mutableIntStateOf(0) } // 0: App Check, 1: Testbild, 2: Kamera, 3: JSON

    var appCheckDiag by remember { mutableStateOf<AppCheckDiagnostics?>(null) }
    var isCheckingAppCheck by remember { mutableStateOf(false) }

    var resourceTestResult by remember { mutableStateOf<VisionTestResult?>(null) }
    var isRunningResourceTest by remember { mutableStateOf(false) }

    var cameraTestResult by remember { mutableStateOf<VisionTestResult?>(null) }
    var isRunningCameraTest by remember { mutableStateOf(false) }

    var nonFoodTestResult by remember { mutableStateOf<VisionTestResult?>(null) }
    var isRunningNonFoodTest by remember { mutableStateOf(false) }
    var jsonTestOutput by remember { mutableStateOf<String?>(null) }

    var customDebugTokenInput by remember { mutableStateOf("") }

    // Auto-run App Check test on initial open
    LaunchedEffect(Unit) {
        isCheckingAppCheck = true
        try {
            appCheckDiag = diagnosticsService.verifyAppCheck(context)
        } finally {
            isCheckingAppCheck = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f),
            shape = RoundedCornerShape(zevraRadii.sheet),
            color = zevraColors.surface,
            tonalElevation = if (zevraColors.isDark) 0.dp else 4.dp
        ) {
            KeyboardAwareDialogBackHandler(onDismiss = onDismiss)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ZevraIconBadge(
                            icon = Icons.Default.Security,
                            size = 38.dp,
                            iconSize = 20.dp,
                            circular = true
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "AI- och App Check-diagnostik",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Felsök Firebase, App Check, AI och bildflöde",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Stäng")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Tabs
                ZevraSegmentedTabs(
                    tabs = listOf(
                        ZevraSegmentTab(title = "App Check"),
                        ZevraSegmentTab(title = "Testbild"),
                        ZevraSegmentTab(title = "Kamera"),
                        ZevraSegmentTab(title = "JSON")
                    ),
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it }
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Tab Content
                Box(modifier = Modifier.weight(1f)) {
                    when (selectedTab) {
                        0 -> AppCheckTabContent(
                            appCheckDiag = appCheckDiag,
                            isLoading = isCheckingAppCheck,
                            customDebugToken = customDebugTokenInput,
                            onCustomDebugTokenChange = { customDebugTokenInput = it },
                            onSaveCustomToken = {
                                val saved = diagnosticsService.saveCustomDebugToken(context, customDebugTokenInput)
                                Toast.makeText(
                                    context,
                                    if (saved) "Debug-token sparad & App Check ominstallerat!" else "Kunde inte spara token",
                                    Toast.LENGTH_SHORT
                                ).show()
                                coroutineScope.launch {
                                    isCheckingAppCheck = true
                                    try {
                                        appCheckDiag = diagnosticsService.verifyAppCheck(context)
                                    } finally {
                                        isCheckingAppCheck = false
                                    }
                                }
                            },
                            onRefresh = {
                                coroutineScope.launch {
                                    isCheckingAppCheck = true
                                    try {
                                        appCheckDiag = diagnosticsService.verifyAppCheck(context)
                                    } finally {
                                        isCheckingAppCheck = false
                                    }
                                }
                            }
                        )

                        1 -> ResourceVisionTabContent(
                            testResult = resourceTestResult,
                            isLoading = isRunningResourceTest,
                            onRunTest = {
                                coroutineScope.launch {
                                    isRunningResourceTest = true
                                    try {
                                        resourceTestResult = diagnosticsService.runStandaloneResourceTest(
                                            context = context,
                                            resId = R.drawable.img_salmon_plate,
                                            resourceName = "Lax & potatis (R.drawable.img_salmon_plate)"
                                        )
                                    } finally {
                                        isRunningResourceTest = false
                                    }
                                }
                            }
                        )

                        2 -> CameraVisionTabContent(
                            testResult = cameraTestResult,
                            lastCameraBitmap = lastCameraBitmap,
                            isLoading = isRunningCameraTest,
                            onRunTest = {
                                if (lastCameraBitmap != null) {
                                    coroutineScope.launch {
                                        isRunningCameraTest = true
                                        try {
                                            cameraTestResult = diagnosticsService.runCameraBitmapTest(
                                                bitmap = lastCameraBitmap,
                                                label = "Faktisk Kamerabild (${lastCameraBitmap.width}x${lastCameraBitmap.height})"
                                            )
                                        } finally {
                                            isRunningCameraTest = false
                                        }
                                    }
                                } else {
                                    Toast.makeText(context, "Ingen kamerabild tillgänglig ännu. Ta en bild med kameran först!", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )

                        3 -> SpecialTestsTabContent(
                            nonFoodResult = nonFoodTestResult,
                            isLoadingNonFood = isRunningNonFoodTest,
                            onRunNonFoodTest = {
                                coroutineScope.launch {
                                    isRunningNonFoodTest = true
                                    try {
                                        nonFoodTestResult = diagnosticsService.runNonFoodTest()
                                    } finally {
                                        isRunningNonFoodTest = false
                                    }
                                }
                            },
                            jsonTestReport = jsonTestOutput,
                            onRunJsonTest = {
                                jsonTestOutput = diagnosticsService.testJsonAndEdgeCases()
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Bottom Action: Run All Tests in Sequence
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ZevraSecondaryButton(
                        text = "Kopiera logg",
                        icon = Icons.Default.ContentCopy,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val report = buildString {
                                appendLine("=== ZEVRA AI-DIAGNOSTIKRAPPORT ===")
                                appendLine("App Check: ${appCheckDiag?.diagnosis}")
                                appendLine("Standard Token: ${appCheckDiag?.standardTokenDetails}")
                                appendLine("Limited Use Token: ${appCheckDiag?.limitedUseTokenDetails}")
                                appendLine("Resurstest: ${resourceTestResult?.diagnosis}")
                                appendLine("Kameratest: ${cameraTestResult?.diagnosis}")
                            }
                            clipboard.setPrimaryClip(ClipData.newPlainText("AI Diagnostics", report))
                            Toast.makeText(context, "Diagnostikrapport kopierad till urklipp!", Toast.LENGTH_SHORT).show()
                        }
                    )

                    ZevraPrimaryButton(
                        text = "Kör alla tester",
                        icon = Icons.Default.PlayArrow,
                        modifier = Modifier.weight(1.35f),
                        onClick = {
                            coroutineScope.launch {
                                isCheckingAppCheck = true
                                try {
                                    appCheckDiag = diagnosticsService.verifyAppCheck(context)
                                } finally {
                                    isCheckingAppCheck = false
                                }

                                isRunningResourceTest = true
                                try {
                                    resourceTestResult = diagnosticsService.runStandaloneResourceTest(
                                        context = context,
                                        resId = R.drawable.img_salmon_plate
                                    )
                                } finally {
                                    isRunningResourceTest = false
                                }

                                if (lastCameraBitmap != null) {
                                    isRunningCameraTest = true
                                    try {
                                        cameraTestResult = diagnosticsService.runCameraBitmapTest(lastCameraBitmap)
                                    } finally {
                                        isRunningCameraTest = false
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AppCheckTabContent(
    appCheckDiag: AppCheckDiagnostics?,
    isLoading: Boolean,
    customDebugToken: String,
    onCustomDebugTokenChange: (String) -> Unit,
    onSaveCustomToken: () -> Unit,
    onRefresh: () -> Unit
) {
    val zevraColors = ZevraTheme.colors
    val zevraRadii = ZevraTheme.radii
    val allHealthy = appCheckDiag?.standardTokenSuccess == true && appCheckDiag.limitedUseTokenSuccess

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            val statusContainer = when {
                appCheckDiag == null -> zevraColors.surfaceSubtle
                allHealthy -> zevraColors.successContainer
                else -> MaterialTheme.colorScheme.errorContainer
            }
            val statusInk = when {
                appCheckDiag == null -> MaterialTheme.colorScheme.onSurface
                allHealthy -> zevraColors.onSuccessContainer
                else -> MaterialTheme.colorScheme.onErrorContainer
            }
            ZevraSubtleSurface(
                modifier = Modifier.fillMaxWidth(),
                color = statusContainer,
                radius = zevraRadii.card
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = when {
                                isLoading -> Icons.Default.Refresh
                                appCheckDiag?.standardTokenSuccess == true -> Icons.Default.CheckCircle
                                else -> Icons.Default.Error
                            },
                            contentDescription = null,
                            tint = statusInk
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isLoading) "Verifierar mot Firebase-servrar..." else "App Check-status",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusInk
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = appCheckDiag?.diagnosis ?: "Tryck på uppdateringsknappen nedan för att verifiera App Check mot Firebase.",
                        style = MaterialTheme.typography.bodySmall,
                        color = statusInk,
                        lineHeight = 18.sp
                    )

                    if (appCheckDiag?.httpStatusCode != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "HTTP-statuskod: ${appCheckDiag.httpStatusCode}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = statusInk
                        )
                    }
                }
            }
        }

        item {
            ZevraSubtleSurface(
                modifier = Modifier.fillMaxWidth(),
                color = zevraColors.surfaceSubtle,
                radius = zevraRadii.card
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Detaljerad information",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text("• Projekt: ${appCheckDiag?.projectId ?: "..."}", style = MaterialTheme.typography.bodySmall)
                    Text("• Byggläge: ${appCheckDiag?.buildVariant ?: "..."}", style = MaterialTheme.typography.bodySmall)
                    if (BuildConfig.DEBUG) {
                        Text(
                            text = "• Debug-token sparad: ${if (appCheckDiag?.hasDebugSecretStored == true) "Ja (${appCheckDiag.debugSecretDisplay})" else "Nej"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text("• Standard token: ${appCheckDiag?.standardTokenDetails ?: "Ej testad"}", style = MaterialTheme.typography.bodySmall)
                    Text("• Limited-use token: ${appCheckDiag?.limitedUseTokenDetails ?: "Ej testad"}", style = MaterialTheme.typography.bodySmall)

                    if (appCheckDiag?.errorMessage != null) {
                        Text(
                            text = "• Fel: ${appCheckDiag.errorMessage}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        if (BuildConfig.DEBUG) {
            item {
                ZevraSubtleSurface(
                    modifier = Modifier.fillMaxWidth(),
                    color = zevraColors.surfaceSubtle,
                    radius = zevraRadii.card
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Manuell hantering av debug-token",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Om du har en registrerad debug-token i Firebase Console kan du klistra in den här och spara:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedTextField(
                            value = customDebugToken,
                            onValueChange = onCustomDebugTokenChange,
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Klistra in ny token (dold text)...", fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(zevraRadii.pill),
                            visualTransformation = PasswordVisualTransformation(),
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            ZevraPrimaryButton(
                                text = "Spara och aktivera",
                                modifier = Modifier.weight(1f),
                                onClick = onSaveCustomToken
                            )

                            ZevraSecondaryButton(
                                text = "Uppdatera",
                                icon = Icons.Default.Refresh,
                                onClick = onRefresh
                            )
                        }
                    }
                }
            }
        } else {
            item {
                ZevraSecondaryButton(
                    text = "Uppdatera Play Integrity-status",
                    icon = Icons.Default.Refresh,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onRefresh
                )
            }
        }
    }
}

@Composable
private fun ResourceVisionTabContent(
    testResult: VisionTestResult?,
    isLoading: Boolean,
    onRunTest: () -> Unit
) {
    val zevraColors = ZevraTheme.colors
    val zevraRadii = ZevraTheme.radii

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ZevraSubtleSurface(
                modifier = Modifier.fillMaxWidth(),
                color = zevraColors.surfaceSubtle,
                radius = zevraRadii.card
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_salmon_plate),
                        contentDescription = "Testbild Lax",
                        modifier = Modifier
                            .size(68.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "img_salmon_plate.jpg",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Fristående resursbild (lax, potatis, sparris). Testar Gemini Vision utan kamera.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = onRunTest,
                        enabled = !isLoading,
                        shape = RoundedCornerShape(zevraRadii.pill),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = zevraColors.brandPrimary,
                            contentColor = zevraColors.onBrandPrimary
                        )
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = zevraColors.onBrandPrimary
                            )
                        } else {
                            Text("Kör test", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (testResult != null) {
            item {
                val containerBg = if (testResult.isSuccess) zevraColors.successContainer else MaterialTheme.colorScheme.errorContainer
                val contentInk = if (testResult.isSuccess) zevraColors.onSuccessContainer else MaterialTheme.colorScheme.onErrorContainer
                ZevraSubtleSurface(
                    modifier = Modifier.fillMaxWidth(),
                    color = containerBg,
                    radius = zevraRadii.card
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (testResult.isSuccess) Icons.Default.CheckCircle else Icons.Default.Error,
                                contentDescription = null,
                                tint = contentInk
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (testResult.isSuccess) "AI-bildanalys lyckades!" else "AI-bildanalys misslyckades",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = contentInk
                            )
                        }

                        Text(testResult.diagnosis, style = MaterialTheme.typography.bodySmall, color = contentInk)

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = contentInk.copy(alpha = 0.2f)
                        )

                        Text("• Svarstid: ${testResult.durationMs} ms", style = MaterialTheme.typography.bodySmall, color = contentInk)
                        Text("• Bilddimensioner: ${testResult.imageWidth} x ${testResult.imageHeight} px (${testResult.imageConfig})", style = MaterialTheme.typography.bodySmall, color = contentInk)
                        Text("• Rå bildstorlek: ${testResult.imageBytes / 1024} KB", style = MaterialTheme.typography.bodySmall, color = contentInk)
                        Text("• Inline JPEG-data verifierad: ${if (testResult.inlineBytesVerified) "Ja (icke-tom)" else "Nej"}", style = MaterialTheme.typography.bodySmall, color = contentInk)
                        Text("• Modell: ${testResult.modelName}", style = MaterialTheme.typography.bodySmall, color = contentInk)

                        if (testResult.isSuccess) {
                            Text("• Identifierad rätt: ${testResult.parsedMealName}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, color = contentInk)
                            Text("• Kalorier: ${testResult.parsedCalories} kcal", style = MaterialTheme.typography.bodySmall, color = contentInk)
                            Text("• Antal ingredienser: ${testResult.parsedIngredientsCount}", style = MaterialTheme.typography.bodySmall, color = contentInk)
                            if (!testResult.rawResponse.isNullOrBlank()) {
                                Text(
                                    text = "• AI:ns bedömning: ${testResult.rawResponse}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontStyle = FontStyle.Italic,
                                    color = contentInk.copy(alpha = 0.85f)
                                )
                            }
                        } else {
                            if (testResult.httpStatusCode != null) {
                                Text("• HTTP-statuskod: ${testResult.httpStatusCode}", fontWeight = FontWeight.Bold, color = contentInk, style = MaterialTheme.typography.bodySmall)
                            }
                            Text("• Felmeddelande: ${testResult.errorMessage}", color = contentInk, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraVisionTabContent(
    testResult: VisionTestResult?,
    lastCameraBitmap: Bitmap?,
    isLoading: Boolean,
    onRunTest: () -> Unit
) {
    val zevraColors = ZevraTheme.colors
    val zevraRadii = ZevraTheme.radii

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ZevraSubtleSurface(
                modifier = Modifier.fillMaxWidth(),
                color = zevraColors.surfaceSubtle,
                radius = zevraRadii.card
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val validBitmap = lastCameraBitmap?.takeUnless { it.isRecycled }
                    if (validBitmap != null) {
                        Image(
                            bitmap = validBitmap.asImageBitmap(),
                            contentDescription = "Senaste kamerabild",
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(zevraColors.surface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (validBitmap != null) "Kamerabild tillgänglig" else "Ingen bild tagen ännu",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (validBitmap != null) "${validBitmap.width}x${validBitmap.height} px (${validBitmap.config})" else "Gå till kameran och ta en bild, eller kör resursbildtestet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = onRunTest,
                        enabled = !isLoading && validBitmap != null,
                        shape = RoundedCornerShape(zevraRadii.pill),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = zevraColors.brandPrimary,
                            contentColor = zevraColors.onBrandPrimary
                        )
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = zevraColors.onBrandPrimary
                            )
                        } else {
                            Text("Kör test", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (testResult != null) {
            item {
                val containerBg = if (testResult.isSuccess) zevraColors.successContainer else MaterialTheme.colorScheme.errorContainer
                val contentInk = if (testResult.isSuccess) zevraColors.onSuccessContainer else MaterialTheme.colorScheme.onErrorContainer
                ZevraSubtleSurface(
                    modifier = Modifier.fillMaxWidth(),
                    color = containerBg,
                    radius = zevraRadii.card
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (testResult.isSuccess) Icons.Default.CheckCircle else Icons.Default.Error,
                                contentDescription = null,
                                tint = contentInk
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (testResult.isSuccess) "Kamerabilden analyserades!" else "Kamerabildsanalysen misslyckades",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = contentInk
                            )
                        }

                        Text(testResult.diagnosis, style = MaterialTheme.typography.bodySmall, color = contentInk)

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = contentInk.copy(alpha = 0.2f)
                        )

                        Text("• Svarstid: ${testResult.durationMs} ms", style = MaterialTheme.typography.bodySmall, color = contentInk)
                        Text("• Bildstorlek: ${testResult.imageWidth} x ${testResult.imageHeight} px (${testResult.imageBytes / 1024} KB)", style = MaterialTheme.typography.bodySmall, color = contentInk)
                        Text("• Inline JPEG-data verifierad: ${if (testResult.inlineBytesVerified) "Ja (icke-tom)" else "Nej"}", style = MaterialTheme.typography.bodySmall, color = contentInk)

                        if (testResult.isSuccess) {
                            Text("• Identifierad rätt: ${testResult.parsedMealName}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, color = contentInk)
                            Text("• Kalorier: ${testResult.parsedCalories} kcal", style = MaterialTheme.typography.bodySmall, color = contentInk)
                            Text("• Ingredienser: ${testResult.parsedIngredientsCount} st", style = MaterialTheme.typography.bodySmall, color = contentInk)
                        } else {
                            if (testResult.httpStatusCode != null) {
                                Text("• HTTP-statuskod: ${testResult.httpStatusCode}", fontWeight = FontWeight.Bold, color = contentInk, style = MaterialTheme.typography.bodySmall)
                            }
                            Text("• Fel: ${testResult.errorMessage}", color = contentInk, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecialTestsTabContent(
    nonFoodResult: VisionTestResult?,
    isLoadingNonFood: Boolean,
    onRunNonFoodTest: () -> Unit,
    jsonTestReport: String?,
    onRunJsonTest: () -> Unit
) {
    val zevraColors = ZevraTheme.colors
    val zevraRadii = ZevraTheme.radii

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Card 1: Non-Food Image Test
        item {
            ZevraCard(containerColor = zevraColors.surfaceSubtle) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "1. Test på icke-matbild",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Skickar ett icke-mat-mönster (geometriska linjer utan mat) till Gemini för att verifiera att modellen returnerar foods: [] och 'Ingen mat identifierades' utan att hitta på fejkade livsmedel.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    ZevraPrimaryButton(
                        text = "Kör test på icke-mat",
                        loadingText = "Analyserar icke-matbild...",
                        isLoading = isLoadingNonFood,
                        enabled = !isLoadingNonFood,
                        icon = Icons.Default.PlayArrow,
                        onClick = onRunNonFoodTest
                    )

                    if (nonFoodResult != null) {
                        val ok = nonFoodResult.parsedIngredientsCount == 0 || nonFoodResult.isSuccess
                        val bg = if (ok) zevraColors.successContainer else MaterialTheme.colorScheme.errorContainer
                        val fg = if (ok) zevraColors.onSuccessContainer else MaterialTheme.colorScheme.onErrorContainer
                        ZevraSubtleSurface(color = bg, radius = zevraRadii.pill) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (nonFoodResult.parsedIngredientsCount == 0) "Icke-mat hanterades korrekt!" else "Resultat:",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = fg
                                )
                                Text("• Rätt: ${nonFoodResult.parsedMealName}", style = MaterialTheme.typography.labelSmall, color = fg)
                                Text("• Identifierade livsmedel: ${nonFoodResult.parsedIngredientsCount ?: 0} st", style = MaterialTheme.typography.labelSmall, color = fg)
                                Text("• Kalorier: ${nonFoodResult.parsedCalories ?: 0} kcal", style = MaterialTheme.typography.labelSmall, color = fg)
                                Text("• Svarstid: ${nonFoodResult.durationMs} ms", style = MaterialTheme.typography.labelSmall, color = fg)
                                Text(nonFoodResult.diagnosis, style = MaterialTheme.typography.labelSmall, color = fg)
                            }
                        }
                    }
                }
            }
        }

        // Card 2: JSON Validation and Malformed JSON Resilience Test
        item {
            ZevraCard(containerColor = zevraColors.surfaceSubtle) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "2. JSON-validering & felhantering",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Verifierar robust parsing av: (A) Flerkomponents-måltid JSON, (B) Icke-mat JSON, och (C) Ogiltig/avbruten JSON utan app-krasch.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    ZevraSecondaryButton(
                        text = "Kör JSON-test",
                        icon = Icons.Default.CheckCircle,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onRunJsonTest
                    )

                    if (jsonTestReport != null) {
                        ZevraSubtleSurface(
                            color = zevraColors.surface,
                            radius = zevraRadii.pill
                        ) {
                            Text(
                                text = jsonTestReport,
                                modifier = Modifier.padding(12.dp),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurface,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
