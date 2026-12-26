package com.zeropay.app.presentation.screens

import android.content.Intent


import android.content.Context

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

import com.zeropay.app.presentation.ManualPayViewModel
import com.zeropay.app.presentation.ui.components.NeoPopCard
import com.zeropay.app.presentation.ui.components.NeoPopPrimaryButton
import com.zeropay.app.presentation.ui.components.NeoPopSecondaryButton
import com.zeropay.app.presentation.ui.components.NeoPopTextField
import com.zeropay.app.presentation.ui.theme.NeoPopColors
import com.zeropay.app.presentation.ui.theme.NeoPopType

val expenseCategories = listOf("UPI transfer", "Food", "Travel", "Shopping", "Bills", "Other")

@Composable
fun CategoryPicker(selected: String, onChange: (String) -> Unit, categories: List<String> = expenseCategories) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Category: $selected ▾")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            categories.forEach { category ->
                DropdownMenuItem(text = { Text(category) }, onClick = { onChange(category); open = false })
            }
        }
    }
}

@Composable
fun ManualPayScreen(vm: ManualPayViewModel, onScan: () -> Unit, onHistory: () -> Unit) {
    val form by vm.form.collectAsState()

    val txns by vm.transactions.collectAsState()

    val unresolved = txns.count { it.kind == "PAYMENT" && it.status in setOf("PENDING", "UNKNOWN") }
    val context = LocalContext.current
    var confirmation by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(NeoPopColors.Black).statusBarsPadding()
        .verticalScroll(rememberScrollState()).imePadding().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(
            androidx.compose.ui.graphics.Color(0xFF500019), androidx.compose.ui.graphics.Color(0xFFBF0824),
            androidx.compose.ui.graphics.Color(0xFFFF8671))), androidx.compose.foundation.shape.RoundedCornerShape(28.dp)).padding(18.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Send money", style = NeoPopType.HeadlineLarge, color = NeoPopColors.TextPrimary)
                Text("Manual UPI · *99#", color = NeoPopColors.TextPrimary)
            }
            Kitten(94)
        }
        Text("Use your bank-linked SIM. Enter the recipient and amount in the bank menu after you press Call.",color = NeoPopColors.TextSecondary)
        if (unresolved > 0) {
            Text("$unresolved unresolved payment(s). Check the bank before retrying.", color = NeoPopColors.Warn)
            NeoPopSecondaryButton(text = "Review payment in History", onClick = onHistory, modifier = Modifier.fillMaxWidth())
        }
        NeoPopTextField(value = form.vpa, onValueChange = vm::vpa, label = "Recipient UPI ID", placeholder = "name@bank", modifier = Modifier.fillMaxWidth())
        NeoPopTextField(value = form.amount, onValueChange = vm::amount, label = "Amount (₹)", placeholder = "1.00", keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal, modifier = Modifier.fillMaxWidth())
        NeoPopTextField(value = form.note, onValueChange = vm::note, label = "Note (local only)", placeholder = "Optional", modifier = Modifier.fillMaxWidth())
        CategoryPicker(form.category, vm::category)
        if (form.error.isNotBlank()) Text(form.error, color = NeoPopColors.Danger, style = NeoPopType.BodyMedium)
        NeoPopPrimaryButton(text = "Review & open dialer",
            onClick = { val failure = vm.validate(); if (failure == null) confirmation = true else vm.showError(failure) },
            enabled = !form.busy && unresolved == 0, modifier = Modifier.fillMaxWidth())
        NeoPopSecondaryButton(text = "Scan UPI QR", leadingIcon = Icons.Default.QrCodeScanner, onClick = onScan, modifier = Modifier.fillMaxWidth())
        OutlinedButton(onClick = {
            runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", "*99#", null))) }
                .onFailure { vm.showError("No compatible phone dialer was found.") }
        }, modifier = Modifier.fillMaxWidth()) { Text("Open *99# for bank setup / balance") }
        Text("No PIN is entered in ZeroPay. A payment is only added to spending after you review the bank result.",
            style = NeoPopType.BodySmall, color = NeoPopColors.TextSecondary)
    }
    if (confirmation) AlertDialog(onDismissRequest = { confirmation = false },
        title = { Text("Review payment") },
        text = { Text("₹${form.amount} to ${form.vpa}\n\nManual payment\nPress Call in the native dialer, then check the actual recipient and amount in the bank dialog. Enter your UPI PIN there only. After completion, return to History to record the outcome.") },
        confirmButton = { TextButton(onClick = { confirmation = false; vm.start() }) { Text("Open dialer") } },
        dismissButton = { TextButton(onClick = { confirmation = false }) { Text("Cancel") } })
}
