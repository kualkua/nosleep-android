package com.example.nosleep

import android.app.Activity
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(store: Store, onBack: () -> Unit, onPaywall: () -> Unit, onTrips: () -> Unit) {
    val context = LocalContext.current
    val sliderColors = SliderDefaults.colors(thumbColor = C.green, activeTrackColor = C.green, inactiveTrackColor = C.border)
    Page(bottom = {
        if (store.pro) OutlineButton(stringResource(R.string.trips_title), onTrips, color = C.green)
        PrimaryButton(stringResource(R.string.done), onBack)
    }) {
        H1(stringResource(R.string.settings_title))
        Panel {
            Text(stringResource(R.string.threshold, ((1.1f - store.threshold) * 100).toInt()), color = C.text, fontSize = 15.sp)
            // Sensitivity is the inverse of the threshold: higher sensitivity means a lower closure threshold.
            Slider(1.1f - store.threshold, { store.updateThreshold(1.1f - (Math.round(it * 20) / 20f)) }, valueRange = 0.2f..0.9f, colors = sliderColors)
            Text(stringResource(R.string.sensitivity_hint), color = C.muted, fontSize = 12.sp, lineHeight = 16.sp)
            Text(stringResource(R.string.alarm_delay, store.holdMs / 1000f), color = C.text, fontSize = 15.sp)
            Slider(
                store.holdMs / 1000f, { store.updateHoldMs((Math.round(it * 10) * 100).toLong()) },
                valueRange = 0.5f..3.0f, steps = 24, colors = sliderColors,
            )
            Text(stringResource(R.string.volume, store.volume), color = C.text, fontSize = 15.sp)
            Slider(store.volume.toFloat(), { store.updateVolume(it.toInt()) }, valueRange = 10f..100f, colors = sliderColors)
        }
        Panel {
            Text(stringResource(R.string.sound), color = C.text, fontSize = 15.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChipItem(stringResource(R.string.sound_alarm), store.soundType == 0) { store.updateSoundType(0) }
                ChipItem(stringResource(R.string.sound_ringtone), store.soundType == 1) { store.updateSoundType(1) }
                ChipItem(stringResource(R.string.sound_notification), store.soundType == 2) { store.updateSoundType(2) }
            }
            Text(stringResource(R.string.orientation), color = C.text, fontSize = 15.sp, modifier = Modifier.padding(top = 6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChipItem(stringResource(R.string.orientation_auto), store.orientationMode == 0) { store.updateOrientationMode(0) }
                ChipItem(stringResource(R.string.orientation_portrait), store.orientationMode == 1) { store.updateOrientationMode(1) }
                ChipItem(stringResource(R.string.orientation_landscape), store.orientationMode == 2) { store.updateOrientationMode(2) }
            }
        }
        Panel {
            Text(stringResource(R.string.language), color = C.text, fontSize = 15.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((code, label) in listOf(
                    "" to stringResource(R.string.lang_system), "en" to "English", "ru" to "Русский",
                    "uk" to "Українська", "es" to "Español",
                )) {
                    ChipItem(label, store.language == code) {
                        if (store.language != code) {
                            store.updateLanguage(code)
                            (context as? Activity)?.recreate()
                        }
                    }
                }
            }
        }
        Panel {
            ProSwitch(stringResource(R.string.pro_pip), store.pro, store.pipEnabled, onPaywall) { store.updatePipEnabled(it) }
            ProSwitch(stringResource(R.string.pro_yawn), store.pro, store.yawnEnabled, onPaywall) { store.updateYawnEnabled(it) }
            ProSwitch(stringResource(R.string.pro_history), store.pro, store.historyEnabled, onPaywall) { store.updateHistoryEnabled(it) }
        }
        Text(stringResource(R.string.disclaimer), color = C.muted, fontSize = 13.sp, lineHeight = 18.sp)
    }
}

@Composable
private fun ChipItem(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected, onClick = onClick, label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = C.greenBg, selectedLabelColor = C.green,
            containerColor = C.surface, labelColor = C.muted,
        ),
    )
}

/** Pro feature switch: without Pro, tapping opens the paywall. */
@Composable
private fun ProSwitch(label: String, pro: Boolean, checked: Boolean, onPaywall: () -> Unit, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { if (pro) onChange(!checked) else onPaywall() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = if (pro) C.text else C.muted, fontSize = 15.sp)
            if (!pro) Text(stringResource(R.string.pro_label), color = C.amber, fontSize = 12.sp)
        }
        Switch(
            checked = pro && checked, onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedTrackColor = C.green, checkedThumbColor = C.onGreen),
        )
    }
}
