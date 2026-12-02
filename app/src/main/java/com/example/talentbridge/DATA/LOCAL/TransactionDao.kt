package com.example.talentbridge.DATA.LOCAL

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Query("SELECT * FROM transactions ORDER BY dateEpochMillis DESC")
    fun getAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE propertyId = :propertyId ORDER BY dateEpochMillis DESC")
    fun getTransactionsForProperty(propertyId: Long): Flow<List<TransactionEntity>>

    // Total Income for a date range (e.g., current month or year)
    @Query("""
        SELECT COALESCE(SUM(amount), 0.0) 
        FROM transactions 
        WHERE type = 'INCOME' AND dateEpochMillis BETWEEN :startMillis AND :endMillis
    """)
    fun getTotalIncome(startMillis: Long, endMillis: Long): Flow<Double>

    // Total Expenses for a date range
    @Query("""
        SELECT COALESCE(SUM(amount), 0.0) 
        FROM transactions 
        WHERE type = 'EXPENSE' AND dateEpochMillis BETWEEN :startMillis AND :endMillis
    """)
    fun getTotalExpenses(startMillis: Long, endMillis: Long): Flow<Double>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Delete
    suspend fun deleteTransaction(transaction: TransactionEntity)
}