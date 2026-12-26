package com.zeropay.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun getAll(): Flow<List<TransactionEntity>>

    @Insert
    suspend fun insert(transaction: TransactionEntity): Long

    @Query("SELECT COUNT(*) FROM transactions WHERE kind = 'PAYMENT' AND status IN ('PENDING', 'UNKNOWN')")
    suspend fun unresolvedCount(): Int

    @Transaction
    suspend fun insertPendingIfClear(transaction: TransactionEntity): Long {
        check(unresolvedCount() == 0) { "Review the existing payment first" }
        return insert(transaction)
    }

    @Query("UPDATE transactions SET carrier_reply = :reply WHERE id = :id AND status = 'PENDING'")
    suspend fun saveReply(id: Long, reply: String)

    @Query("UPDATE transactions SET status = :status WHERE id = :id AND status IN ('PENDING', 'LEGACY', 'UNKNOWN')")
    suspend fun resolve(id: Long, status: String)

    @Query("DELETE FROM transactions WHERE id NOT IN (SELECT id FROM transactions ORDER BY timestamp DESC LIMIT 200)")
    suspend fun trimOldest()

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun count(): Int
}
