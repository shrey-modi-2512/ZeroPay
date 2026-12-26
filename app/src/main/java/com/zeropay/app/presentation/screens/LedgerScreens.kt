package com.zeropay.app.presentation.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.zeropay.app.data.TransactionEntity
import com.zeropay.app.presentation.ManualPayViewModel
import com.zeropay.app.presentation.HistoryViewModel
import com.zeropay.app.presentation.ui.components.NeoPopCard
import com.zeropay.app.presentation.ui.components.NeoPopTextField
import com.zeropay.app.presentation.ui.theme.NeoPopColors as C
import com.zeropay.app.presentation.ui.theme.NeoPopType as T
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal fun money(value: BigDecimal) = "₹" + String.format(Locale("en", "IN"), "%,.2f", value)
internal fun TransactionEntity.value() = amount.toBigDecimalOrNull()?.max(BigDecimal.ZERO) ?: BigDecimal.ZERO
internal fun TransactionEntity.counted() = (kind == "PAYMENT" && status == "CONFIRMED") || (kind in setOf("EXPENSE", "INCOME") && status == "RECORDED")
internal fun TransactionEntity.statusLabel() = when (status) {
    "CONFIRMED" -> "User confirmed"
    "FAILED" -> "Bank failure reported"
    "UNKNOWN" -> "Uncertain · check bank"
    "LEGACY" -> "Legacy · review required"
    "RECORDED" -> "Manual ledger entry"
    else -> "Awaiting review"
}
private fun dateText(timestamp: Long) = DateTimeFormatter.ofPattern("d MMM, h:mm a").withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(timestamp))

@Composable
fun LedgerHistoryScreen(vm: HistoryViewModel, payVm: ManualPayViewModel, onPay: () -> Unit) {
    val records by vm.transactions.collectAsState()
    var filter by rememberSaveable { mutableStateOf("All") }
    var review by remember { mutableStateOf<TransactionEntity?>(null) }
    var saved by remember { mutableStateOf<Long?>(null) }
    records.firstOrNull { it.id == saved && it.status == "CONFIRMED" }?.let { payment ->
        AlertDialog(onDismissRequest = { saved = null },
            title = { Text("Expense recorded") },
            text = { Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Kitten(192,true)
                Text(money(payment.value()), style = T.DisplayMedium)
                Text("You confirmed this payment. This entry is a personal record, not a bank receipt.")
            } },
            confirmButton = { TextButton(onClick = { saved = null }) { Text("Done") } })
    }
    var outcome by remember { mutableStateOf("") }
    var delete by remember { mutableStateOf<TransactionEntity?>(null) }
    val shown = records.filter { when (filter) {
        "Review" -> it.status in setOf("PENDING", "UNKNOWN", "LEGACY")
        "Completed" -> it.counted()
        "Failed" -> it.status == "FAILED"
        else -> true
    } }
    Column(Modifier.fillMaxSize().background(C.Black).statusBarsPadding().padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("History", color = C.TextPrimary, style = T.DisplayLarge)
        Text("Review your bank response before marking a payment complete.", color = C.TextSecondary, style = T.BodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf("All", "Review", "Completed", "Failed").forEach { name ->
                FilterChip(selected = filter == name, onClick = { filter = name }, label = { Text(name, style = T.LabelSmall) })
            }
        }
        if (shown.isEmpty()) {
            NeoPopCard(Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("No records in this view", style = T.HeadlineLarge)
                    Text("Start in Pay, then return here to review the result.", color = C.TextSecondary)
                    Button(onClick = onPay) { Text("Go to Pay") }
                }
            }
        } else LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(shown, key = { it.id }) { item ->
                NeoPopCard(Modifier.fillMaxWidth(), cornerRadius = 14.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(if (item.kind == "PAYMENT") item.vpa else item.category, style = T.TitleLarge)
                                Text("${when(item.method) { "GUIDED", "AUTO", "ADVANCED" -> "Earlier version"; "MANUAL" -> "Manual"; else -> "Ledger" }} · ${dateText(item.timestamp)}", style = T.BodySmall, color = C.TextSecondary)
                            }
                            Text((if (item.kind == "INCOME") "+" else "") + money(item.value()), style = T.TitleLarge)
                        }
                        Text(item.statusLabel(), color = when (item.status) {
                            "CONFIRMED", "RECORDED" -> C.Accent
                            "FAILED" -> C.Danger
                            else -> C.Warn
                        }, style = T.LabelMedium)
                        if (item.kind == "PAYMENT") {
                            Text("Carrier / session message", color = C.TextSecondary, style = T.LabelSmall)
                            Text(if (item.carrierReply == "Awaiting bank result" && item.status != "PENDING") "No carrier message captured. Outcome recorded by you." else item.carrierReply, color = C.TextPrimary, style = T.BodySmall)
                        }
                        item.note?.takeIf { it.isNotBlank() }?.let { Text(it, color = C.TextSecondary, style = T.BodySmall) }
                        if (item.status in setOf("PENDING", "UNKNOWN", "LEGACY")) {
                            Button(onClick = { review = item; outcome = "" }, modifier = Modifier.fillMaxWidth()) { Text("Review bank outcome") }
                        }
                        // Do not delete an unresolved attempt to circumvent the retry guard.
                        if (item.status !in setOf("PENDING", "UNKNOWN")) TextButton(onClick = { delete = item }) { Text("Delete record") }
                    }
                }
            }
        }
    }
    review?.let { item ->
        AlertDialog(onDismissRequest = { review = null }, title = { Text("Check your actual bank result") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Was ${money(item.value())} sent to ${item.vpa}? Check the bank's final message or statement. Do not mark success based only on a reference number or a timeout.")
                    listOf("CONFIRMED" to "Bank shows success, amount and recipient match",
                        "FAILED" to "Bank shows definite failure / no debit",
                        "UNKNOWN" to "Not sure — retain for later review").forEach { (key, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = outcome == key, onClick = { outcome = key })
                            Text(label, style = T.BodySmall)
                        }
                    }
                }
            }, confirmButton = { TextButton(enabled = outcome.isNotBlank(), onClick = { if(outcome=="CONFIRMED") saved=item.id; payVm.resolve(item, outcome); review = null }) { Text("Save outcome") } },
            dismissButton = { TextButton(onClick = { review = null }) { Text("Cancel") } })
    }
    delete?.let { item ->
        AlertDialog(onDismissRequest = { delete = null }, title = { Text("Delete local record?") },
            text = { Text("This changes only your ZeroPay history, not your bank account.") },
            confirmButton = { TextButton(onClick = { vm.deleteTransaction(item.id); delete = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { delete = null }) { Text("Cancel") } })
    }
}

