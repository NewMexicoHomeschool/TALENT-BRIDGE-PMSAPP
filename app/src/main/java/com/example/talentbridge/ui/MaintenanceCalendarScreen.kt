package com.example.talentbridge.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.talentbridge.DATA.LOCAL.PropertyEntity
import com.example.talentbridge.DATA.LOCAL.WorkOrderEntity
import com.example.talentbridge.DATA.LOCAL.WorkOrderStatus
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaintenanceCalendarScreen(
    scheduledOrders: List<WorkOrderEntity>,
    properties: List<PropertyEntity>,
    onScheduleWorkOrder: (WorkOrderEntity) -> Unit,
    onSelectWorkOrder: (WorkOrderEntity) -> Unit
) {
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var showBookDialog by remember { mutableStateOf(false) }

    val zoneId = remember { ZoneId.systemDefault() }

    // Group work orders by LocalDate for fast dot indicators and daily filtering
    val ordersByDate = remember(scheduledOrders) {
        scheduledOrders.filter { it.scheduledStartMillis != null }.groupBy { order ->
            Instant.ofEpochMilli(order.scheduledStartMillis!!).atZone(zoneId).toLocalDate()
        }
    }

    val selectedDayOrders = ordersByDate[selectedDate].orEmpty()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Maintenance Schedule", fontWeight = FontWeight.Bold) }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showBookDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = "Book Appointment") },
                text = { Text("Book Appt") }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Month Header Navigation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Month")
                }
                Text(
                    text = "${currentMonth.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${currentMonth.year}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Month")
                }
            }

            // 2. Day-of-Week Labels
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { day ->
                    Text(
                        text = day,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 3. Calendar Month Grid
            val firstDayOffset = currentMonth.atDay(1).dayOfWeek.value % 7
            val daysInMonth = currentMonth.lengthOfMonth()

            LazyVerticalGrid(
                columns = GridCells.Fixed(7),
                modifier = Modifier.height(250.dp),
                userScrollEnabled = false
            ) {
                items(firstDayOffset) { Spacer(modifier = Modifier.size(40.dp)) }

                items(daysInMonth) { index ->
                    val date = currentMonth.atDay(index + 1)
                    val isSelected = date == selectedDate
                    val hasAppointments = ordersByDate.containsKey(date)

                    Column(
                        modifier = Modifier
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surface
                            )
                            .clickable { selectedDate = date }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface
                        )
                        if (hasAppointments) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.tertiary
                                    )
                            )
                        } else {
                            Spacer(modifier = Modifier.height(5.dp))
                        }
                    }
                }
            }

            HorizontalDivider()

            // 4. Daily Appointments Agenda
            Text(
                text = "Appointments for $selectedDate (${selectedDayOrders.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            if (selectedDayOrders.isEmpty()) {
                Text(
                    text = "No maintenance scheduled for this day.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(selectedDayOrders, key = { it.id }) { order ->
                        AppointmentAgendaCard(
                            order = order,
                            onClick = { onSelectWorkOrder(order) }
                        )
                    }
                }
            }
        }

        if (showBookDialog && properties.isNotEmpty()) {
            BookAppointmentDialog(
                selectedDate = selectedDate,
                properties = properties,
                onDismiss = { showBookDialog = false },
                onSave = { newOrder ->
                    onScheduleWorkOrder(newOrder)
                    showBookDialog = false
                }
            )
        }
    }
}

@Composable
private fun AppointmentAgendaCard(
    order: WorkOrderEntity,
    onClick: () -> Unit
) {
    val timeFormatter = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    val startText = order.scheduledStartMillis?.let { timeFormatter.format(Date(it)) } ?: ""
    val endText = order.scheduledEndMillis?.let { timeFormatter.format(Date(it)) } ?: ""

    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "$startText - $endText",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = order.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Assigned to: ${order.assignedEmployeeName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AssistChip(
                onClick = onClick,
                label = { Text(order.status.name.replace("_", " ")) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookAppointmentDialog(
    selectedDate: LocalDate,
    properties: List<PropertyEntity>,
    onDismiss: () -> Unit,
    onSave: (WorkOrderEntity) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var employeeName by remember { mutableStateOf("") }
    var selectedProperty by remember { mutableStateOf(properties.first()) }
    var selectedHour by remember { mutableIntStateOf(9) } // Default 9:00 AM

    val timeSlots = listOf(8 to "8:00 AM", 10 to "10:00 AM", 13 to "1:00 PM", 15 to "3:00 PM")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Schedule Maintenance ($selectedDate)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Job Title *") },
                    placeholder = { Text("e.g., HVAC Filter & Inspection") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = employeeName,
                    onValueChange = { employeeName = it },
                    label = { Text("Assign Employee *") },
                    placeholder = { Text("e.g., Mike Ross") },
                    singleLine = true
                )
                Text("Select Time Window:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    timeSlots.forEach { (hour, label) ->
                        FilterChip(
                            selected = selectedHour == hour,
                            onClick = { selectedHour = hour },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Access Notes / Instructions") },
                    placeholder = { Text("e.g., Tenant approved entry, gate code #1234") }
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank() && employeeName.isNotBlank()) {
                    val zoneId = ZoneId.systemDefault()
                    val startMillis = selectedDate.atTime(selectedHour, 0).atZone(zoneId).toInstant().toEpochMilli()
                    val endMillis = startMillis + (2 * 60 * 60 * 1000) // 2-hour window

                    onSave(
                        WorkOrderEntity(
                            propertyId = selectedProperty.id,
                            assignedEmployeeId = employeeName.lowercase().replace(" ", "_"),
                            assignedEmployeeName = employeeName.trim(),
                            title = title.trim(),
                            description = description.trim(),
                            status = WorkOrderStatus.ASSIGNED,
                            scheduledStartMillis = startMillis,
                            scheduledEndMillis = endMillis
                        )
                    )
                }
            }) { Text("Book") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
