package com.example.talentbridge.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.talentbridge.DATA.LOCAL.AppDatabase
import com.example.talentbridge.DATA.LOCAL.PropertyEntity
import com.example.talentbridge.DATA.LOCAL.TimeLogEntity
import com.example.talentbridge.DATA.LOCAL.TransactionEntity
import com.example.talentbridge.DATA.LOCAL.TransactionType
import com.example.talentbridge.DATA.LOCAL.WorkOrderEntity
import com.example.talentbridge.DATA.LOCAL.WorkOrderStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class DashboardUiState(
    val monthlyIncome: Double = 0.0,
    val monthlyExpenses: Double = 0.0,
    val netCashFlow: Double = 0.0,
    val properties: List<PropertyEntity> = emptyList(),
    val recentTransactions: List<TransactionEntity> = emptyList()
)

class LandlordViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val propertyDao = database.propertyDao()
    private val transactionDao = database.transactionDao()
    private val workOrderDao = database.workOrderDao()
    private val timeLogDao = database.timeLogDao()

    private val monthBounds: Pair<Long, Long> = getCurrentMonthBounds()

    val uiState: StateFlow<DashboardUiState> = combine(
        transactionDao.getTotalIncome(monthBounds.first, monthBounds.second),
        transactionDao.getTotalExpenses(monthBounds.first, monthBounds.second),
        propertyDao.getAllProperties(),
        transactionDao.getAllTransactions()
    ) { income, expenses, properties, transactions ->
        DashboardUiState(
            monthlyIncome = income,
            monthlyExpenses = expenses,
            netCashFlow = income - expenses,
            properties = properties,
            recentTransactions = transactions.take(5)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState()
    )

    val scheduledWorkOrders: StateFlow<List<WorkOrderEntity>> = workOrderDao.getAllScheduledWorkOrders().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allWorkOrders: StateFlow<List<WorkOrderEntity>> = workOrderDao.getAllWorkOrders()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val activeShift: StateFlow<TimeLogEntity?> = timeLogDao.getActiveShift()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val allTimeLogs: StateFlow<List<TimeLogEntity>> = timeLogDao.getAllTimeLogs()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // --- Property Detail Streams ---
    fun getPropertyById(propertyId: Long): Flow<PropertyEntity?> {
        return propertyDao.getPropertyById(propertyId)
    }

    fun getTransactionsForProperty(propertyId: Long): Flow<List<TransactionEntity>> {
        return transactionDao.getTransactionsForProperty(propertyId)
    }

    // --- Time Clock Mutations ---
    fun clockIn(
        employeeName: String,
        propertyId: Long? = null,
        workOrderId: Long? = null,
        hourlyRate: Double = 25.0
    ) {
        viewModelScope.launch {
            timeLogDao.insertTimeLog(
                TimeLogEntity(
                    employeeId = employeeName.lowercase().replace(" ", "_"),
                    employeeName = employeeName.trim(),
                    propertyId = propertyId,
                    workOrderId = workOrderId,
                    clockInMillis = System.currentTimeMillis(),
                    hourlyRate = hourlyRate
                )
            )
        }
    }

    fun clockOut(shift: TimeLogEntity, notes: String = "", logAsPropertyExpense: Boolean = true) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val completedShift = shift.copy(
                clockOutMillis = now,
                notes = notes.trim()
            )
            timeLogDao.updateTimeLog(completedShift)

            // Automatically post labor cost to the property's expense ledger
            if (logAsPropertyExpense && shift.propertyId != null) {
                val hours = completedShift.getDurationHours(now)
                val laborCost = hours * shift.hourlyRate
                if (laborCost > 0.01) {
                    transactionDao.insertTransaction(
                        TransactionEntity(
                            propertyId = shift.propertyId,
                            type = TransactionType.EXPENSE,
                            category = "Maintenance Labor",
                            amount = String.format(java.util.Locale.US, "%.2f", laborCost).toDouble(),
                            dateEpochMillis = now,
                            notes = "${shift.employeeName} (${String.format(java.util.Locale.US, "%.2f", hours)} hrs)"
                        )
                    )
                }
            }
        }
    }

    // --- Work Order Mutations ---
    fun scheduleWorkOrder(workOrder: WorkOrderEntity) {
        viewModelScope.launch {
            workOrderDao.insertWorkOrder(workOrder)
        }
    }

    fun saveWorkOrder(workOrder: WorkOrderEntity) {
        viewModelScope.launch {
            workOrderDao.insertWorkOrder(
                workOrder.copy(updatedAtMillis = System.currentTimeMillis())
            )
        }
    }

    fun acceptWorkOrder(workOrder: WorkOrderEntity) {
        viewModelScope.launch {
            workOrderDao.updateWorkOrder(
                workOrder.copy(
                    status = WorkOrderStatus.ACCEPTED,
                    isAppointmentConfirmed = true,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun submitWorkOrderEstimate(workOrder: WorkOrderEntity, cost: Double, notes: String) {
        viewModelScope.launch {
            workOrderDao.updateWorkOrder(
                workOrder.copy(
                    estimatedCost = cost,
                    estimateNotes = notes.trim(),
                    status = WorkOrderStatus.ESTIMATE_SENT,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun updateWorkOrderStatus(workOrder: WorkOrderEntity, newStatus: WorkOrderStatus) {
        viewModelScope.launch {
            workOrderDao.updateWorkOrder(
                workOrder.copy(
                    status = newStatus,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun addPhotoToWorkOrder(workOrder: WorkOrderEntity, photoPath: String) {
        viewModelScope.launch {
            val updatedPaths = if (workOrder.afterPhotoPaths.isBlank()) {
                photoPath
            } else {
                "${workOrder.afterPhotoPaths},$photoPath"
            }
            workOrderDao.updateWorkOrder(
                workOrder.copy(
                    afterPhotoPaths = updatedPaths,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    // --- Mutations ---
    fun addProperty(
        name: String,
        address: String,
        monthlyRent: Double,
        tenantName: String,
        tenantPhone: String
    ) {
        viewModelScope.launch {
            propertyDao.insertProperty(
                PropertyEntity(
                    name = name.trim(),
                    address = address.trim(),
                    monthlyRent = monthlyRent,
                    tenantName = tenantName.trim(),
                    tenantPhone = tenantPhone.trim()
                )
            )
        }
    }

    fun logRentPayment(property: PropertyEntity) {
        addTransaction(
            propertyId = property.id,
            type = TransactionType.INCOME,
            category = "Rent",
            amount = property.monthlyRent,
            notes = "Monthly rent - ${property.name}"
        )
    }

    fun addTransaction(
        propertyId: Long,
        type: TransactionType,
        category: String,
        amount: Double,
        dateEpochMillis: Long = System.currentTimeMillis(),
        notes: String
    ) {
        viewModelScope.launch {
            transactionDao.insertTransaction(
                TransactionEntity(
                    propertyId = propertyId,
                    type = type,
                    category = category.trim(),
                    amount = amount,
                    dateEpochMillis = dateEpochMillis,
                    notes = notes.trim()
                )
            )
        }
    }

    fun restoreTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            transactionDao.insertTransaction(transaction)
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            transactionDao.deleteTransaction(transaction)
        }
    }

    private fun getCurrentMonthBounds(): Pair<Long, Long> {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val start = calendar.timeInMillis

        calendar.add(Calendar.MONTH, 1)
        calendar.add(Calendar.MILLISECOND, -1)
        val end = calendar.timeInMillis

        return Pair(start, end)
    }
}
