package com.example.nosleep

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SummaryScreen(trip: Trip?, pro: Boolean, onDone: () -> Unit, onPaywall: () -> Unit, onTrips: () -> Unit) {
    Page(bottom = {
        PrimaryButton(stringResource(R.string.done), onDone)
    }) {
        H1(stringResource(R.string.summary_title))
        if (trip == null) {
            Body(stringResource(R.string.trips_empty))
            return@Page
        }
        Panel {
            SummaryRow(stringResource(R.string.summary_time), durationText(trip.durationMs))
            SummaryRow(stringResource(R.string.summary_alarms), "${trip.alarmOffsetsMs.size}")
            SummaryRow(stringResource(R.string.summary_longest), stringResource(R.string.seconds_short, trip.longestClosedMs / 1000f))
            if (pro) SummaryRow(stringResource(R.string.summary_yawns), "${trip.yawns}")
        }
        Panel {
            Text(stringResource(R.string.timeline_title), color = C.muted, fontSize = 14.sp)
            Timeline(trip)
        }
        val first = trip.alarmOffsetsMs.minOrNull()
        Panel(bg = C.greenBg, border = C.greenBorder) {
            if (first != null) {
                val min = (first / 60_000).toInt().coerceAtLeast(1)
                Text(
                    stringResource(R.string.insight_first, min, (min * 0.8f).toInt().coerceAtLeast(1)),
                    color = C.text, fontSize = 15.sp, lineHeight = 21.sp,
                )
            } else {
                Text(stringResource(R.string.insight_none), color = C.text, fontSize = 15.sp, lineHeight = 21.sp)
            }
        }
        if (pro) {
            OutlineButton(stringResource(R.string.trips_title), onTrips, color = C.green)
        } else {
            Panel(modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.pro_teaser), color = C.text, fontSize = 15.sp, lineHeight = 21.sp)
                OutlineButton(stringResource(R.string.unlock_pro), onPaywall, color = C.green)
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = C.muted, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text(value, color = C.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

/** Линия поездки, на которой отмечены моменты сигналов. */
@Composable
private fun Timeline(trip: Trip) {
    val total = trip.durationMs.coerceAtLeast(1L)
    Canvas(Modifier.fillMaxWidth().height(36.dp)) {
        val y = size.height / 2
        drawRoundRect(C.border, Offset(0f, y - 3.dp.toPx()), Size(size.width, 6.dp.toPx()), CornerRadius(3.dp.toPx()))
        for (off in trip.alarmOffsetsMs) {
            val x = (off.toFloat() / total * size.width).coerceIn(6.dp.toPx(), size.width - 6.dp.toPx())
            drawCircle(C.amber, radius = 7.dp.toPx(), center = Offset(x, y))
        }
    }
}
