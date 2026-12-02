package com.example.talentbridge.DATA.LOCAL

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkOrderDao {

    @Query("SELECT * FROM work_orders ORDER BY createdAtMillis DESC")
    fun getAllWorkOrders(): Flow<List<WorkOrderEntity>>

    @Query("SELECT * FROM work_orders WHERE propertyId = :propertyId ORDER BY createdAtMillis DESC")
    fun getWorkOrdersForProperty(propertyId: Long): Flow<List<WorkOrderEntity>>

    @Query("SELECT * FROM work_orders WHERE id = :workOrderId")
    fun getWorkOrderById(workOrderId: Long): Flow<WorkOrderEntity?>

    @Query("""
        SELECT * FROM work_orders 
        WHERE scheduledStartMillis BETWEEN :dayStartMillis AND :dayEndMillis 
        ORDER BY scheduledStartMillis ASC
    """)
    fun getAppointmentsForDay(dayStartMillis: Long, dayEndMillis: Long): Flow<List<WorkOrderEntity>>

    @Query("SELECT * FROM work_orders WHERE scheduledStartMillis IS NOT NULL ORDER BY scheduledStartMillis ASC")
    fun getAllScheduledWorkOrders(): Flow<List<WorkOrderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkOrder(workOrder: WorkOrderEntity): Long

    @Update
    suspend fun updateWorkOrder(workOrder: WorkOrderEntity)

    @Delete
    suspend fun deleteWorkOrder(workOrder: WorkOrderEntity)
}
