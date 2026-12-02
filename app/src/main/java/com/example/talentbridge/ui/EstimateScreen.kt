package com.example.talentbridge.ui

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.talentbridge.models.EstimateDocumentData
import com.example.talentbridge.models.EstimateLineItem
import com.example.talentbridge.models.EstimateTemplateType
import com.example.talentbridge.util.PdfTemplateGenerator
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EstimateScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val pdfGenerator = remember { PdfTemplateGenerator(context) }
    val currency = remember { NumberFormat.getCurrencyInstance(Locale.US) }

    var templateType by remember { mutableStateOf(EstimateTemplateType.FENCE_ESTIMATE) }
    var propertyId by remember { mutableStateOf("101") }
    var clientName by remember { mutableStateOf("Jane Doe") }
    var street by remember { mutableStateOf("123 Maple St") }
    var cityStateZip by remember { mutableStateOf("Colorado Springs, CO 80918") }
    var phone by remember { mutableStateOf("(719) 555-0199") }
    var email by remember { mutableStateOf("jane.doe@example.com") }
    var jobName by remember { mutableStateOf("6ft Cedar Privacy Fence") }
    var descriptionOfWork by remember { mutableStateOf("Tear down old fence and install 150ft of pressure-treated cedar privacy fence with metal posts.") }

    val lineItems = remember {
        mutableStateListOf(
            EstimateLineItem("Material", "Cedar pickets & posts", 150.0, 18.50),
            EstimateLineItem("Equipment Rentals", "Post hole auger rental", 1.0, 120.00),
            EstimateLineItem("Installation", "Labor & assembly", 16.0, 45.00)
        )
    }

    var showAddLineItemDialog by remember { mutableStateOf(false) }

    // Signature state requested by user
    var techSignature by remember { mutableStateOf<Bitmap?>(null) }
    var clientSignature by remember { mutableStateOf<Bitmap?>(null) }
    var activeSignerPrompt by remember { mutableStateOf<String?>(null) }

    val grandTotal = lineItems.sumOf { it.total }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Estimate & Invoice Generator", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    val docData = EstimateDocumentData(
                        templateType = templateType,
                        propertyId = propertyId,
                        clientName = clientName,
                        street = street,
                        cityStateZip = cityStateZip,
                        phone = phone,
                        email = email,
                        jobName = jobName,
                        descriptionOfWork = descriptionOfWork,
                        lineItems = lineItems,
                        technicianSignaturePath = null,
                        clientSignaturePath = null
                    )
                    val pdfFile = pdfGenerator.generateEstimatePdf(docData, techSignature, clientSignature)
                    pdfGenerator.sharePdf(pdfFile, "$jobName Estimate")
                },
                icon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null) },
                text = { Text("Generate & Share PDF") }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Template Type Selector
            item {
                Text("Estimate Template", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = templateType == EstimateTemplateType.FENCE_ESTIMATE,
                        onClick = { templateType = EstimateTemplateType.FENCE_ESTIMATE },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) { Text("Fence Estimate") }
                    SegmentedButton(
                        selected = templateType == EstimateTemplateType.PROJECT_ESTIMATE,
                        onClick = { templateType = EstimateTemplateType.PROJECT_ESTIMATE },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) { Text("Project Estimate") }
                }
            }

            // Client Info
            item {
                Text("Client & Property Info", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = clientName,
                        onValueChange = { clientName = it },
                        label = { Text("Client Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = street,
                        onValueChange = { street = it },
                        label = { Text("Street Address") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = cityStateZip,
                        onValueChange = { cityStateZip = it },
                        label = { Text("City, State, Zip") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Phone") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                }
            }

            // Job Info
            item {
                Text("Job Scope", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = jobName,
                        onValueChange = { jobName = it },
                        label = { Text("Job Title") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = descriptionOfWork,
                        onValueChange = { descriptionOfWork = it },
                        label = { Text("Description of Work") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Itemized Line Items Header & Add Button
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Itemized Breakdown", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { showAddLineItemDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Item")
                    }
                }
            }

            items(lineItems) { item ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "[${item.section}] ${item.description}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(text = "${item.quantityOrHours} x ${currency.format(item.unitPriceOrRate)}", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = currency.format(item.total), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            IconButton(onClick = { lineItems.remove(item) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Grand Total:", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(currency.format(grandTotal), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }

            // Digital Signatures Section
            item {
                Text("Digital Signatures", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { activeSignerPrompt = "Technician Signature" },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (techSignature != null) "Tech Signed ✓" else "Sign (Technician)")
                    }
                    OutlinedButton(
                        onClick = { activeSignerPrompt = "Client Signature" },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (clientSignature != null) "Client Signed ✓" else "Sign (Client)")
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }

        // Signature Pad Dialog
        activeSignerPrompt?.let { promptTitle ->
            SignaturePadDialog(
                signerTitle = promptTitle,
                onDismiss = { activeSignerPrompt = null },
                onSignatureSaved = { bitmap ->
                    if (promptTitle.contains("Technician")) {
                        techSignature = bitmap
                    } else {
                        clientSignature = bitmap
                    }
                    activeSignerPrompt = null
                }
            )
        }

        // Add Line Item Dialog
        if (showAddLineItemDialog) {
            AddLineItemDialog(
                onDismiss = { showAddLineItemDialog = false },
                onAdd = { newItem ->
                    lineItems.add(newItem)
                    showAddLineItemDialog = false
                }
            )
        }
    }
}

@Composable
fun AddLineItemDialog(
    onDismiss: () -> Unit,
    onAdd: (EstimateLineItem) -> Unit
) {
    var section by remember { mutableStateOf("Material") }
    var description by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("1") }
    var rateText by remember { mutableStateOf("") }

    val sections = listOf("Material", "Equipment Rentals", "Installation", "Misc")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Estimate Line Item") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Section:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    sections.take(2).forEach { sec ->
                        OutlinedButton(
                            onClick = { section = sec },
                            enabled = section != sec
                        ) { Text(sec, style = MaterialTheme.typography.labelSmall) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    sections.drop(2).forEach { sec ->
                        OutlinedButton(
                            onClick = { section = sec },
                            enabled = section != sec
                        ) { Text(sec, style = MaterialTheme.typography.labelSmall) }
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Item Description *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    label = { Text("Quantity / Hours *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it },
                    label = { Text("Unit Price / Rate ($) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qty = qtyText.toDoubleOrNull() ?: 1.0
                    val rate = rateText.toDoubleOrNull() ?: 0.0
                    if (description.isNotBlank() && rate > 0) {
                        onAdd(EstimateLineItem(section, description.trim(), qty, rate))
                    }
                }
            ) { Text("Add") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
