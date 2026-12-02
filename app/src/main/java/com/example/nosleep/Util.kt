package com.example.nosleep

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/** Длительность текстом: "1 ч 25 мин" или "7 мин" (на языке пользователя). */
@Composable
fun durationText(ms: Long): String {
    val totalMin = (ms / 60_000).toInt()
    return if (totalMin >= 60) stringResource(R.string.duration_hm, totalMin / 60, totalMin % 60)
    else stringResource(R.string.duration_m, totalMin)
}

fun clockText(ms: Long): String {
    val s = (ms / 1000).toInt()
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%02d:%02d".format(m, sec)
}
