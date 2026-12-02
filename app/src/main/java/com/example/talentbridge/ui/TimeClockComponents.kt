package com.example.talentbridge.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.talentbridge.DATA.LOCAL.PropertyEntity
import com.example.talentbridge.DATA.LOCAL.TimeLogEntity
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TimeClockCard(
    activeShift: TimeLogEntity?,
    properties: List<PropertyEntity>,
    onClockIn: (employeeName: String, propertyId: Long?) -> Unit,
    onClockOut: (TimeLogEntity, String) -> Unit
) {
    var employeeName by remember { mutableStateOf("Mike Ross") }
    var selectedPropertyId by remember { mutableStateOf<Long?>(properties.firstOrNull()?.id) }
    var shiftNotes by remember { mutableStateOf("") }
    var elapsedMillis by remember { mutableLongStateOf(0L) }

    // Live 1-second ticker when an active shift is running
    LaunchedEffect(activeShift) {
        if (activeShift != null) {
            while (true) {
                elapsedMillis = System.currentTimeMillis() - activeShift.clockInMillis
                delay(1000L)
            }
        } else {
            elapsedMillis = 0L
        }
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (activeShift != null) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Timer, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (activeShift != null) "On the Clock" else "Employee Time Clock",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (activeShift != null) {
                    Text(
                        text = formatDuration(elapsedMillis),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (activeShift == null) {
                // Clock-In Form
                OutlinedTextField(
                    value = employeeName,
                    onValueChange = { employeeName = it },
                    label = { Text("Employee Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (properties.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        properties.take(3).forEach { prop ->
                            FilterChip(
                                selected = selectedPropertyId == prop.id,
                                onClick = {
                                    selectedPropertyId = if (selectedPropertyId == prop.id) null else prop.id
                                },
                                label = { Text(prop.name, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        if (employeeName.isNotBlank()) {
                            onClockIn(employeeName, selectedPropertyId)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Clock In")
                }
            } else {
                // Active Shift Controls
                val startTime = remember(activeShift.clockInMillis) {
                    SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(activeShift.clockInMillis))
                }
                Text(
                    text = "${activeShift.employeeName} • Started at $startTime",
                    style = MaterialTheme.typography.bodyMedium
                )

                OutlinedTextField(
                    value = shiftNotes,
                    onValueChange = { shiftNotes = it },
                    label = { Text("Work Summary / Shift Notes") },
                    placeholder = { Text("e.g., Repaired Unit 2B plumbing") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        onClockOut(activeShift, shiftNotes)
                        shiftNotes = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Clock Out & Log Hours")
                }
            }
        }
    }
}

@Composable
fun TimeLogRow(log: TimeLogEntity) {
    val dateFormatter = remember { SimpleDateFormat("MMM dd • h:mm a", Locale.getDefault()) }
    val currency = remember { NumberFormat.getCurrencyInstance(Locale.US) }
    val hours = log.getDurationHours()
    val cost = hours * log.hourlyRate

    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = log.employeeName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = dateFormatter.format(Date(log.clockInMillis)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (log.notes.isNotBlank()) {
                    Text(
                        text = log.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = String.format(Locale.US, "%.2f hrs", hours),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = currency.format(cost),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

private fun formatDuration(millis: Long): String {
    val totalSeconds = millis / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}
