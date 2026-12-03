package com.example.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ZevraTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDatePickerDialog(
    initialDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismissRequest: () -> Unit
) {
    val initialMillis = initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialMillis
    )
    val zevraColors = ZevraTheme.colors

    DatePickerDialog(
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(ZevraTheme.radii.cardHero),
        colors = DatePickerDefaults.colors(containerColor = zevraColors.surface),
        confirmButton = {
            TextButton(
                onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val selectedLocalDate = Instant.ofEpochMilli(millis)
                            .atZone(ZoneId.of("UTC"))
                            .toLocalDate()
                        onDateSelected(selectedLocalDate)
                    }
                    onDismissRequest()
                }
            ) {
                Text("Välj", color = zevraColors.accentText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Avbryt", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    ) {
        DatePicker(
            state = datePickerState,
            colors = DatePickerDefaults.colors(
                selectedDayContainerColor = zevraColors.brandPrimary,
                selectedDayContentColor = zevraColors.onBrandPrimary,
                todayDateBorderColor = zevraColors.accentText,
                todayContentColor = zevraColors.accentText
            )
        )
    }
}
