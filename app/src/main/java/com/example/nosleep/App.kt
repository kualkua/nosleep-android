package com.example.nosleep

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp

enum class Dest { Welcome, Placement, Permissions, Denied, Prepare, Monitor, Summary, Trips, Settings, Paywall }

@Composable
fun App(store: Store, engine: DrowsinessEngine, billing: BillingManager, inPip: Boolean, enterPip: () -> Unit) {
    val context = LocalContext.current
    var dest by rememberSaveable {
        mutableStateOf(
            when {
                !store.onboardingDone -> Dest.Welcome
                !hasCameraPermission(context) -> Dest.Permissions
                else -> Dest.Prepare
            }
        )
    }
    // Куда возвращаться из Настроек, Покупки и Поездок.
    // Стек возврата хранится строкой, чтобы переживать пересоздание экрана.
    var stackStr by rememberSaveable { mutableStateOf("") }
    val st by engine.state.collectAsState()

    fun go(to: Dest) { stackStr = ""; dest = to }
    fun overlay(to: Dest) {
        stackStr = if (stackStr.isEmpty()) dest.name else stackStr + "," + dest.name
        dest = to
    }
    fun back() {
        val parts = stackStr.split(",").filter { it.isNotEmpty() }
        if (parts.isEmpty()) {
            dest = Dest.Prepare
        } else {
            dest = Dest.valueOf(parts.last())
            stackStr = parts.dropLast(1).joinToString(",")
        }
    }

    // Экран не гаснет, пока готовимся или едем.
    val view = LocalView.current
    DisposableEffect(dest) {
        view.keepScreenOn = dest == Dest.Prepare || dest == Dest.Monitor || st.monitoring
        onDispose { view.keepScreenOn = false }
    }

    BackHandler(enabled = dest == Dest.Monitor) { /* случайный "назад" не должен останавливать слежение */ }
    BackHandler(enabled = dest == Dest.Settings || dest == Dest.Paywall || dest == Dest.Trips) { back() }

    when (dest) {
        Dest.Welcome -> WelcomeScreen(onNext = { go(Dest.Placement) })
        Dest.Placement -> PlacementScreen(onNext = { go(Dest.Permissions) }, onBack = { go(Dest.Welcome) })
        Dest.Permissions -> PermissionsScreen(
            onGranted = { store.updateOnboardingDone(true); go(Dest.Prepare) },
            onDenied = { go(Dest.Denied) },
            onBack = { go(Dest.Placement) },
        )
        Dest.Denied -> DeniedScreen(
            onGranted = { store.updateOnboardingDone(true); go(Dest.Prepare) },
            onBack = { go(Dest.Permissions) },
        )
        Dest.Prepare -> PrepareScreen(
            engine, store,
            onStart = { engine.startTrip(); go(Dest.Monitor) },
            onSettings = { overlay(Dest.Settings) },
            onBack = { go(Dest.Welcome) },
        )
        Dest.Monitor -> MonitorScreen(
            engine, store, inPip,
            onMinimize = { if (store.pro && store.pipEnabled) enterPip() else overlay(Dest.Paywall) },
            onStop = {
                store.saveTrip(engine.endTrip())
                go(Dest.Summary)
            },
        )
        Dest.Summary -> SummaryScreen(
            trip = store.lastTrip(), pro = store.pro,
            onDone = { go(Dest.Prepare) },
            onPaywall = { overlay(Dest.Paywall) },
            onTrips = { overlay(Dest.Trips) },
        )
        Dest.Trips -> TripsScreen(store, onBack = { back() })
        Dest.Settings -> SettingsScreen(store, onBack = { back() }, onPaywall = { overlay(Dest.Paywall) }, onTrips = { overlay(Dest.Trips) })
        Dest.Paywall -> PaywallScreen(store, billing, onBack = { back() })
    }

    // Камера должна работать и на экранах, открытых поверх слежения (например, Покупка).
    if (st.monitoring && dest != Dest.Monitor && dest != Dest.Prepare) {
        CameraPreview(engine, Modifier.size(1.dp))
    }
}
