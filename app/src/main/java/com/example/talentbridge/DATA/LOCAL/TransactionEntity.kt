package com.example.talentbridge.DATA.LOCAL

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class TransactionType {
    INCOME,
    EXPENSE
}

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = PropertyEntity::class,
            parentColumns = ["id"],
            childColumns = ["propertyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["propertyId"])]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val propertyId: Long,
    val type: TransactionType,
    val category: String,              // e.g., "Rent", "Plumbing", "Insurance"
    val amount: Double,
    val dateEpochMillis: Long,         // Timestamp of payment/expense
    val receiptImagePath: String? = null, // Local file path to receipt photo
    val notes: String = ""
)