data class ExpenseBucket(val label: String, val start: Long, val end: Long)
fun expenseBuckets(period: String, now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): List<ExpenseBucket> {
    val today = now.atZone(zone).toLocalDate()
    fun start(date: LocalDate) = date.atStartOfDay(zone).toInstant().toEpochMilli()
    return when (period) {
        "Daily" -> (0..5).map { i ->
            val from = today.atTime(i * 4, 0).atZone(zone).toInstant().toEpochMilli()
            val until = if (i == 5) start(today.plusDays(1)) else today.atTime((i + 1) * 4, 0).atZone(zone).toInstant().toEpochMilli()
            ExpenseBucket("${i * 4}h", from, until)
        }
        "Monthly" -> (0..5).map { i ->
            val from = today.minusDays((29 - i * 5).toLong())
            ExpenseBucket(from.format(DateTimeFormatter.ofPattern("d MMM")), start(from), start(from.plusDays(5)))
        }
        else -> (0..6).map { i ->
            val from = today.minusDays((6 - i).toLong())
            ExpenseBucket(from.format(DateTimeFormatter.ofPattern("EEE")), start(from), start(from.plusDays(1)))
        }
    }
}

private fun ledgerJson(records: List<TransactionEntity>): String = JSONObject().apply {
    put("schemaVersion", 1)
    put("currency", "INR")
    put("timeZone", ZoneId.systemDefault().id)
    put("exportedAt", System.currentTimeMillis())
    put("records", JSONArray().apply {
        records.forEach { row ->
            put(JSONObject().apply {
                put("id", row.id.toString())
                put("amount", row.amount)
                put("timestamp", row.timestamp)
                put("status", row.status)
                put("method", row.method)
                put("category", row.category)
                put("kind", row.kind)
            })
        }
    })
}.toString(2)

