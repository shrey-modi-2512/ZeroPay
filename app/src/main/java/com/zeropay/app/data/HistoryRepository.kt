package com.zeropay.app.data

import kotlinx.coroutines.flow.Flow

class HistoryRepository(private val dao: TransactionDao) {

    val transactions: Flow<List<TransactionEntity>> = dao.getAll()

    suspend fun recordTransaction(
        vpa: String,
        payeeName: String?,
        amount: String,
        note: String?,
        carrierReply: String
    ) {
        val entity = TransactionEntity(
            vpa = vpa,
            payeeName = payeeName,
            amount = amount,
            note = note,
            carrierReply = carrierReply,
            timestamp = System.currentTimeMillis()
        )
        dao.insert(entity)

    }

    suspend fun addPending(vpa: String, amount: String, note: String, method: String, category: String): Long =
        dao.insertPendingIfClear(TransactionEntity(vpa = vpa, payeeName = null, amount = amount, note = note,
            carrierReply = "Awaiting bank result", timestamp = System.currentTimeMillis(),
            status = "PENDING", method = method, category = category))

    suspend fun addLedgerEntry(amount: String, note: String, category: String, kind: String) =
        dao.insert(TransactionEntity(vpa = "", payeeName = null, amount = amount, note = note,
            carrierReply = "Manually entered ledger item (no bank transaction)", timestamp = System.currentTimeMillis(),
            status = "RECORDED", method = "LEDGER", category = category, kind = kind))

    suspend fun saveReply(id: Long, reply: String) = dao.saveReply(id, reply)
    suspend fun resolve(id: Long, status: String) {
        require(status in setOf("CONFIRMED", "FAILED", "UNKNOWN"))
        dao.resolve(id, status)
    }

    /** Delete a single transaction by id. */
    suspend fun delete(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearHistory() {
        dao.deleteAll()
    }

    suspend fun count(): Int = dao.count()
}
