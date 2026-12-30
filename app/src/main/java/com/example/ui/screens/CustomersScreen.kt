package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomerEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KeyValueRow
import com.example.ui.components.LabCard
import com.example.ui.components.SectionHeader

@Composable
fun CustomersScreen(
    customers: List<CustomerEntity>,
    onAddCustomer: (fullName: String, phone: String, email: String, notes: String) -> Unit,
    onDeleteCustomer: (CustomerEntity) -> Unit,
    onCreateJob: (
        customer: CustomerEntity?,
        customerNameFallback: String,
        deviceType: String,
        manufacturer: String,
        model: String,
        serialOrImei: String,
        intakeCondition: String,
        reportedFault: String,
        laborKes: Double,
        partsKes: Double,
        warrantyNotes: String
    ) -> Unit
) {
    var showAddCustomer by remember { mutableStateOf(false) }
    var intakeForCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var showWalkInIntake by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }

    val filtered = customers.filter {
        search.isBlank() ||
            it.fullName.contains(search, ignoreCase = true) ||
            it.phone.contains(search, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Customer Management",
                subtitle = "Local offline registry • Default currency: KES",
                trailing = {
                    Button(
                        onClick = { showAddCustomer = true },
                        modifier = Modifier.testTag("customers_add_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add")
                    }
                }
            )
        }

        item {
            OutlinedButton(
                onClick = { showWalkInIntake = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("customers_new_intake_button")
            ) {
                Icon(Icons.Outlined.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("New Device Repair Intake (Walk-in / Customer)")
            }
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search customer name or phone") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.People,
                    title = if (customers.isEmpty()) "No Customers Registered" else "No Matches Found",
                    description = "All customer records are stored strictly on-device in SQLite with no cloud account required."
                )
            }
        } else {
            items(filtered, key = { it.id }) { cust ->
                LabCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cust.fullName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                cust.phone,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { onDeleteCustomer(cust) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete customer", modifier = Modifier.size(18.dp))
                        }
                    }
                    if (cust.email.isNotBlank()) KeyValueRow("Email", cust.email)
                    if (cust.notes.isNotBlank()) KeyValueRow("Notes", cust.notes)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { intakeForCustomer = cust },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open Repair Job for ${cust.fullName.substringBefore(" ")}")
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showAddCustomer) {
        AddCustomerDialog(
            onDismiss = { showAddCustomer = false },
            onSave = { name, phone, email, notes ->
                onAddCustomer(name, phone, email, notes)
                showAddCustomer = false
            }
        )
    }

    val activeIntakeCustomer = intakeForCustomer
    if (showWalkInIntake || activeIntakeCustomer != null) {
        DeviceIntakeDialog(
            customer = activeIntakeCustomer,
            onDismiss = {
                showWalkInIntake = false
                intakeForCustomer = null
            },
            onCreate = { cust, fallback, type, mfg, model, serial, cond, fault, labor, parts, warranty ->
                onCreateJob(cust, fallback, type, mfg, model, serial, cond, fault, labor, parts, warranty)
                showWalkInIntake = false
                intakeForCustomer = null
            }
        )
    }
}

@Composable
private fun AddCustomerDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Register Customer") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, phone, email, notes) },
                enabled = name.isNotBlank() && phone.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun DeviceIntakeDialog(
    customer: CustomerEntity?,
    onDismiss: () -> Unit,
    onCreate: (CustomerEntity?, String, String, String, String, String, String, String, Double, Double, String) -> Unit
) {
    var customerName by remember { mutableStateOf(customer?.fullName.orEmpty()) }
    var deviceType by remember { mutableStateOf("ANDROID") }
    var manufacturer by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var serial by remember { mutableStateOf("") }
    var condition by remember { mutableStateOf("") }
    var fault by remember { mutableStateOf("") }
    var labor by remember { mutableStateOf("") }
    var parts by remember { mutableStateOf("") }
    var warranty by remember { mutableStateOf("30 days software service warranty") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Device Intake") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (customer == null) {
                    OutlinedTextField(
                        value = customerName,
                        onValueChange = { customerName = it },
                        label = { Text("Customer Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text("Customer: ${customer.fullName}", style = MaterialTheme.typography.titleSmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ANDROID", "WINDOWS").forEach { dt ->
                        FilterChip(
                            selected = deviceType == dt,
                            onClick = { deviceType = dt },
                            label = { Text(dt) }
                        )
                    }
                }
                OutlinedTextField(
                    value = manufacturer,
                    onValueChange = { manufacturer = it },
                    label = { Text("Manufacturer *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Exact Model *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = serial,
                    onValueChange = { serial = it },
                    label = { Text("Serial / IMEI (masked in reports)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = condition,
                    onValueChange = { condition = it },
                    label = { Text("Physical Condition at Intake") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = fault,
                    onValueChange = { fault = it },
                    label = { Text("Reported Fault *") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = labor,
                        onValueChange = { labor = it },
                        label = { Text("Labour (KES)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = parts,
                        onValueChange = { parts = it },
                        label = { Text("Parts (KES)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = warranty,
                    onValueChange = { warranty = it },
                    label = { Text("Warranty Notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        customer,
                        customerName,
                        deviceType,
                        manufacturer,
                        model,
                        serial,
                        condition,
                        fault,
                        labor.toDoubleOrNull() ?: 0.0,
                        parts.toDoubleOrNull() ?: 0.0,
                        warranty
                    )
                },
                enabled = manufacturer.isNotBlank() && model.isNotBlank() && fault.isNotBlank()
            ) {
                Text("Create Job")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
