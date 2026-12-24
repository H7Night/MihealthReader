package com.jhon.mihealthreader.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.jhon.mihealthreader.R
import com.jhon.mihealthreader.data.ParsedRepository
import com.jhon.mihealthreader.data.SleepSummary
import com.jhon.mihealthreader.data.TodaySummary
import com.jhon.mihealthreader.local.LocalSummary
import com.jhon.mihealthreader.ui.ExtractionState
import com.jhon.mihealthreader.ui.Metric
import com.jhon.mihealthreader.ui.component.GhIconActionButton
import com.jhon.mihealthreader.ui.component.GhListRow
import com.jhon.mihealthreader.ui.component.GhLoadingState
import com.jhon.mihealthreader.ui.component.shouldShowLoading
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun TodayScreen(
    parsedRepository: ParsedRepository,
    summary: LocalSummary,
    dataLoaded: Boolean,
    extractionState: ExtractionState,
    onOpenDetail: (Metric) -> Unit,
    onGoSettings: () -> Unit,
    onStartExtraction: () -> Unit = {},
    onSyncHealthConnect: () -> Unit = {},
    healthConnectEnabled: Boolean = true,
    healthConnectMessage: String? = null,
) {
    if (shouldShowLoading(dataLoaded)) {
        GhLoadingState()
        return
    }
    val activity by parsedRepository.dailyActivity().collectAsState(initial = emptyList())
    val sleep by parsedRepository.sleepSessions().collectAsState(initial = emptyList())
    val heart by parsedRepository.heartRate().collectAsState(initial = emptyList())
    val resting by parsedRepository.restingHeartRate().collectAsState(initial = emptyList())
    val workouts by parsedRepository.workouts().collectAsState(initial = emptyList())
    val body by parsedRepository.bodyMeasurements().collectAsState(initial = emptyList())

    val today = LocalDate.now()
    val todayActivity = activity.firstOrNull { it.date == today.toString() }
    val mainSleep = remember(sleep) { SleepSummary.mainSleep(sleep) }
    val naps = remember(sleep, mainSleep) {
        SleepSummary.sameDayNaps(sleep).filter { it !== mainSleep }
    }
    val napMinutes = naps.sumOf { it.durationMinutes }
    val weekly = remember(workouts, today) { TodaySummary.weeklyWorkouts(workouts, today) }

    val zone = ZoneId.systemDefault()
    val dayStart = today.atStartOfDay(zone).toEpochSecond()
    val tomorrowStart = today.plusDays(1).atStartOfDay(zone).toEpochSecond()
    val todayHeart = heart.firstOrNull { it.time in dayStart until tomorrowStart }
    val todayResting = resting.firstOrNull { it.time in dayStart until tomorrowStart }
    val todaySleep = mainSleep?.takeIf { it.end in dayStart until tomorrowStart }
    val unknown = stringResource(R.string.label_unknown)
    val sourceDenied = extractionState is ExtractionState.Error &&
        extractionState.message == stringResource(R.string.extract_error_root_denied)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.title_today), style = MaterialTheme.typography.titleLarge)
                Text(today.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)), style = MaterialTheme.typography.bodyMedium)
            }
            GhIconActionButton(Icons.Outlined.Settings, stringResource(R.string.nav_settings), onGoSettings)
        }
        Text(
            updateStatusLine(extractionState, summary.lastExtractedAt),
            style = MaterialTheme.typography.bodySmall,
            color = if (extractionState is ExtractionState.Error) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.large,
        ) {
            Column {
                DailyReading(
                    icon = R.drawable.symbol_directions_walk,
                    label = stringResource(R.string.metric_steps),
                    value = todayActivity?.let { "${it.steps} ${stringResource(R.string.unit_steps)}" } ?: unknown,
                    detail = todayActivity?.let { stringResource(R.string.today_steps_status_distance, "%.1f".format(it.distanceMeters / 1000f)) },
                    onClick = { onOpenDetail(Metric.STEPS) },
                )
                ReadingDivider()
                DailyReading(
                    icon = R.drawable.symbol_bedtime,
                    label = stringResource(R.string.metric_sleep),
                    value = todaySleep?.let { formatMinutesCompact(it.durationMinutes + napMinutes) } ?: unknown,
                    detail = todaySleep?.let {
                        if (napMinutes > 0) stringResource(R.string.today_sleep_nap, napMinutes)
                        else stringResource(R.string.today_sleep_deep, it.deepMinutes)
                    },
                    onClick = { onOpenDetail(Metric.SLEEP) },
                )
                ReadingDivider()
                DailyReading(
                    icon = R.drawable.symbol_favorite,
                    label = stringResource(R.string.metric_hr),
                    value = todayHeart?.let { "${it.value.toInt()} ${stringResource(R.string.unit_bpm)}" } ?: unknown,
                    detail = todayResting?.let { stringResource(R.string.today_hr_resting, it.value.toInt().toString()) },
                    onClick = { onOpenDetail(Metric.HR) },
                )
            }
        }

        if (summary.lastExtractedAt == null && extractionState !is ExtractionState.Running) {
            Text(stringResource(R.string.today_no_data_message), style = MaterialTheme.typography.bodyMedium)
        }
        when {
            sourceDenied -> Button(onClick = onGoSettings) {
                Text(stringResource(R.string.action_go_settings))
            }
            else -> Button(onClick = onStartExtraction, enabled = extractionState !is ExtractionState.Running) {
                Text(stringResource(if (extractionState is ExtractionState.Error) R.string.action_retry else R.string.action_extract))
            }
        }
        if (healthConnectEnabled) {
            TextButton(onClick = onSyncHealthConnect) { Text(stringResource(R.string.action_sync)) }
        }
        healthConnectMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.today_ring_label), style = MaterialTheme.typography.titleMedium)
            if (summary.lastExtractedAt == null && workouts.isEmpty()) {
                Text(stringResource(R.string.label_no_data), style = MaterialTheme.typography.bodyMedium)
            } else {
                Text(
                    stringResource(R.string.today_days_active, weekly.days, 7),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                )
                Text(
                    stringResource(R.string.today_workout_minutes, weekly.minutes),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                )
            }
        }

        if (workouts.isNotEmpty() || sleep.isNotEmpty() || body.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.section_recent), style = MaterialTheme.typography.titleMedium)
                workouts.firstOrNull()?.let {
                    GhListRow(it.typeName, stringResource(R.string.today_recent_workout, formatDateTime(it.start), formatDurationText(it.durationSec))) {
                        onOpenDetail(Metric.WORKOUT)
                    }
                }
                sleep.firstOrNull()?.let {
                    GhListRow(stringResource(R.string.today_recent_sleep), formatMinutesText(it.durationMinutes)) {
                        onOpenDetail(Metric.SLEEP)
                    }
                }
                body.firstOrNull()?.weightKg?.let {
                    GhListRow(stringResource(R.string.metric_body), stringResource(R.string.today_recent_weight, it.toString())) {
                        onOpenDetail(Metric.BODY)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadingDivider() {
    HorizontalDivider(Modifier.padding(start = 52.dp), color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun DailyReading(icon: Int, label: String, value: String, detail: String?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 56.dp).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, Modifier.size(24.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            detail?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"))
        Icon(painterResource(R.drawable.symbol_chevron_right), contentDescription = null, Modifier.size(18.dp))
    }
}

@Composable
private fun updateStatusLine(state: ExtractionState, lastExtractedAt: Long?): String = when {
    state is ExtractionState.Running -> stringResource(R.string.today_status_running)
    state is ExtractionState.Error -> stringResource(R.string.settings_error, state.message)
    lastExtractedAt != null -> stringResource(
        R.string.status_updated,
        Instant.ofEpochMilli(lastExtractedAt).atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)),
    )
    else -> stringResource(R.string.label_no_data)
}








