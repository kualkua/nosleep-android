package com.example.nosleep

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun MonitorScreen(
    engine: DrowsinessEngine,
    store: Store,
    inPip: Boolean,
    onMinimize: () -> Unit,
    onStop: () -> Unit,
) {
    val st by engine.state.collectAsState()
    var elapsed by remember { mutableLongStateOf(0L) }
    LaunchedEffect(st.tripStartedAt) {
        while (true) {
            elapsed = if (st.tripStartedAt > 0) System.currentTimeMillis() - st.tripStartedAt else 0L
            delay(1000)
        }
    }
    val danger = st.closure > store.threshold

    Box(Modifier.fillMaxSize().background(C.bg)) {
        if (inPip) {
            // Compact layout in the small window over the navigator.
            Box(Modifier.fillMaxSize().background(C.black)) {
                CameraPreview(engine, Modifier.fillMaxSize())
                Text(
                    clockText(elapsed),
                    color = C.text, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                        .background(C.black.copy(alpha = 0.6f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
                )
                val ctx = LocalContext.current
                Text(
                    "⤢",
                    color = C.text, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                        .background(C.black.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .clickable {
                            ctx.startActivity(
                                Intent(ctx, MainActivity::class.java)
                                    .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                            )
                        }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
                Text(
                    if (st.faceVisible) "${(st.closure * 100).toInt()}%" else "—",
                    color = if (danger) C.amber else C.green, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                        .background(C.black.copy(alpha = 0.6f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        } else {
            Page(bottom = {
                OutlineButton(
                    if (store.pro) stringResource(R.string.minimize) else stringResource(R.string.minimize_pro),
                    onMinimize, color = C.green,
                )
                PrimaryButton(stringResource(R.string.stop_monitoring), onStop, container = C.surface, content = C.text)
            }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).background(C.green, RoundedCornerShape(5.dp)))
                    Text(
                        "  " + stringResource(R.string.monitoring_active),
                        color = C.green, fontSize = 15.sp, fontWeight = FontWeight.Medium,
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.driving_time), color = C.muted, fontSize = 14.sp)
                    Text(clockText(elapsed), color = C.text, fontSize = 56.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    Modifier.fillMaxWidth().height(180.dp)
                        .clip(RoundedCornerShape(18.dp)).background(C.black)
                        .border(1.dp, if (danger) C.amber else C.border, RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    CameraPreview(engine, Modifier.fillMaxSize())
                    Text(
                        if (st.faceVisible) stringResource(R.string.eyes_visible) else stringResource(R.string.face_not_found),
                        color = if (st.faceVisible) C.green else C.amber,
                        fontSize = 13.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
                            .background(C.black.copy(alpha = 0.6f), RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Panel {
                    Row {
                        Text(stringResource(R.string.eye_fatigue), color = C.muted, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        Text("${st.perclos}%", color = if (st.perclos >= 15) C.amber else C.green, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(C.border)) {
                        Box(
                            Modifier.fillMaxWidth((st.perclos / 100f).coerceIn(0.02f, 1f)).height(8.dp)
                                .background(if (st.perclos >= 15) C.amber else C.green)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(Modifier.weight(1f), "${st.alarmCount}", stringResource(R.string.stat_alarms))
                    StatTile(Modifier.weight(1f), "${st.blinksPerMin}", stringResource(R.string.stat_blinks))
                    StatTile(Modifier.weight(1f), "%.1f".format(st.longestClosedMs / 1000f), stringResource(R.string.stat_longest))
                }
                if (elapsed >= 60 * 60_000L) {
                    Panel(bg = C.amberBg, border = C.amberBorder) {
                        Text(stringResource(R.string.advice_break), color = C.amber, fontSize = 15.sp, lineHeight = 21.sp)
                    }
                }
                OutlineButton(stringResource(R.string.test_alarm), { engine.testAlarm() })
            }
        }

        if (st.alarmActive) {
            AlertOverlay(st.lastAlarmClosedMs, compact = inPip, onDismiss = { engine.dismissAlarm() })
        }
    }
}

@Composable
fun StatTile(modifier: Modifier, value: String, label: String) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(C.surface)
            .border(1.dp, C.border, RoundedCornerShape(14.dp)).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, color = C.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(label, color = C.muted, fontSize = 11.sp, textAlign = TextAlign.Center, lineHeight = 14.sp)
    }
}

/** Full-screen alarm: amber background, large text and two buttons. */
@Composable
fun AlertOverlay(closedMs: Long, compact: Boolean, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val query = stringResource(R.string.rest_area_query)
    Box(Modifier.fillMaxSize().background(C.amber)) {
        if (compact) {
            Text(
                stringResource(R.string.alarm_title),
                color = C.onAmber, fontSize = 22.sp, fontWeight = FontWeight.Black,
                modifier = Modifier.align(Alignment.Center),
            )
        } else {
            Column(
                Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(stringResource(R.string.alarm_title), color = C.onAmber, fontSize = 52.sp, fontWeight = FontWeight.Black)
                Text(
                    stringResource(R.string.alarm_body, closedMs / 1000f),
                    color = C.onAmber, fontSize = 20.sp, textAlign = TextAlign.Center, lineHeight = 28.sp,
                    modifier = Modifier.padding(vertical = 20.dp),
                )
                PrimaryButton(stringResource(R.string.find_stop), {
                    val uri = Uri.parse("geo:0,0?q=" + Uri.encode(query))
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }, container = C.onAmber, content = C.amber)
                Box(Modifier.height(12.dp))
                PrimaryButton(stringResource(R.string.im_awake), onDismiss, container = Color(0x33000000), content = C.onAmber)
            }
        }
    }
}
