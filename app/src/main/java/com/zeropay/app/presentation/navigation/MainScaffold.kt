package com.zeropay.app.presentation.navigation

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.zeropay.app.ZeroPayApplication
import com.zeropay.app.offPayApp
import com.zeropay.app.presentation.ManualPayViewModel
import com.zeropay.app.presentation.HistoryViewModel
import androidx.compose.material.icons.filled.Home
import com.zeropay.app.presentation.screens.*
import com.zeropay.app.presentation.ui.components.NeoPopBottomNav
import com.zeropay.app.presentation.ui.components.NeoPopNavItem
import com.zeropay.app.presentation.ui.theme.NeoPopColors as C
import com.zeropay.app.presentation.ui.theme.NeoPopType as T

private val NAV_ITEMS = listOf(
    NeoPopNavItem("home","Home",Icons.Default.Home),
    NeoPopNavItem("pay", "Pay", Icons.Default.Payments),
    NeoPopNavItem("expenses", "Expenses", Icons.Default.BarChart),
    NeoPopNavItem("history", "History", Icons.Default.History),
    NeoPopNavItem("settings", "Settings", Icons.Default.Settings)
)

@Composable
fun ZeroPayApp() {
    val app = LocalContext.current.offPayApp
    var opening by rememberSaveable { mutableStateOf(true) }
    if (opening) {
        Welcome { opening = false }
    } else MainScaffold(app)
}

@Composable
private fun MainScaffold(app: ZeroPayApplication) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: "home"
    val factory = remember(app) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return when (modelClass) {
                    ManualPayViewModel::class.java -> ManualPayViewModel(app.historyRepo,
                        openDialer = { app.startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", "*99#", null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }) as T
                    HistoryViewModel::class.java -> HistoryViewModel(app.historyRepo) as T
                    else -> error("Unknown view model")
                }
            }
        }
    }
    val pay: ManualPayViewModel = viewModel(factory = factory)
    val history: HistoryViewModel = viewModel(factory = factory)
    fun go(key: String) {
        if (route == key) return
        nav.navigate(key) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = true }
    }
    Column(Modifier.fillMaxSize().background(C.Black)) {
        Box(Modifier.weight(1f)) {
            NavHost(nav, startDestination = "home", modifier = Modifier.fillMaxSize()) {
                composable("home") { CatHome(pay) { if(it=="scan") nav.navigate("scan") else go(it) } }
                composable("pay") { ManualPayScreen(pay, onScan = { nav.navigate("scan") }, onHistory = { go("history") }) }
                composable("expenses") { ExpensesScreen(history, onHistory = { go("history") }) }
                composable("history") { LedgerHistoryScreen(history, pay, onPay = { go("pay") }) }
                composable("settings") {
                    HackathonSettings(onGuide = { nav.navigate("guide") }, onExport = { go("expenses") })
                }
                composable("scan") {
                    ScanScreen(qrManager = app.qrScannerManager, onResult = { raw -> pay.onQrScanned(raw); nav.popBackStack(); go("pay") },
                        onClose = { nav.popBackStack() }, onOpenFaq = { nav.navigate("guide") })
                }
                composable("guide") { ZeroPayGuide(onBack = { nav.popBackStack() }) }

            }
        }
        if (route in NAV_ITEMS.map { it.key }) NeoPopBottomNav(NAV_ITEMS, route, onSelect = { go(it) })
    }
}

@Composable
private fun ZeroPayGuide(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("How ZeroPay works", style = T.DisplayMedium)
        listOf("Use a bank-linked SIM on a compatible Android phone. Keep cellular signal on; turn mobile data and Wi-Fi off for the demo.",
            "Enter a UPI ID and amount. Review the payment and open the phone dialer.",
            "Verify the actual recipient and amount in the native *99# banking dialog. Enter your UPI PIN and approve there only.",
            "Return to History and review the actual result. Unknown outcomes are not counted as expenses.",
            "Open Expenses for live local graphs. Export a JSON snapshot and import it on the React website.").forEachIndexed { index, step -> Text("${index + 1}. $step", color = C.TextSecondary) }
        Button(onClick = onBack) { Text("Back") }
    }
}

@Composable
private fun HackathonSettings(onGuide: () -> Unit, onExport: () -> Unit) {

    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Settings", style = T.DisplayLarge)
        Text("Manual payments", style = T.HeadlineLarge)
        Text("Keep Google Play Protect on. In the Play Store, tap your profile → Play Protect → Settings → Scan apps with Play Protect.",color = C.TextSecondary)
        Text("ZeroPay opens your phone dialer. No phone-call, phone-state, overlay or accessibility permissions are requested. Camera access is optional for QR scanning.", color = C.TextSecondary)
        Button(onClick = onGuide, modifier = Modifier.fillMaxWidth()) { Text("Payment and demo guide") }
        OutlinedButton(onClick = onExport, modifier = Modifier.fillMaxWidth()) { Text("Export to web dashboard") }
        Text("Privacy", style = T.HeadlineLarge)
        Text("No PIN is collected by the payment screen. Financial records stay on the phone; you choose when to export limited activity. This is a hackathon prototype, not a certified UPI provider.", color = C.TextSecondary)
        Text("ZeroPay 1.3.0 · Hackathon edition", style = T.BodySmall, color = C.TextSecondary)
    }
}
