package com.example.nosleep

import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.util.Rational
import java.util.Locale
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {
    private lateinit var store: Store
    private lateinit var engine: DrowsinessEngine
    private lateinit var billing: BillingManager
    private var inPip by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        store = Store(applicationContext)
        engine = DrowsinessEngine(applicationContext, store)
        billing = BillingManager(applicationContext, store)
        billing.connect()
        setContent {
            NoSleepTheme {
                SideEffect {
                    requestedOrientation = when (store.orientationMode) {
                        1 -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                        2 -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    }
                }
                App(store, engine, billing, inPip, enterPip = { enterPip() })
            }
        }
    }

    private fun enterPip() {
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val action = RemoteAction(
            Icon.createWithResource(this, android.R.drawable.ic_menu_revert),
            getString(R.string.app_name), getString(R.string.app_name), open,
        )
        val params = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(3, 4))
            .setActions(listOf(action))
            .build()
        runCatching { enterPictureInPictureMode(params) }
    }

    /** Home pressed while monitoring with Pro: switch to the small PiP window instead of stopping. */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (engine.state.value.monitoring && store.pro && store.pipEnabled) enterPip()
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        inPip = isInPictureInPictureMode
    }

    override fun attachBaseContext(newBase: Context) {
        val lang = newBase.getSharedPreferences("nosleep", MODE_PRIVATE).getString("lang", "") ?: ""
        if (lang.isEmpty()) {
            super.attachBaseContext(newBase)
        } else {
            val cfg = Configuration(newBase.resources.configuration)
            cfg.setLocale(Locale(lang))
            super.attachBaseContext(newBase.createConfigurationContext(cfg))
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        engine.release()
        billing.release()
    }
}
