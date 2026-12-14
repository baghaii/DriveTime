package com.sepidehmiller.drivetime.ui.drivelogdetail

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sepidehmiller.drivetime.R
import com.sepidehmiller.drivetime.ui.theme.DriveTimeTheme
import com.sepidehmiller.drivetime.ui.theme.DriveTimeThemeExtras

@Composable
fun DriveLogDetailScreen(
    viewModel: DriveLogDetailViewModel = hiltViewModel(),
    onBack: () -> Unit,
    onDelete: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                DetailUiEvent.Delete -> onDelete()
            }
        }
    }

    DriveLogDetailContent(
        uiState = uiState,
        onBack = onBack,
        onConfirmDelete = { viewModel.deleteDriveLog() }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriveLogDetailContent(
    uiState: DriveTimeDetailUiState,
    onBack: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.delete_confirm_title)) },
            text = { Text(stringResource(R.string.delete_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onConfirmDelete()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.drive_log_detail_title)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                actions = {
                    if (uiState is DriveTimeDetailUiState.DriveTimeDetailUi) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.delete_drive_log)
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        when (uiState) {
            DriveTimeDetailUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            is DriveTimeDetailUiState.DriveTimeDetailUi -> {
                DriveLogDetailBody(
                    modifier = Modifier.padding(innerPadding),
                    state = uiState
                )
            }
        }
    }
}

@Composable
private fun DriveLogDetailBody(
    modifier: Modifier = Modifier,
    state: DriveTimeDetailUiState.DriveTimeDetailUi
) {
    val dayHours = state.dayHours.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val dayMinutes = state.dayMinutes.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val nightHours = state.nightHours.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val nightMinutes = state.nightMinutes.toIntOrNull()?.coerceAtLeast(0) ?: 0

    val totalMinutesAll = (dayHours + nightHours) * 60 + dayMinutes + nightMinutes
    val totalHours = totalMinutesAll / 60
    val totalMinutes = totalMinutesAll % 60
    val totalFormatted = formatDurationText(totalHours, totalMinutes)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        ) {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = state.date,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.total_duration, totalFormatted),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DurationMetricCard(
                modifier = Modifier.weight(1f),
                icon = R.drawable.sun,
                iconTint = DriveTimeThemeExtras.colors.sunAccent,
                label = stringResource(R.string.day_driving),
                hours = dayHours,
                minutes = dayMinutes
            )
            DurationMetricCard(
                modifier = Modifier.weight(1f),
                icon = R.drawable.moon,
                iconTint = DriveTimeThemeExtras.colors.moonAccent,
                label = stringResource(R.string.night_driving),
                hours = nightHours,
                minutes = nightMinutes
            )
        }

        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.comments_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                if (state.comments.isNotBlank()) {
                    Text(
                        text = state.comments.trim(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                } else {
                    Text(
                        text = stringResource(R.string.no_comments),
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DurationMetricCard(
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int,
    iconTint: Color,
    label: String,
    hours: Int,
    minutes: Int
) {
    val hasTime = hours > 0 || minutes > 0
    val durationText = formatDurationText(hours, minutes)

    OutlinedCard(
        modifier = modifier,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    modifier = Modifier.size(22.dp),
                    painter = painterResource(icon),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(iconTint)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = durationText,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (hasTime) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

@Composable
private fun formatDurationText(hours: Int, minutes: Int): String {
    if (hours == 0 && minutes == 0) {
        return stringResource(R.string.no_time_logged)
    }
    val hoursText = if (hours > 0) pluralStringResource(R.plurals.hours, hours, hours) else ""
    val minutesText = if (minutes > 0) pluralStringResource(R.plurals.minutes, minutes, minutes) else ""
    return listOf(hoursText, minutesText).filter { it.isNotEmpty() }.joinToString(" ")
}

@Preview(showBackground = true)
@Composable
fun DriveLogDetailLightPreview() {
    DriveTimeTheme(darkTheme = false) {
        DriveLogDetailContent(
            uiState = DriveTimeDetailUiState.DriveTimeDetailUi(
                date = "04/12/2026",
                dayHours = "1",
                dayMinutes = "30",
                nightHours = "0",
                nightMinutes = "45",
                comments = "Practiced highway merging, parallel parking, and night visibility on wet roads."
            ),
            onBack = {},
            onConfirmDelete = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun DriveLogDetailDarkPreview() {
    DriveTimeTheme(darkTheme = true) {
        DriveLogDetailContent(
            uiState = DriveTimeDetailUiState.DriveTimeDetailUi(
                date = "04/12/2026",
                dayHours = "2",
                dayMinutes = "0",
                nightHours = "0",
                nightMinutes = "0",
                comments = ""
            ),
            onBack = {},
            onConfirmDelete = {}
        )
    }
}
