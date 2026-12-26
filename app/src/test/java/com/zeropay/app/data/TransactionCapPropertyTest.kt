package com.zeropay.app.data

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class TransactionCapPropertyTest : FunSpec({
    test("Full ledger retains more than 200 records for monthly analytics") {
        val dao = FakeTransactionDao()
        val repo = HistoryRepository(dao)
        repeat(250) { repo.recordTransaction("user@bank", null, "1.00", null, "Legacy") }
        dao.count() shouldBe 250
    }
    test("An unresolved payment prevents another until reviewed") {
        val dao = FakeTransactionDao()
        val repo = HistoryRepository(dao)
        val id = repo.addPending("user@bank", "1.00", "", "MANUAL", "Food")
        runCatching { repo.addPending("other@bank", "2.00", "", "AUTO", "Travel") }.isFailure shouldBe true
        repo.resolve(id, "UNKNOWN")
        runCatching { repo.addPending("other@bank", "2.00", "", "AUTO", "Travel") }.isFailure shouldBe true
        repo.resolve(id, "CONFIRMED")
        repo.addPending("other@bank", "2.00", "", "AUTO", "Travel")
        dao.count() shouldBe 2
    }
})

class FakeTransactionDao : TransactionDao {
    private val rows = MutableStateFlow<List<TransactionEntity>>(emptyList())
    private var nextId = 1L
    override fun getAll(): Flow<List<TransactionEntity>> = rows
    override suspend fun insert(transaction: TransactionEntity): Long {
        val row = transaction.copy(id = nextId++)
        rows.value = listOf(row) + rows.value
        return row.id
    }
    override suspend fun unresolvedCount() = rows.value.count { it.kind == "PAYMENT" && it.status in setOf("PENDING","UNKNOWN") }
    override suspend fun saveReply(id: Long, reply: String) { rows.value = rows.value.map { if (it.id == id && it.status == "PENDING") it.copy(carrierReply = reply) else it } }
    override suspend fun resolve(id: Long, status: String) { rows.value = rows.value.map { if (it.id == id && it.status in setOf("PENDING","UNKNOWN","LEGACY")) it.copy(status = status) else it } }
    override suspend fun trimOldest() { rows.value = rows.value.take(200) }
    override suspend fun deleteById(id: Long) { rows.value = rows.value.filterNot { it.id == id } }
    override suspend fun deleteAll() { rows.value = emptyList() }
    override suspend fun count() = rows.value.size
}
