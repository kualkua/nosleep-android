package com.example.nosleep

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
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
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

@Composable
fun TripsScreen(store: Store, onBack: () -> Unit) {
    val trips = store.trips()
    // Шесть интервалов суток по 4 часа: сколько сигналов пришлось на каждый.
    val buckets = IntArray(6)
    val cal = Calendar.getInstance()
    for (t in trips) for (off in t.alarmOffsetsMs) {
        cal.timeInMillis = t.startMs + off
        buckets[cal.get(Calendar.HOUR_OF_DAY) / 4]++
    }
    val peak = buckets.indices.maxByOrNull { buckets[it] } ?: 0
    val hasData = buckets.any { it > 0 }
    val df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)

    Page(bottom = { PrimaryButton(stringResource(R.string.back), onBack) }) {
        H1(stringResource(R.string.trips_title))
        Panel {
            Text(stringResource(R.string.trips_chart_title), color = C.muted, fontSize = 14.sp)
            val max = (buckets.maxOrNull() ?: 0).coerceAtLeast(1)
            Canvas(Modifier.fillMaxWidth().height(110.dp)) {
                val gap = 10.dp.toPx()
                val w = (size.width - gap * 5) / 6
                for (i in 0 until 6) {
                    val h = (buckets[i].toFloat() / max) * (size.height - 4.dp.toPx())
                    val barH = h.coerceAtLeast(4.dp.toPx())
                    drawRoundRect(
                        if (hasData && i == peak) C.amber else C.border,
                        Offset(i * (w + gap), size.height - barH), Size(w, barH), CornerRadius(6.dp.toPx()),
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (i in 0 until 6) Text("%02d".format(i * 4), color = C.muted, fontSize = 11.sp)
            }
            if (hasData) {
                Text(
                    stringResource(R.string.trips_peak, "%02d:00–%02d:00".format(peak * 4, peak * 4 + 4)),
                    color = C.amber, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                )
            }
        }
        Text(stringResource(R.string.trips_recent), color = C.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        if (trips.isEmpty()) Body(stringResource(R.string.trips_empty))
        for (t in trips.take(30)) {
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(df.format(Date(t.startMs)), color = C.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    Text(durationText(t.durationMs), color = C.muted, fontSize = 14.sp)
                }
                val n = t.alarmOffsetsMs.size
                Text(
                    if (n > 0) stringResource(R.string.trip_alarms, n) else stringResource(R.string.trip_no_alarms),
                    color = if (n > 0) C.amber else C.green, fontSize = 14.sp,
                )
            }
        }
    }
}
