package com.example.nosleep

import android.app.Activity
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth

@Composable
fun PaywallScreen(store: Store, billing: BillingManager, onBack: () -> Unit) {
    val context = LocalContext.current
    val ui by billing.ui.collectAsState()
    var unavailable by remember { mutableStateOf(false) }
    val price = ui.price ?: stringResource(R.string.price)
    Page(bottom = {
        if (store.pro) {
            PrimaryButton(stringResource(R.string.pro_active), onBack)
        } else {
            PrimaryButton(stringResource(R.string.unlock_pro) + " · " + price, {
                when {
                    ui.ready -> (context as? Activity)?.let { billing.buy(it) }
                    billing.isDebuggable -> { store.updatePro(true); onBack() } // simulation only in debug builds
                    else -> unavailable = true
                }
            })
            if (unavailable) Text(stringResource(R.string.billing_unavailable), color = C.amber, fontSize = 13.sp)
            OutlineButton(stringResource(R.string.close), onBack)
            if (billing.isDebuggable && !ui.ready) {
                Text(stringResource(R.string.paywall_test_note), color = C.muted, fontSize = 12.sp)
            }
        }
    }) {
        H1(stringResource(R.string.paywall_title))
        Panel {
            Feature(stringResource(R.string.paywall_f1_t), stringResource(R.string.paywall_f1_d))
            Feature(stringResource(R.string.paywall_f2_t), stringResource(R.string.paywall_f2_d))
            Feature(stringResource(R.string.paywall_f3_t), stringResource(R.string.paywall_f3_d))
        }
        Panel(bg = C.greenBg, border = C.greenBorder) {
            Text(price, color = C.text, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.paywall_one_time), color = C.green, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(stringResource(R.string.paywall_forever), color = C.muted, fontSize = 14.sp)
        }
        Body(stringResource(R.string.paywall_free_note))
    }
}

@Composable
private fun Feature(title: String, desc: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(title, color = C.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(desc, color = C.muted, fontSize = 14.sp, lineHeight = 20.sp)
    }
}
