package com.tldc.owner.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tldc.owner.data.CustomerEntity
import com.tldc.owner.data.Money
import com.tldc.owner.data.NewCustomerDraft
import com.tldc.owner.data.NewOrderDraft
import com.tldc.owner.data.NewOrderItemDraft
import com.tldc.owner.data.ServiceEntity
import java.time.LocalTime
import java.util.UUID

private data class LineDraft(
    val key: String = UUID.randomUUID().toString(),
    val serviceId: String,
    val quantity: String,
    val rate: String,
    val notes: String = ""
)

@Composable
fun NewOrderScreen(
    vm: OwnerViewModel,
    data: UIData,
    online: Boolean,
    existingCustomerId: String?,
    onBack: () -> Unit,
    onCreated: (String) -> Unit
) {
    val busy by vm.busy.collectAsStateWithLifecycle()
    val services = data.local.services.filter { it.active == 1 }
    val lines = remember { mutableStateListOf<LineDraft>() }

    var mode by remember { mutableStateOf("existing") }
    var selectedCustomerId by remember { mutableStateOf(existingCustomerId) }
    var customerQuery by remember { mutableStateOf("") }
    var serverCustomers by remember { mutableStateOf<List<CustomerEntity>>(emptyList()) }
    var newName by remember { mutableStateOf("") }
    var newPhone by remember { mutableStateOf("") }
    var newAddress by remember { mutableStateOf("") }
    var newCareNotes by remember { mutableStateOf("") }
    var source by remember { mutableStateOf("phone") }
    var priority by remember { mutableStateOf("normal") }
    var dueChoice by remember { mutableStateOf("tomorrow") }
    var notes by remember { mutableStateOf("") }
    var discountText by remember { mutableStateOf("") }
    var deliveryText by remember { mutableStateOf("") }
    var initialText by remember { mutableStateOf("") }
    var initialMethod by remember { mutableStateOf("cash") }
    var garmentOverride by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(services) {
        if (lines.isEmpty()) services.firstOrNull()?.let { first ->
            lines.add(
                LineDraft(
                    serviceId = first.id,
                    quantity = if (first.pricingUnit == "kg") "1" else "1",
                    rate = first.ratePaise?.let { Money.input(it) } ?: ""
                )
            )
        }
    }
    LaunchedEffect(Unit) {
        if (existingCustomerId != null) {
            mode = "existing"
            selectedCustomerId = existingCustomerId
        }
    }

    val selectedCustomer = data.local.customers.firstOrNull { it.id == selectedCustomerId }
    val subtotal = lines.sumOf { line -> lineAmount(line) ?: 0L }
    val discount = runCatching { Money.toPaise(discountText.ifBlank { "0" }) }.getOrDefault(0)
    val delivery = runCatching { Money.toPaise(deliveryText.ifBlank { "0" }) }.getOrDefault(0)
    val total = (subtotal - discount + delivery).coerceAtLeast(0)
    val autoGarments = lines.sumOf { line ->
        val service = services.firstOrNull { it.id == line.serviceId }
        if (service != null && service.pricingUnit != "kg") {
            (lineQuantityMilli(line) ?: 0L) / 1000L
        } else 0L
    }.toInt()
    val garmentCount = garmentOverride?.toIntOrNull() ?: autoGarments
    val dueAt = dueAt(dueChoice)

    val localMatches = (data.local.customers + serverCustomers)
        .distinctBy { it.id }
        .filter {
            customerQuery.isBlank() || it.name.contains(customerQuery.trim(), true) ||
                it.phone.contains(customerQuery.trim()) ||
                it.address.contains(customerQuery.trim(), true)
        }
        .take(6)

    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            Column(Modifier.weight(1f)) {
                Text("New order", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Server-confirmed booking · ${Money.format(total)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Brand.Muted
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionCard(title = "Customer") {
                    Column {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Pill("Existing", mode == "existing") { mode = "existing" }
                            Pill("New customer", mode == "new") {
                                mode = "new"
                                selectedCustomerId = null
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        if (mode == "existing") {
                            if (selectedCustomer != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(selectedCustomer.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            listOf(selectedCustomer.phone, selectedCustomer.address)
                                                .filter { it.isNotBlank() }.joinToString(" · "),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Brand.Muted
                                        )
                                    }
                                    TextButton(onClick = { selectedCustomerId = null }) { Text("Change") }
                                }
                            } else {
                                OutlinedTextField(
                                    value = customerQuery,
                                    onValueChange = { customerQuery = it },
                                    placeholder = { Text("Search name or phone") },
                                    leadingIcon = { Icon(Icons.Default.Search, null) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (customerQuery.length >= 2) {
                                    Row {
                                        TextButton(onClick = {
                                            vm.searchCustomers(customerQuery.trim()) { results ->
                                                serverCustomers = results
                                                if (results.isEmpty()) vm.notify("No customer matched on the server.")
                                            }
                                        }) { Text("Search full register") }
                                    }
                                }
                                localMatches.forEach { customer ->
                                    ClickRow(
                                        title = customer.name,
                                        subtitle = listOf(customer.phone, customer.address)
                                            .filter { it.isNotBlank() }.joinToString(" · "),
                                        trailing = "Select",
                                        trailingColor = Brand.Ocean
                                    ) {
                                        selectedCustomerId = customer.id
                                    }
                                }
                                if (data.local.customers.isEmpty() && localMatches.isEmpty()) {
                                    Text(
                                        "No saved customers yet. Switch to “New customer” to add one with this order.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Brand.Muted
                                    )
                                }
                            }
                        } else {
                            OutlinedTextField(
                                value = newName,
                                onValueChange = { newName = it },
                                label = { Text("Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = newPhone,
                                onValueChange = { newPhone = it },
                                label = { Text("Phone") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = newAddress,
                                onValueChange = { newAddress = it },
                                label = { Text("Address") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = newCareNotes,
                                onValueChange = { newCareNotes = it },
                                label = { Text("Care notes") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            item {
                SectionCard(
                    title = "Garments & services",
                    action = {
                        TextButton(
                            onClick = {
                                services.firstOrNull()?.let { first ->
                                    lines.add(
                                        LineDraft(
                                            serviceId = first.id,
                                            quantity = "1",
                                            rate = first.ratePaise?.let { Money.input(it) } ?: ""
                                        )
                                    )
                                }
                            },
                            enabled = lines.size < 40 && services.isNotEmpty()
                        ) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add line")
                        }
                    }
                ) {
                    Column {
                        if (services.isEmpty()) {
                            Text(
                                "The rate card has not synced yet. Connect and refresh to add service lines.",
                                color = Brand.Amber,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        lines.forEachIndexed { index, line ->
                            LineEditor(
                                line = line,
                                services = services,
                                onChange = { lines[index] = it },
                                onRemove = { if (lines.size > 1) lines.removeAt(index) }
                            )
                            if (index < lines.lastIndex) Spacer(Modifier.height(10.dp))
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Garment count", style = MaterialTheme.typography.labelMedium, color = Brand.Muted)
                                OutlinedTextField(
                                    value = garmentOverride ?: autoGarments.toString(),
                                    onValueChange = { garmentOverride = it.filter(Char::isDigit) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            TextButton(onClick = { garmentOverride = null }) { Text("Auto") }
                        }
                    }
                }
            }

            item {
                SectionCard(title = "Schedule & options") {
                    Column {
                        Text("Source", style = MaterialTheme.typography.labelMedium, color = Brand.Muted)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("phone" to "Phone", "walk_in" to "Walk-in", "whatsapp" to "WhatsApp", "website" to "Website").forEach { (key, label) ->
                                Pill(label, source == key) { source = key }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Priority", style = MaterialTheme.typography.labelMedium, color = Brand.Muted)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Pill("Normal", priority == "normal") { priority = "normal" }
                            Pill("Urgent", priority == "urgent") { priority = "urgent" }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Due date (6 pm, IST)", style = MaterialTheme.typography.labelMedium, color = Brand.Muted)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("today" to "Today", "tomorrow" to "Tomorrow", "2d" to "+2 days", "3d" to "+3 days").forEach { (key, label) ->
                                Pill(label, dueChoice == key) { dueChoice = key }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Due ${Money.formatDateTime(dueAt)}", style = MaterialTheme.typography.bodyMedium, color = Brand.Muted)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Order notes") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                SectionCard(title = "Bill") {
                    Column {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = discountText,
                                onValueChange = { discountText = it; error = null },
                                label = { Text("Discount ₹") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = deliveryText,
                                onValueChange = { deliveryText = it; error = null },
                                label = { Text("Delivery ₹") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = initialText,
                                onValueChange = { initialText = it; error = null },
                                label = { Text("Advance ₹") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Column(Modifier.weight(1f)) {
                                Text("Advance method", style = MaterialTheme.typography.labelMedium, color = Brand.Muted)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("cash" to "Cash", "upi" to "UPI", "other" to "Other").forEach { (key, label) ->
                                        Pill(label, initialMethod == key) { initialMethod = key }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        DividerLine()
                        Spacer(Modifier.height(8.dp))
                        KeyValueRow("Subtotal", Money.format(subtotal))
                        if (discount > 0) KeyValueRow("Discount", "− ${Money.format(discount)}", valueColor = Brand.Success)
                        if (delivery > 0) KeyValueRow("Delivery", Money.format(delivery))
                        KeyValueRow("Total", Money.format(total), strong = true)
                        val advance = runCatching { Money.toPaise(initialText.ifBlank { "0" }) }.getOrDefault(0)
                        KeyValueRow("Advance", Money.format(advance), valueColor = Brand.Success)
                        KeyValueRow("Balance after booking", Money.format((total - advance).coerceAtLeast(0)), strong = true)
                    }
                }
            }

            item {
                if (error != null) {
                    Text(error!!, color = Brand.Danger, style = MaterialTheme.typography.bodyMedium)
                }
                if (!online) {
                    Text(
                        "Offline — booking needs the TLDC server. Saved orders stay readable.",
                        color = Brand.Amber,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = {
                        val problem = validateForm(
                            mode = mode,
                            selectedCustomerId = selectedCustomerId,
                            newName = newName,
                            newPhone = newPhone,
                            lines = lines,
                            services = services,
                            discount = discount,
                            subtotal = subtotal,
                            total = total,
                            initial = runCatching { Money.toPaise(initialText.ifBlank { "0" }) }.getOrDefault(0),
                            discountText = discountText,
                            deliveryText = deliveryText,
                            initialText = initialText
                        )
                        if (problem != null) {
                            error = problem
                            return@Button
                        }
                        val draft = NewOrderDraft(
                            existingCustomerId = if (mode == "existing") selectedCustomerId else null,
                            newCustomer = if (mode == "new") NewCustomerDraft(
                                name = newName,
                                phone = newPhone,
                                address = newAddress,
                                careNotes = newCareNotes
                            ) else null,
                            items = lines.map { line ->
                                NewOrderItemDraft(
                                    serviceId = line.serviceId,
                                    quantity = line.quantity,
                                    rateRupees = line.rate,
                                    notes = line.notes
                                )
                            },
                            source = source,
                            status = "booked",
                            priority = priority,
                            dueAt = dueAt,
                            notes = notes,
                            garmentCount = garmentCount,
                            discountPaise = discount,
                            deliveryFeePaise = delivery,
                            initialPaymentPaise = runCatching { Money.toPaise(initialText.ifBlank { "0" }) }.getOrDefault(0),
                            initialMethod = initialMethod
                        )
                        vm.createOrder(draft) { result ->
                            result.onSuccess { id -> onCreated(id) }
                                .onFailure { error = vm.friendly(it) }
                        }
                    },
                    enabled = online && !busy && services.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Brand.Persimmon)
                ) {
                    if (busy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = androidx.compose.ui.graphics.Color.White
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Text(if (busy) "Booking…" else "Book order · ${Money.format(total)}")
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "The order is saved only after the server confirms it. If the connection drops, the same operation is retried safely.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Brand.Muted
                )
            }
        }
    }
}

@Composable
private fun LineEditor(
    line: LineDraft,
    services: List<ServiceEntity>,
    onChange: (LineDraft) -> Unit,
    onRemove: () -> Unit
) {
    val service = services.firstOrNull { it.id == line.serviceId }
    var expanded by remember { mutableStateOf(false) }
    val amount = lineAmount(line)
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Brand.Canvas),
        border = BorderStroke(1.dp, Brand.Line)
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { expanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            service?.name ?: "Choose service",
                            modifier = Modifier.weight(1f),
                            maxLines = 1
                        )
                        Icon(Icons.Default.KeyboardArrowDown, null)
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        services.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(option.name)
                                        Text(
                                            "${option.pricingUnit} · ${option.ratePaise?.let { Money.format(it) } ?: "set rate"}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Brand.Muted
                                        )
                                    }
                                },
                                onClick = {
                                    expanded = false
                                    onChange(
                                        line.copy(
                                            serviceId = option.id,
                                            rate = option.ratePaise?.let { Money.input(it) } ?: line.rate
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
                IconButton(onClick = onRemove) { Icon(Icons.Default.Close, contentDescription = "Remove line") }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = line.quantity,
                    onValueChange = { onChange(line.copy(quantity = it)) },
                    label = { Text("Qty (${service?.pricingUnit ?: "unit"})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = line.rate,
                    onValueChange = { onChange(line.copy(rate = it)) },
                    label = { Text("Rate ₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = line.notes,
                    onValueChange = { onChange(line.copy(notes = it)) },
                    label = { Text("Notes") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    amount?.let { Money.format(it) } ?: "—",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            if (service != null && service.version <= 0) {
                Text("Rate card version missing", color = Brand.Danger, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

private fun lineQuantityMilli(line: LineDraft): Long? =
    line.quantity.trim().toBigDecimalOrNull()?.let {
        runCatching {
            it.movePointRight(3).setScale(0, java.math.RoundingMode.UNNECESSARY).longValueExact()
        }.getOrNull()
    }

private fun lineAmount(line: LineDraft): Long? {
    val quantity = lineQuantityMilli(line) ?: return null
    val rate = runCatching { Money.toPaise(line.rate) }.getOrNull() ?: return null
    if (quantity <= 0) return null
    return runCatching { Money.lineTotal(quantity, rate) }.getOrNull()
}

private fun dueAt(choice: String): String {
    val days = when (choice) {
        "today" -> 0
        "tomorrow" -> 1
        "2d" -> 2
        else -> 3
    }
    return Money.utcFromIst(Money.istNow().toLocalDate().plusDays(days.toLong()), LocalTime.of(18, 0))
}

private fun validateForm(
    mode: String,
    selectedCustomerId: String?,
    newName: String,
    newPhone: String,
    lines: List<LineDraft>,
    services: List<ServiceEntity>,
    discount: Long,
    subtotal: Long,
    total: Long,
    initial: Long,
    discountText: String,
    deliveryText: String,
    initialText: String
): String? {
    if (mode == "existing" && selectedCustomerId == null) return "Choose a customer or switch to “New customer”."
    if (mode == "new") {
        if (newName.isBlank()) return "Enter the customer's name."
        if (runCatching { Money.normalizePhone(newPhone) }.isFailure) return "Enter a valid Indian phone number."
    }
    if (lines.isEmpty()) return "Add at least one service line."
    if (discountText.isNotBlank() && runCatching { Money.toPaise(discountText) }.isFailure) return "Check the discount amount."
    if (deliveryText.isNotBlank() && runCatching { Money.toPaise(deliveryText) }.isFailure) return "Check the delivery fee."
    if (initialText.isNotBlank() && runCatching { Money.toPaise(initialText) }.isFailure) return "Check the advance amount."
    lines.forEach { line ->
        val service = services.firstOrNull { it.id == line.serviceId } ?: return "Choose a service for every line."
        if (runCatching { Money.toMilli(line.quantity, service.pricingUnit) }.isFailure) {
            return "Check the quantity for ${service.name}."
        }
        if (runCatching { Money.toPaise(line.rate) }.isFailure) {
            return "Check the rate for ${service.name}."
        }
    }
    if (discount > subtotal) return "Discount cannot be more than the subtotal."
    if (initial > total) return "Advance cannot be more than the bill total."
    return null
}
