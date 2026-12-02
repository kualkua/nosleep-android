package com.example.nosleep

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun PrepareScreen(engine: DrowsinessEngine, store: Store, onStart: () -> Unit, onSettings: () -> Unit, onBack: () -> Unit) {
    val st by engine.state.collectAsState()
    val calibrating = st.calibLeft > 0
    Page(bottom = {
        PrimaryButton(stringResource(R.string.start_monitoring), onStart, enabled = st.modelError == null)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.weight(1f)) { OutlineButton(stringResource(R.string.back), onBack) }
            Box(Modifier.weight(1f)) { OutlineButton(stringResource(R.string.settings_title), onSettings) }
        }
    }) {
        H1(stringResource(R.string.prep_title))
        Box(
            Modifier.fillMaxWidth().height(280.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(C.black)
                .border(1.dp, if (st.faceVisible) C.greenBorder else C.border, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center,
        ) {
            CameraPreview(engine, Modifier.fillMaxWidth().height(280.dp))
            FaceGuide(Modifier.size(width = 150.dp, height = 200.dp), if (st.faceVisible) C.green else C.amber)
            Text(
                if (st.faceVisible) stringResource(R.string.eyes_visible) else stringResource(R.string.face_not_found),
                color = if (st.faceVisible) C.green else C.amber,
                fontSize = 14.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)
                    .background(C.black.copy(alpha = 0.6f), RoundedCornerShape(10.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        st.modelError?.let { Text(stringResource(R.string.model_error, it), color = C.amber, fontSize = 14.sp) }
        Panel {
            CheckRow(stringResource(R.string.check_height))
            CheckRow(stringResource(R.string.check_facing))
            CheckRow(stringResource(R.string.check_glasses), color = C.amber)
        }
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.calib_title), color = C.text, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (store.calibrated) Text(stringResource(R.string.calib_done), color = C.green, fontSize = 14.sp)
            }
            Body(
                when {
                    calibrating -> stringResource(R.string.calib_running, st.calibLeft)
                    store.calibrated -> stringResource(R.string.calib_hint_ready)
                    else -> stringResource(R.string.calib_hint_needed)
                }
            )
            OutlineButton(stringResource(R.string.calibrate), { if (!calibrating) engine.startCalibration() }, color = C.green)
        }
    }
}
