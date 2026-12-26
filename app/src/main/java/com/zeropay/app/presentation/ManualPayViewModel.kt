package com.zeropay.app.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zeropay.app.data.HistoryRepository

import com.zeropay.app.data.TransactionEntity
import com.zeropay.app.domain.InputValidator

import com.zeropay.app.domain.UpiParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ManualForm(val vpa: String = "", val amount: String = "", val note: String = "",
    val category: String = "UPI transfer", val error: String = "", val busy: Boolean = false)

class ManualPayViewModel(
    private val history: HistoryRepository,

    private val openDialer: () -> Unit
) : ViewModel() {
    private val _form = MutableStateFlow(ManualForm())
    val form = _form.asStateFlow()

    val transactions = history.transactions.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())


    fun vpa(value: String) { _form.update { it.copy(vpa = value, error = "") } }
    fun amount(value: String) { _form.update { it.copy(amount = value, error = "") } }
    fun note(value: String) { _form.update { it.copy(note = value.take(120)) } }
    fun category(value: String) { _form.update { it.copy(category = value) } }
    fun onQrScanned(raw: String) {
        val parsed = UpiParser.parse(raw) ?: run {
            _form.update { it.copy(error = "QR does not contain a supported UPI address") }; return
        }
        _form.update { it.copy(vpa = parsed.vpa, amount = parsed.amount ?: it.amount,
            note = parsed.transactionNote?.take(120) ?: "", error = "") }
    }
    fun prefill(txn: TransactionEntity) {
        _form.value = ManualForm(vpa = txn.vpa, amount = txn.amount, note = txn.note.orEmpty(), category = txn.category)
    }

    fun validate(): String? {
        val form = _form.value
        return InputValidator.validateVpa(form.vpa).takeIf { !it.isValid }?.errorMessage
            ?: InputValidator.validateAmount(form.amount).takeIf { !it.isValid }?.errorMessage
    }
    fun showError(message: String) { _form.update { it.copy(error = message) } }

    // A payment attempt is durable BEFORE opening the carrier. No PIN exists in this model.
    fun start() {
        if (_form.value.busy) return
        val failure = validate()
        if (failure != null) { showError(failure); return }
        if (transactions.value.any { it.kind == "PAYMENT" && it.status in setOf("PENDING", "UNKNOWN") }) {
            showError("Review the unresolved payment in History before starting another.")
            return
        }
        val draft = _form.value
        _form.update { it.copy(busy = true, error = "") }
        viewModelScope.launch {
            var id: Long? = null
            try {
                val savedId = history.addPending(draft.vpa.trim(), draft.amount.trim(), draft.note,
                    "MANUAL", draft.category)
                id = savedId
                // ACTION_DIAL only. The user presses Call, enters details and authorizes in the bank UI.
                openDialer()
                _form.value = ManualForm()
            } catch (e: Exception) {
                id?.let { history.saveReply(it, "Could not open the dialer. Review the outcome before retrying.") }
                showError("Could not open USSD. Review History before trying again.")
            } finally {
                _form.update { it.copy(busy = false) }
            }
        }
    }

    fun resolve(txn: TransactionEntity, status: String) {
        viewModelScope.launch { history.resolve(txn.id, status) }
    }
}
