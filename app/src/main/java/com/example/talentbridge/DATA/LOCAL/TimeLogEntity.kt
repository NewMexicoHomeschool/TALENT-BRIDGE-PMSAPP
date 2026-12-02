package com.example.talentbridge.DATA.LOCAL

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "time_logs")
data class TimeLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val employeeId: String,
    val employeeName: String,
    val propertyId: Long? = null,      // Optional: tie shift to a specific property
    val workOrderId: Long? = null,     // Optional: tie shift to a specific job
    val clockInMillis: Long,
    val clockOutMillis: Long? = null,  // Null while currently clocked in
    val hourlyRate: Double = 25.0,     // Used to calculate labor cost
    val notes: String = ""
) {
    // Helper to calculate total hours worked (uses current time if still clocked in)
    fun getDurationHours(nowMillis: Long = System.currentTimeMillis()): Double {
        val end = clockOutMillis ?: nowMillis
        val diffMillis = (end - clockInMillis).coerceAtLeast(0L)
        return diffMillis / (1000.0 * 60.0 * 60.0)
    }
}
