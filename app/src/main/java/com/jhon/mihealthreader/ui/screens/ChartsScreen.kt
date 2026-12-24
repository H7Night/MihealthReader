package com.jhon.mihealthreader.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.jhon.mihealthreader.data.ChartData
import com.jhon.mihealthreader.data.ParsedRepository
import com.jhon.mihealthreader.data.SleepSummary
import com.jhon.mihealthreader.ui.Metric
import com.jhon.mihealthreader.ui.MetricChartKind
import com.jhon.mihealthreader.ui.charts.CapsuleBars
import com.jhon.mihealthreader.ui.charts.DottedLine
import com.jhon.mihealthreader.ui.component.GhLoadingState
import com.jhon.mihealthreader.ui.component.GhPageTitle
import com.jhon.mihealthreader.ui.component.GhSectionHeader
import com.jhon.mihealthreader.ui.component.shouldShowLoading
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun ChartsScreen(
    parsedRepository: ParsedRepository,
    dataLoaded: Boolean,
    onOpenDetail: (Metric) -> Unit,
    onOpenSleepDetail: () -> Unit,
    onOpenWorkoutList: () -> Unit,
) {
    if (shouldShowLoading(dataLoaded)) {
        GhLoadingState(background = MaterialTheme.colorScheme.surface)
        return
    }
    val activity by parsedRepository.dailyActivity().collectAsState(initial = emptyList())
    val sleep by parsedRepository.sleepSessions().collectAsState(initial = emptyList())
    val heart by parsedRepository.heartRate().collectAsState(initial = emptyList())
    val spo2 by parsedRepository.spo2().collectAsState(initial = emptyList())
    val workouts by parsedRepository.workouts().collectAsState(initial = emptyList())
    val body by parsedRepository.bodyMeasurements().collectAsState(initial = emptyList())

    val steps = remember(activity) { ChartData.lastN(ChartData.stepsSeries(activity), 7).map { it.value } }
    val sleepBars = remember(sleep) { ChartData.lastN(ChartData.sleepSeries(sleep), 7).map { it.total } }
    val hr = remember(heart) { ChartData.lastN(ChartData.metricSeries(heart), 7).map { it.value } }
    val spo = remember(spo2) { ChartData.lastN(ChartData.metricSeries(spo2), 7).map { it.value } }
    val workoutBars = remember(workouts) { ChartData.lastN(ChartData.workoutSeries(workouts), 7).map { it.value } }
    val weights = remember(body) { ChartData.lastN(ChartData.bodySeries(body), 7).map { it.value } }
    val mainSleep = remember(sleep) { SleepSummary.mainSleep(sleep) }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)
            .verticalScroll(rememberScrollState()).statusBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        GhPageTitle(stringResource(R.string.title_charts))
        GhSectionHeader(stringResource(R.string.section_main_metrics))

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.large,
        ) {
            Column {
                Metric.entries.forEachIndexed { index, metric ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    val data = when (metric) {
                        Metric.STEPS -> MetricTileData(
                            value = activity.firstOrNull()?.steps?.toString() ?: "—",
                            unit = stringResource(R.string.unit_steps),
                            status = activity.firstOrNull()?.let {
                                stringResource(
                                    R.string.today_steps_status_distance,
                                    "%.1f".format(it.distanceMeters / 1000f),
                                )
                            },
                            series = steps,
                        )
                        Metric.SLEEP -> MetricTileData(
                            value = mainSleep?.let { formatMinutesCompact(it.durationMinutes) } ?: "—",
                            unit = null,
                            status = mainSleep?.let {
                                stringResource(R.string.today_sleep_deep, it.deepMinutes)
                            },
                            series = sleepBars,
                        )
                        Metric.HR -> MetricTileData(
                            value = heart.firstOrNull()?.value?.toInt()?.toString() ?: "—",
                            unit = stringResource(R.string.unit_bpm),
                            status = null,
                            series = hr,
                        )
                        Metric.SPO2 -> MetricTileData(
                            value = spo2.firstOrNull()?.value?.toInt()?.toString() ?: "—",
                            unit = stringResource(R.string.unit_percent),
                            status = null,
                            series = spo,
                        )
                        Metric.WORKOUT -> MetricTileData(
                            value = if (workouts.isEmpty()) "—" else workouts.count {
                                it.start >= LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toEpochSecond()
                            }.toString(),
                            unit = null,
                            status = null,
                            series = workoutBars,
                        )
                        Metric.BODY -> MetricTileData(
                            value = body.firstOrNull()?.weightKg?.toString() ?: "—",
                            unit = stringResource(R.string.unit_kg),
                            status = body.firstOrNull()?.bodyFatRate?.let { "%.1f%%".format(it) },
                            series = weights,
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            when (metric) {
                                Metric.SLEEP -> onOpenSleepDetail()
                                Metric.WORKOUT -> onOpenWorkoutList()
                                else -> onOpenDetail(metric)
                            }
                        }.heightIn(min = 64.dp).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(metric.labelRes), style = MaterialTheme.typography.titleSmall)
                            data.status?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        }
                        if (data.series.size > 1) {
                            val graph = Modifier.width(44.dp).height(22.dp)
                            val color = MaterialTheme.colorScheme.primary
                            if (metric.chartKind == MetricChartKind.Bars) CapsuleBars(data.series, graph, color)
                            else DottedLine(data.series, graph, color)
                        }
                        val value = if (data.unit == null || data.value == "—") data.value else "${data.value} ${data.unit}"
                        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"))
                        Icon(painterResource(R.drawable.symbol_chevron_right), null, Modifier.size(18.dp))
                    }
                }
            }
        }

    }
}

private data class MetricTileData(
    val value: String,
    val unit: String?,
    val status: String?,
    val series: List<Float>,
)
