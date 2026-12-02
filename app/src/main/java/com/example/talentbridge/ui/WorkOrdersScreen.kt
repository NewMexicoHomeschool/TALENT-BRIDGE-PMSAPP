package com.example.talentbridge.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.talentbridge.DATA.LOCAL.PropertyEntity
import com.example.talentbridge.DATA.LOCAL.TimeLogEntity
import com.example.talentbridge.DATA.LOCAL.WorkOrderEntity
import com.example.talentbridge.DATA.LOCAL.WorkOrderStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkOrdersScreen(
    workOrders: List<WorkOrderEntity>,
    activeShift: TimeLogEntity?,
    timeLogs: List<TimeLogEntity>,
    properties: List<PropertyEntity>,
    onClockIn: (String, Long?) -> Unit,
    onClockOut: (TimeLogEntity, String) -> Unit,
    onAcceptJob: (WorkOrderEntity) -> Unit,
    onSubmitEstimate: (WorkOrderEntity, Double, String) -> Unit,
    onUpdateStatus: (WorkOrderEntity, WorkOrderStatus) -> Unit,
    onPhotoAdded: (WorkOrderEntity, String) -> Unit
) {
    var selectedFilter by remember { mutableStateOf<WorkOrderStatus?>(null) }

    val filteredOrders = remember(workOrders, selectedFilter) {
        if (selectedFilter == null) workOrders
        else workOrders.filter { it.status == selectedFilter }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Work Orders & Time Clock", fontWeight = FontWeight.Bold) }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Time Clock Card right above the work order list
            TimeClockCard(
                activeShift = activeShift,
                properties = properties,
                onClockIn = onClockIn,
                onClockOut = onClockOut
            )

            // Quick Status Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == null,
                    onClick = { selectedFilter = null },
                    label = { Text("All") }
                )
                FilterChip(
                    selected = selectedFilter == WorkOrderStatus.ASSIGNED,
                    onClick = { selectedFilter = WorkOrderStatus.ASSIGNED },
                    label = { Text("New") }
                )
                FilterChip(
                    selected = selectedFilter == WorkOrderStatus.IN_PROGRESS,
                    onClick = { selectedFilter = WorkOrderStatus.IN_PROGRESS },
                    label = { Text("Active") }
                )
                FilterChip(
                    selected = selectedFilter == WorkOrderStatus.COMPLETED,
                    onClick = { selectedFilter = WorkOrderStatus.COMPLETED },
                    label = { Text("Done") }
                )
            }

            if (filteredOrders.isEmpty()) {
                Text(
                    text = "No work orders match this filter. Book a maintenance appointment in the Schedule tab to create one.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredOrders, key = { it.id }) { order ->
                        WorkOrderCard(
                            workOrder = order,
                            onAcceptJob = { onAcceptJob(order) },
                            onSubmitEstimate = { cost, notes -> onSubmitEstimate(order, cost, notes) },
                            onUpdateStatus = { newStatus -> onUpdateStatus(order, newStatus) },
                            onPhotoAdded = { path -> onPhotoAdded(order, path) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WorkOrderCard(
    workOrder: WorkOrderEntity,
    onAcceptJob: () -> Unit,
    onSubmitEstimate: (Double, String) -> Unit,
    onUpdateStatus: (WorkOrderStatus) -> Unit,
    onPhotoAdded: (String) -> Unit
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = workOrder.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                AssistChip(
                    onClick = {},
                    label = { Text(workOrder.status.name.replace("_", " ")) }
                )
            }

            if (workOrder.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = workOrder.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (workOrder.assignedEmployeeName.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Assigned: ${workOrder.assignedEmployeeName}",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when {
                    workOrder.status == WorkOrderStatus.ASSIGNED || workOrder.status == WorkOrderStatus.OPEN -> {
                        Button(onClick = onAcceptJob) {
                            Text("Accept Job")
                        }
                    }
                    workOrder.status == WorkOrderStatus.ACCEPTED -> {
                        Button(onClick = { onSubmitEstimate(150.0, "Standard repair estimate") }) {
                            Text("Send Estimate")
                        }
                    }
                    workOrder.status == WorkOrderStatus.IN_PROGRESS -> {
                        Button(onClick = { onUpdateStatus(WorkOrderStatus.COMPLETED) }) {
                            Text("Mark Done")
                        }
                    }
                }
            }
        }
    }
}