@Composable
fun ExpensesScreen(vm: HistoryViewModel, onHistory: () -> Unit) {
    val records by vm.transactions.collectAsState()
    var period by rememberSaveable { mutableStateOf("Weekly") }
    var add by remember { mutableStateOf(false) }
    var exportConfirm by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var snapshot by remember { mutableStateOf("") }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(snapshot.toByteArray(Charsets.UTF_8)) }
                        ?: error("No output stream")
                }
            }
            Toast.makeText(context, if (result.isSuccess) "ZeroPay export saved" else "Export failed", Toast.LENGTH_LONG).show()
            snapshot = ""
        } else snapshot = ""
    }
    val windows = expenseBuckets(period)
    val eligible = records.filter { it.counted() && it.timestamp >= windows.first().start && it.timestamp < windows.last().end }
    val outgoing = eligible.filter { it.kind != "INCOME" }
    val incoming = eligible.filter { it.kind == "INCOME" }
    val bars = windows.map { bucket -> outgoing.filter { it.timestamp >= bucket.start && it.timestamp < bucket.end }.fold(BigDecimal.ZERO) { a, t -> a + t.value() } }
    val total = bars.fold(BigDecimal.ZERO) { a, b -> a + b }
    val income = incoming.fold(BigDecimal.ZERO) { a, t -> a + t.value() }
    val maximum = bars.maxOrNull()?.max(BigDecimal.ONE) ?: BigDecimal.ONE
    Column(Modifier.fillMaxSize().background(C.Black).statusBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Expenses", style = T.DisplayLarge, color = C.TextPrimary)
        Text("Your recorded money activity · not a bank balance", color = C.TextSecondary, style = T.BodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Daily", "Weekly", "Monthly").forEach { p -> FilterChip(selected = p == period, onClick = { period = p }, label = { Text(p) }) }
        }
        NeoPopCard(Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("TOTAL SPENT", style = T.LabelMedium, color = C.Accent)
                Text(money(total), style = T.DisplayLarge)
                Text(if (period == "Daily") "Today" else if (period == "Weekly") "Last 7 days" else "Last 30 days", color = C.TextSecondary)
                Row(Modifier.fillMaxWidth().height(148.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                    windows.forEachIndexed { index, bucket ->
                        val ratio = bars[index].toDouble() / maximum.toDouble()
                        val animated by animateFloatAsState(ratio.toFloat().coerceIn(0f, 1f), label = "bar")
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                            Text(if (bars[index].signum() > 0) "₹" + bars[index].stripTrailingZeros().toPlainString() else "–", style = T.LabelSmall, maxLines = 1)
                            Box(Modifier.fillMaxWidth().height((animated * 90).dp.coerceAtLeast(2.dp)).background(if (bars[index].signum() > 0) C.Accent else C.Border, RoundedCornerShape(5.dp)))
                            Text(bucket.label, style = T.LabelSmall, color = C.TextSecondary, maxLines = 1)
                        }
                    }
                }
                if (outgoing.isEmpty()) Text("No confirmed spending in this period yet.", color = C.TextSecondary)
                Text("${outgoing.size} spending records · pending and failed payments excluded", style = T.BodySmall, color = C.TextSecondary)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NeoPopCard(Modifier.weight(1f)) { Column { Text("Recorded income", color = C.TextSecondary, style = T.LabelSmall); Text(money(income), style = T.TitleLarge) } }
            NeoPopCard(Modifier.weight(1f)) { Column { Text("Net recorded flow", color = C.TextSecondary, style = T.LabelSmall); Text(money(income.subtract(total)), style = T.TitleLarge) } }
        }
        Text("Categories", style = T.HeadlineLarge)
        outgoing.groupBy { it.category }.mapValues { (_, rows) -> rows.fold(BigDecimal.ZERO) { a, t -> a + t.value() } }
            .toList().sortedByDescending { it.second }.forEach { (category, amount) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(category); Text(money(amount), color = C.Accent) }
                LinearProgressIndicator(progress = { if (total.signum() == 0) 0f else (amount.toDouble()/total.toDouble()).toFloat().coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth(), color = C.Accent)
            }
        Button(onClick = { add = true }, modifier = Modifier.fillMaxWidth()) { Text("Add income or expense") }
        OutlinedButton(onClick = { exportConfirm = true }, modifier = Modifier.fillMaxWidth()) { Text("Export dashboard JSON") }
        Text("Import this file into the React dashboard. No UPI ID, PIN, note or carrier response is exported. Amounts and dates are still private.",
            style = T.BodySmall, color = C.TextSecondary)
        TextButton(onClick = onHistory) { Text("Review transaction history") }
    }
    if (exportConfirm) AlertDialog(onDismissRequest = { exportConfirm = false }, title = { Text("Export your local activity?") },
        text = { Text("Save a private JSON snapshot containing amounts, dates, categories, status and method. It does not contain payment credentials or recipients.") },
        confirmButton = { TextButton(onClick = { exportConfirm = false; snapshot = ledgerJson(records); save.launch("zeropay-activity.json") }) { Text("Choose save location") } },
        dismissButton = { TextButton(onClick = { exportConfirm = false }) { Text("Cancel") } })
    if (add) {
        var amount by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Other") }
        var kind by remember { mutableStateOf("EXPENSE") }
        val valid = Regex("^\\d{1,8}(\\.\\d{1,2})?$").matches(amount) && (amount.toBigDecimalOrNull()?.signum() ?: 0) > 0
        AlertDialog(onDismissRequest = { add = false }, title = { Text("Record local activity") }, text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = kind == "EXPENSE", onClick = {kind = "EXPENSE"}, label = {Text("Expense")})
                    FilterChip(selected = kind == "INCOME", onClick = {kind = "INCOME"}, label = {Text("Income")})
                }
                NeoPopTextField(value = amount, onValueChange = { amount = it }, label = "Amount (₹)", keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
                NeoPopTextField(value = note, onValueChange = { note = it.take(120) }, label = "Note (optional)")
                CategoryPicker(category, { category = it }, expenseCategories + "Income")
                Text("Records activity only. Does not move money.", style = T.BodySmall)
            }
        }, confirmButton = { TextButton(enabled = valid, onClick = { vm.addLedgerEntry(amount, note, category, kind); add = false }) { Text("Record") } },
            dismissButton = { TextButton(onClick = { add = false }) { Text("Cancel") } })
    }
}
