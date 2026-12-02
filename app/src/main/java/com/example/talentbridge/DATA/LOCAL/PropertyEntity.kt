package com.example.talentbridge.DATA.LOCAL

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "properties")
data class PropertyEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,                  // e.g., "Oak Street Apt 2B"
    val address: String,               // e.g., "123 Oak St, Unit 2B"
    val monthlyRent: Double,           // Expected monthly rent
    val tenantName: String = "",       // Current tenant name
    val tenantPhone: String = "",      // For 1-tap Call/SMS
    val tenantEmail: String = "",      // For 1-tap Email/Receipt sharing
    val leaseEndDateMillis: Long? = null, // Optional lease expiration timestamp
    val notes: String = ""
)