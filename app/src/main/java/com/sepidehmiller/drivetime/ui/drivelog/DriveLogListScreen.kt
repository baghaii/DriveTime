package com.sepidehmiller.drivetime.ui.drivelog

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sepidehmiller.drivetime.R
import com.sepidehmiller.drivetime.data.source.DriveTimeUi
import com.sepidehmiller.drivetime.ui.theme.DriveTimeTheme
import com.sepidehmiller.drivetime.ui.theme.DriveTimeThemeExtras
import com.sepidehmiller.drivetime.ui.theme.bodyLargeEmphasized
import com.sepidehmiller.drivetime.utils.printDriveLogs
import kotlinx.coroutines.launch

@Composable
fun DriveLogScreen(
    viewModel: DriveLogListViewModel = hiltViewModel(),
    seeDetailsAction: (id: Int) -> Unit,
    fabAction: () -> Unit
) {
    val state by viewModel.driveTimes.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val printUnavailableMessage = stringResource(R.string.print_unavailable)

    Scaffold(
        modifier = Modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            DriveLogTopBar(
                canPrint = state is DriveTimeState.Loaded,
                onPrintClick = {
                    val loadedState = state as? DriveTimeState.Loaded ?: return@DriveLogTopBar
                    if (!printDriveLogs(context, loadedState)) {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(printUnavailableMessage)
                        }
                    }
                }
            )
        },
        floatingActionButton = { FAB(fabAction = fabAction) }
    ) { innerPadding ->
        when (val currentState = state) {
            DriveTimeState.Loading -> {
                Box(
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            DriveTimeState.Empty -> {
                EmptyState(innerPadding)
            }
            is DriveTimeState.Loaded -> DriveLogList(
                modifier = Modifier.padding(innerPadding),
                driveTimeState = currentState,
                seeDetailsAction = seeDetailsAction
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriveLogTopBar(
    canPrint: Boolean,
    onPrintClick: () -> Unit
) {
    TopAppBar(
        title = { Text(stringResource(R.string.app_name)) },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface
        ),
        actions = {
            if (canPrint) {
                IconButton(onClick = onPrintClick) {
                    Icon(
                        painter = painterResource(R.drawable.ic_print),
                        contentDescription = stringResource(R.string.print_logs)
                    )
                }
            }
        }
    )
}

@Composable
fun FAB(
    fabAction: () -> Unit
) {
    FloatingActionButton(
        onClick = fabAction,
        modifier = Modifier.padding(8.dp).testTag("go_button"),
        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
    ) {
        Text(
            text = "GO",
            style = MaterialTheme.typography.bodyLargeEmphasized
        )
    }
}

@Composable
fun DriveLogList(
    modifier: Modifier = Modifier,
    driveTimeState: DriveTimeState.Loaded,
    seeDetailsAction: (Int) -> Unit
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DriveTimeSummaryWithIcon(
                        icon = R.drawable.sun,
                        iconTint = DriveTimeThemeExtras.colors.sunAccent,
                        text = stringResource(R.string.day_hours, driveTimeState.daySum)
                    )
                    DriveTimeSummaryWithIcon(
                        icon = R.drawable.moon,
                        iconTint = DriveTimeThemeExtras.colors.moonAccent,
                        text = stringResource(R.string.night_hours, driveTimeState.nightSum)
                    )
                }
            }
        }
        items(items = driveTimeState.driveTimes, key = { it.id }) { driveTime ->
            DriveLogListItem(
                driveTime = driveTime,
                seeDetailsAction = seeDetailsAction
            )
        }
    }
}

