package com.example.nosleep

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

fun hasCameraPermission(context: android.content.Context) =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

@Composable
fun WelcomeScreen(onNext: () -> Unit) {
    Page(bottom = { PrimaryButton(stringResource(R.string.next), onNext) }) {
        EyeArt(Modifier.fillMaxWidth().height(180.dp))
        H1(stringResource(R.string.welcome_title))
        Body(stringResource(R.string.welcome_body))
        Panel {
            CheckRow(stringResource(R.string.welcome_point1))
            CheckRow(stringResource(R.string.welcome_point2))
            CheckRow(stringResource(R.string.welcome_point3))
        }
    }
}

@Composable
fun PlacementScreen(onNext: () -> Unit, onBack: () -> Unit) {
    Page(bottom = {
        PrimaryButton(stringResource(R.string.got_it), onNext)
        OutlineButton(stringResource(R.string.back), onBack)
    }) {
        Text(stringResource(R.string.step_2_of_3), color = C.muted, fontSize = 14.sp)
        PlacementArt(Modifier.fillMaxWidth().height(170.dp))
        H1(stringResource(R.string.placement_title))
        Panel {
            CheckRow(stringResource(R.string.placement_1))
            CheckRow(stringResource(R.string.placement_2))
            CheckRow(stringResource(R.string.placement_3), color = C.amber)
        }
    }
}

@Composable
fun PermissionsScreen(onGranted: () -> Unit, onDenied: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) onGranted() else onDenied()
    }
    Page(bottom = {
        PrimaryButton(stringResource(R.string.allow), {
            if (hasCameraPermission(context)) onGranted() else launcher.launch(Manifest.permission.CAMERA)
        })
        OutlineButton(stringResource(R.string.not_now), onBack)
    }) {
        Text(stringResource(R.string.step_3_of_3), color = C.muted, fontSize = 14.sp)
        H1(stringResource(R.string.perm_title))
        Body(stringResource(R.string.perm_body))
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.perm_camera_title), color = C.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.perm_required), color = C.amber, fontSize = 13.sp)
            }
            Body(stringResource(R.string.perm_camera_body))
        }
    }
}

@Composable
fun DeniedScreen(onGranted: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    // Когда человек вернулся из настроек Android, проверяем разрешение заново.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && hasCameraPermission(context)) onGranted()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    Page(bottom = {
        PrimaryButton(stringResource(R.string.open_settings), {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            )
        })
        OutlineButton(stringResource(R.string.back), onBack)
    }) {
        H1(stringResource(R.string.denied_title))
        Body(stringResource(R.string.denied_body))
    }
}
