package com.example.talentbridge.DATA.LOCAL

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class WorkOrderStatus {
    OPEN,
    ASSIGNED,
    ACCEPTED,
    ESTIMATE_SENT,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED
}

enum class WorkOrderPriority {
    LOW,
    MEDIUM,
    HIGH,
    URGENT
}

@Entity(
    tableName = "work_orders",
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
data class WorkOrderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val propertyId: Long,
    val title: String,
    val description: String = "",
    val status: WorkOrderStatus = WorkOrderStatus.OPEN,
    val priority: WorkOrderPriority = WorkOrderPriority.MEDIUM,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val scheduledStartMillis: Long? = null,    // Appointment start date & time
    val scheduledEndMillis: Long? = null,      // Appointment end time (e.g., +2 hours)
    val isAppointmentConfirmed: Boolean = false, // Employee/tenant confirmed time slot
    val assignedEmployeeId: String = "",
    val assignedEmployeeName: String = "",
    val assignedWorkerPhone: String = "",
    val estimatedCost: Double = 0.0,
    val estimateNotes: String = "",
    val afterPhotoPaths: String = "",
    val notes: String = ""
) {
    val assignedWorkerName: String get() = assignedEmployeeName
}