@Composable
fun DriveLogListItem(
    driveTime: DriveTimeUi,
    seeDetailsAction: (Int) -> Unit
) {
    val dayHours = driveTime.dayHours.toIntOrNull() ?: 0
    val dayMinutes = driveTime.dayMinutes.toIntOrNull() ?: 0
    val nightHours = driveTime.nightHours.toIntOrNull() ?: 0
    val nightMinutes = driveTime.nightMinutes.toIntOrNull() ?: 0
    val hasDay = dayHours > 0 || dayMinutes > 0
    val hasNight = nightHours > 0 || nightMinutes > 0

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        onClick = { seeDetailsAction(driveTime.id) }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                text = driveTime.date
            )
            if (hasDay || hasNight) {
                Spacer(modifier = Modifier.height(12.dp))
            }
            if (hasDay) {
                DriveTimeRowWithIcon(
                    icon = R.drawable.sun,
                    iconTint = DriveTimeThemeExtras.colors.sunAccent,
                    hours = dayHours,
                    minutes = dayMinutes
                )
            }
            if (hasDay && hasNight) {
                Spacer(modifier = Modifier.height(8.dp))
            }
            if (hasNight) {
                DriveTimeRowWithIcon(
                    icon = R.drawable.moon,
                    iconTint = DriveTimeThemeExtras.colors.moonAccent,
                    hours = nightHours,
                    minutes = nightMinutes
                )
            }
        }
    }
}

@Composable
fun DriveTimeSummaryWithIcon(
    @DrawableRes icon: Int,
    iconTint: Color,
    text: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                modifier = Modifier.size(20.dp),
                painter = painterResource(icon),
                contentDescription = null,
                colorFilter = ColorFilter.tint(iconTint)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium
        )
    }
}

@Composable
fun DriveTimeRowWithIcon(
    @DrawableRes icon: Int,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    hours: Int,
    minutes: Int
) {
    if (hours == 0 && minutes == 0) return

    val hoursText = if (hours > 0) pluralStringResource(R.plurals.hours, hours, hours) else ""
    val minutesText = if (minutes > 0) pluralStringResource(R.plurals.minutes, minutes, minutes) else ""

    val text = remember(hours, minutes, hoursText, minutesText) {
        buildString {
            if (hours > 0) {
                append(hoursText)
                if (minutes > 0) {
                    append(" ")
                }
            }
            if (minutes > 0) {
                append(minutesText)
            }
        }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(
            modifier = Modifier.size(20.dp),
            painter = painterResource(icon),
            contentDescription = null,
            colorFilter = ColorFilter.tint(iconTint)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun EmptyState(innerPadding: PaddingValues) {
    Column(
        modifier = Modifier
            .padding(innerPadding)
            .fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            modifier = Modifier
                .width(320.dp)
                .height(100.dp),
            contentScale = ContentScale.Crop,
            painter = painterResource(R.drawable.auto2_lt_blue_400px),
            contentDescription = stringResource(R.string.no_drives_logged),
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.lets_get_driving),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    DriveTimeTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = { DriveLogTopBar(canPrint = false, onPrintClick = {}) },
            floatingActionButton = { FAB({}) }
        ) { innerPadding ->
            EmptyState(innerPadding)
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DriveLogLoadedPreview() {
    DriveTimeTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = { DriveLogTopBar(canPrint = true, onPrintClick = {}) },
            floatingActionButton = { FAB({}) }
        ) { innerPadding ->
            DriveLogList(
                modifier = Modifier.padding(innerPadding),
                driveTimeState = DriveTimeState.Loaded(
                    driveTimes = listOf(
                        DriveTimeUi(
                            id = 1,
                            date = "04/12/2026",
                            dayHours = "1",
                            dayMinutes = "30",
                            nightHours = "0",
                            nightMinutes = "45",
                            comments = "Highway merging practice"
                        )
                    ),
                    daySum = 1.5,
                    nightSum = 0.75
                ),
                seeDetailsAction = {}
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DriveLogLoadedDarkPreview() {
    DriveTimeTheme(darkTheme = true) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = { DriveLogTopBar(canPrint = true, onPrintClick = {}) },
            floatingActionButton = { FAB({}) }
        ) { innerPadding ->
            DriveLogList(
                modifier = Modifier.padding(innerPadding),
                driveTimeState = DriveTimeState.Loaded(
                    driveTimes = listOf(
                        DriveTimeUi(
                            id = 1,
                            date = "04/12/2026",
                            dayHours = "1",
                            dayMinutes = "30",
                            nightHours = "0",
                            nightMinutes = "45",
                            comments = "Highway merging practice"
                        )
                    ),
                    daySum = 1.5,
                    nightSum = 0.75
                ),
                seeDetailsAction = {}
            )
        }
    }
}
