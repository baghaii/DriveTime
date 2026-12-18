package com.sepidehmiller.drivetime.ui.driveloginput

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.text.isDigitsOnly
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.sepidehmiller.drivetime.R
import com.sepidehmiller.drivetime.ui.theme.DriveTimeThemeExtras
import com.sepidehmiller.drivetime.utils.AppDateFormatter
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriveLogInputScreen(
    viewModel: DriveLogInputViewModel = hiltViewModel(),
    closeAction: () -> Unit
) {
    Scaffold(
        modifier = Modifier.fillMaxSize().semantics { testTagsAsResourceId = true},
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = closeAction) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                },
                title = { Text("Drive Log Input") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            var showPicker by remember { mutableStateOf(false) }
            val datePickerState = rememberDatePickerState(
                initialSelectedDateMillis = Instant.now().toEpochMilli(),
                selectableDates = object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                        return utcTimeMillis <= Instant.now().toEpochMilli()
                    }
                }
            )
            val dateTextFieldState = rememberTextFieldState(
                initialText = AppDateFormatter.formatMillis(Instant.now().toEpochMilli())
            )
            val commentsTextFieldState = rememberTextFieldState()

            val dayTimeHoursTextFieldState = rememberTextFieldState()
            val dayTimeMinutesTextFieldState = rememberTextFieldState()
            val nightTimeHoursTextFieldState = rememberTextFieldState()
            val nightTimeMinutesTextFieldState = rememberTextFieldState()

            if (showPicker) {
                DatePickerDialog(
                    onDismissRequest = { showPicker = false },
                    confirmButton = {
                        TextButton(onClick = {
                            datePickerState.selectedDateMillis?.let { millis ->
                                val formatted = AppDateFormatter.formatMillis(millis, ZoneOffset.UTC)
                                dateTextFieldState.edit {
                                    replace(0, length, formatted)
                                }
                            }
                            showPicker = false
                        }) {
                            Text("OK")
                        }
                    }
                ) {
                    DatePicker(state = datePickerState)
                }
            }
            OutlinedTextField(
                state = dateTextFieldState,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Date") },
                readOnly = true,
                trailingIcon = {
                    IconButton(onClick = { showPicker = true }) {
                        Icon(Icons.Filled.DateRange, contentDescription = null)
                    }
                }
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    modifier = Modifier.size(20.dp),
                    painter = painterResource(R.drawable.sun),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(DriveTimeThemeExtras.colors.sunAccent)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Day Time",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                NumericTextField(
                    state = dayTimeHoursTextFieldState,
                    label = "Hours",
                    modifier = Modifier.weight(1f)
                        .testTag("day_hours")
                )
                NumericTextField(
                    state = dayTimeMinutesTextFieldState,
                    label = "Minutes",
                    modifier = Modifier.weight(1f)
                        .testTag("day_minutes")
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    modifier = Modifier.size(20.dp),
                    painter = painterResource(R.drawable.moon),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(DriveTimeThemeExtras.colors.moonAccent)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Night Time",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                NumericTextField(
                    state = nightTimeHoursTextFieldState,
                    label = "Hours",
                    modifier = Modifier.weight(1f)
                        .testTag("night_hours")
                )
                NumericTextField(
                    state = nightTimeMinutesTextFieldState,
                    label = "Minutes",
                    modifier = Modifier.weight(1f)
                        .testTag("night_minutes")
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            OutlinedTextField(
                state = commentsTextFieldState,
                label = { Text("Comments") },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
            val times = listOf(
                dayTimeHoursTextFieldState.text,
                dayTimeMinutesTextFieldState.text,
                nightTimeHoursTextFieldState.text,
                nightTimeMinutesTextFieldState.text
            )
            val someTime = times.any { it.isNotEmpty() && it.isDigitsOnly() && it.toSafeLong() > 0 }
            val allValid = times.all { it.isDigitsOnly() || it.isEmpty() }
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                modifier = Modifier.align(Alignment.End),
                enabled = someTime && allValid,
                onClick = {
                    viewModel.addDriveLog(
                        dateString = dateTextFieldState.text.toString(),
                        dayHoursString = dayTimeHoursTextFieldState.text.toString(),
                        dayMinutesString = dayTimeMinutesTextFieldState.text.toString(),
                        nightHoursString = nightTimeHoursTextFieldState.text.toString(),
                        nightMinutesString = nightTimeMinutesTextFieldState.text.toString(),
                        comments = commentsTextFieldState.text.toString()
                    )
                    closeAction()
                }
            ) {
                Text("Log Drive Time")
            }
        }
    }
}

@Composable
fun NumericTextField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier
) {
    val isValid = state.text.isDigitsOnly()
    OutlinedTextField(
        state = state,
        modifier = modifier,
        label = { Text(label) },
        isError = !isValid,
        supportingText = if (!isValid) {
            { Text("Numeric values only!") }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions.Default.copy(
            keyboardType = KeyboardType.Number
        ),
        lineLimits = TextFieldLineLimits.SingleLine
    )
}
