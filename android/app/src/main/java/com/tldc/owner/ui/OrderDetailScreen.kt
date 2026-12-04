package com.tldc.owner.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.tldc.owner.data.LocalState
import com.tldc.owner.data.Money
import com.tldc.owner.data.OrderEntity
import com.tldc.owner.data.OrderUpdateDraft
import com.tldc.owner.data.PaymentEntity
import com.tldc.owner.data.STAGES
import java.time.LocalDate
import java.time.LocalTime

private const val STAGE_BOOKED = "booked"

@Composable
fun OrderDetailScreen(
    vm: OwnerViewModel,
    data: UIData,
    orderId: String,
    online: Boolean,
    onBack: () -> Unit,
    onCustomer: (String) -> Unit
) {
    val local = data.local
    val order = local.order(orderId)
    val shop = local.shop
    val context = LocalContext.current
    var showPayment by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    var showCancel by remember { mutableStateOf(false) }
    var reversing by remember { mutableStateOf<PaymentEntity?>(null) }

    LaunchedEffect(orderId) { vm.loadOrder(orderId) }

    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            Text(
                order?.orderNumber ?: "Order",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            if (order != null) {
                IconButton(onClick = {
                    runCatching {
                        shareReceipt(context, order, local, shop?.name, shop?.phone)
                    }.onFailure { vm.notify("No app available to share receipt.") }
                }) {
                    Icon(Icons.Default.Share, contentDescription = "Share receipt")
                }
                IconButton(onClick = { vm.loadOrder(order.id) }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh order")
                }
            }
        }

        if (order == null) {
            EmptyState(
                icon = Icons.Default.Info,
                title = "Order not on this phone",
                body = "Connect to the register to load this order. Saved orders remain readable offline."
            )
            return@Column
        }

        val customer = local.customer(order.customerId)
        val paid = local.paid(order.id)
        val balance = local.balance(order)
        val items = local.items(order.id)
        val payments = local.payments(order.id).sortedByDescending { it.paidAt }
        val history = local.history(order.id)
        val next = nextStage(order)
        val closed = order.status == "delivered" || order.status == "cancelled"
        val canReverse = online && order.status != "cancelled"

        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Brand.Ocean),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusChip(order.status)
                            Spacer(Modifier.weight(1f))
                            Text(
                                Money.format(order.totalPaise),
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        StageTrack(order.status)
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                when {
                                    order.status == "cancelled" -> "Cancelled — balance cleared"
                                    balance <= 0 -> "Fully paid"
                                    else -> "${Money.format(balance)} still due"
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (balance > 0 && order.status != "cancelled") Color(0xFFFFD9CF) else Color.White
                            )
                            Spacer(Modifier.weight(1f))
                            if (next != null && !closed) {
                                Button(
                                    onClick = {
                                        vm.advanceStatus(order.id, order.version, next) { ok ->
                                            if (ok) vm.notify("Order marked ${statusLabel(next).lowercase()}")
                                        }
                                    },
                                    enabled = online,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Brand.Persimmon,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(Icons.Default.Check, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Mark ${statusLabel(next)}")
                                }
                            }
                        }
                        if (!online) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Offline — this is the last confirmed copy. Changes are disabled.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }
                }
            }

            item {
                SectionCard(
                    title = "Customer",
                    action = {
                        if (customer != null) {
                            TextButton(onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${customer.phone}")))
                                }.onFailure { vm.notify("No dialer app available on this device.") }
                            }) {
                                Icon(Icons.Default.Call, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Call")
                            }
                        }
                    }
                ) {
                    if (customer == null) {
                        Text(
                            "Customer details are not in the saved cache. Open online to load them.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Brand.Muted
                        )
                    } else {
                        Column {
                            ClickRow(
                                title = customer.name,
                                subtitle = listOf(customer.phone, customer.address).filter { it.isNotBlank() }.joinToString(" · "),
                                trailing = "History",
                                trailingColor = Brand.Ocean
                            ) { onCustomer(customer.id) }
                            if (customer.careNotes.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Care notes: ${customer.careNotes}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Brand.Amber
                                )
                            }
                            if (order.pickupAddress.isNotBlank() && order.pickupAddress != customer.address) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Pickup: ${order.pickupAddress}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Brand.Muted
                                )
                            }
                        }
                    }
                }
            }

            item {
                SectionCard(
                    title = "Garments",
                    action = {
                        if (!closed) {
                            TextButton(onClick = { showEdit = true }, enabled = online) {
                                Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Details")
                            }
                        }
                    }
                ) {
                    Column {
                        if (items.isEmpty()) {
                            Text("No service lines saved for this order.", color = Brand.Muted)
                        }
                        items.forEach { item ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                                Column(Modifier.weight(1f)) {
                                    Text(item.serviceName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${Money.quantityText(item.quantityMilli)} ${item.pricingUnit} × ${Money.format(item.ratePaise)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Brand.Muted
                                    )
                                    if (item.notes.isNotBlank()) {
                                        Text(item.notes, style = MaterialTheme.typography.bodyMedium, color = Brand.Muted)
                                    }
                                }
                                Text(Money.format(item.lineTotalPaise), style = MaterialTheme.typography.titleMedium)
                            }
                            DividerLine()
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            LabeledValue("Garments", order.garmentCount.toString())
                            LabeledValue("Priority", if (order.priority == "urgent") "Urgent" else "Normal")
                            LabeledValue("Due", Money.formatDate(order.dueAt))
                        }
                    }
                }
            }

            item {
                SectionCard(title = "Bill") {
                    Column {
                        KeyValueRow("Subtotal", Money.format(order.subtotalPaise))
                        if (order.discountPaise > 0) KeyValueRow("Discount", "− ${Money.format(order.discountPaise)}", valueColor = Brand.Success)
                        if (order.deliveryFeePaise > 0) KeyValueRow("Delivery", Money.format(order.deliveryFeePaise))
                        DividerLine()
                        KeyValueRow("Total", Money.format(order.totalPaise), strong = true)
                        KeyValueRow("Paid", Money.format(paid), valueColor = Brand.Success)
                        KeyValueRow(
                            "Balance",
                            if (order.status == "cancelled") "—" else Money.format(balance),
                            strong = true,
                            valueColor = if (balance > 0) Brand.Danger else Brand.Success
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { showPayment = true },
                                enabled = online && balance > 0 && order.status != "cancelled",
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Brand.Persimmon),
                                modifier = Modifier.weight(1f)
                            ) { Text("Add payment") }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        shareTag(context, order, local)
                                    }.onFailure { vm.notify("No app available to share garment tag.") }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Share, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Share tag")
                            }
                        }
                    }
                }
            }

            item {
                SectionCard(title = "Payments") {
                    if (payments.isEmpty()) {
                        Text("No payments recorded yet.", style = MaterialTheme.typography.bodyMedium, color = Brand.Muted)
                    } else {
                        Column {
                            payments.forEach { payment ->
                                PaymentRow(
                                    payment = payment,
                                    canReverse = canReverse && payment.amountPaise > 0 &&
                                        payments.none { it.reversalOf == payment.id },
                                    onReverse = { reversing = payment }
                                )
                                DividerLine()
                            }
                        }
                    }
                }
            }

            if (history.isNotEmpty()) {
                item {
                    SectionCard(title = "Status history") {
                        Column {
                            history.forEach { entry ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                    Box(
                                        Modifier
                                            .padding(top = 6.dp)
                                            .size(7.dp)
                                            .background(Brand.Persimmon, RoundedCornerShape(50))
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            statusLabel(entry.status),
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            Money.formatDateTime(entry.timestamp),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Brand.Muted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (order.notes.isNotBlank()) {
                item {
                    SectionCard(title = "Notes") {
                        Text(order.notes, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }

            if (!closed) {
                item {
                    SectionCard(title = "Close order") {
                        Column {
                            Text(
                                if (paid == 0L) {
                                    "Cancelling clears the balance and keeps an audit trail. This cannot be undone."
                                } else {
                                    "Reverse every payment before cancelling. ${Money.format(paid)} is still recorded on this order."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Brand.Muted
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { showCancel = true },
                                enabled = online && paid == 0L,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Cancel order")
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    "Order ${order.orderNumber} · created ${Money.formatDateTime(order.createdAt)} · version ${order.version}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Brand.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (order != null) {
        val balance = local.balance(order)
        if (showPayment) {
            PaymentDialog(
                balance = balance,
                onDismiss = { showPayment = false },
                onConfirm = { paise, method, reference ->
                    showPayment = false
                    vm.addPayment(order.id, order.version, paise, method, reference) { ok ->
                        if (ok) vm.notify("Payment confirmed by the server")
                    }
                }
            )
        }

        if (showEdit) {
            EditOrderDialog(
                order = order,
                onDismiss = { showEdit = false },
                onConfirm = { draft ->
                    showEdit = false
                    vm.updateOrder(order.id, order.version, draft) { ok ->
                        if (ok) vm.notify("Order details updated")
                    }
                }
            )
        }

        if (showCancel) {
            AlertDialog(
                onDismissRequest = { showCancel = false },
                title = { Text("Cancel this order?") },
                text = {
                    Text("The order stays in the register as cancelled and its balance is cleared. This cannot be undone.")
                },
                confirmButton = {
                    TextButton(onClick = {
                        showCancel = false
                        vm.advanceStatus(order.id, order.version, "cancelled") { ok ->
                            if (ok) vm.notify("Order cancelled")
                        }
                    }) { Text("Cancel order", color = Brand.Danger) }
                },
                dismissButton = { TextButton(onClick = { showCancel = false }) { Text("Keep order") } }
            )
        }

        reversing?.let { payment ->
            ReverseDialog(
                payment = payment,
                onDismiss = { reversing = null },
                onConfirm = { reason ->
                    reversing = null
                    vm.reversePayment(order.id, order.version, payment.id, reason) { ok ->
                        if (ok) vm.notify("Payment reversed")
                    }
                }
            )
        }
    }
}

private fun nextStage(order: OrderEntity): String? {
    val index = STAGES.indexOf(order.status)
    if (index < 0 || index >= STAGES.size - 1) return null
    return STAGES[index + 1]
}

@Composable
private fun StageTrack(status: String) {
    val current = STAGES.indexOf(status)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        STAGES.forEachIndexed { index, stage ->
            val reached = current >= index
            Box(
                Modifier
                    .size(22.dp)
                    .background(
                        if (reached) Brand.Persimmon else Color.White.copy(alpha = 0.16f),
                        RoundedCornerShape(50)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "${index + 1}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (reached) Color.White else Color.White.copy(alpha = 0.6f)
                )
            }
            if (index < STAGES.lastIndex) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(2.dp)
                        .background(
                            if (current > index) Brand.Persimmon else Color.White.copy(alpha = 0.16f)
                        )
                )
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        if (status == "cancelled") "Cancelled" else "Step ${(current + 1).coerceAtLeast(1)} of ${STAGES.size} · ${statusLabel(status)}",
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White.copy(alpha = 0.78f)
    )
}

@Composable
private fun PaymentRow(payment: PaymentEntity, canReverse: Boolean, onReverse: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                when (payment.method) {
                    "cash" -> "Cash"
                    "upi" -> "UPI"
                    else -> "Other"
                } + if (payment.reversalOf != null) " · reversal" else "",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                Money.formatDateTime(payment.paidAt) + if (payment.reference.isNotBlank()) " · ${payment.reference}" else "",
                style = MaterialTheme.typography.bodyMedium,
                color = Brand.Muted
            )
        }
        Text(
            Money.format(payment.amountPaise),
            style = MaterialTheme.typography.titleMedium,
            color = if (payment.amountPaise < 0) Brand.Danger else Brand.Success
        )
        if (canReverse) {
            TextButton(onClick = onReverse) { Text("Reverse", style = MaterialTheme.typography.labelMedium) }
        }
    }
}

@Composable
private fun PaymentDialog(balance: Long, onDismiss: () -> Unit, onConfirm: (Long, String, String) -> Unit) {
    var amount by remember { mutableStateOf(Money.input(balance)) }
    var method by remember { mutableStateOf("cash") }
    var reference by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(20.dp)) {
                Text("Record payment", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Balance ${Money.format(balance)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Brand.Muted
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it; error = null },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("cash" to "Cash", "upi" to "UPI", "other" to "Other").forEach { (key, label) ->
                        Pill(label, method == key) { method = key }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = reference,
                    onValueChange = { reference = it },
                    label = { Text("Reference (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(error!!, color = Brand.Danger, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Back") }
                    Button(
                        onClick = {
                            val paise = runCatching { Money.toPaise(amount) }.getOrNull()
                            if (paise == null || paise <= 0) {
                                error = "Enter a valid amount."
                            } else if (paise > balance) {
                                error = "Payment cannot exceed the balance."
                            } else {
                                onConfirm(paise, method, reference)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Brand.Persimmon)
                    ) { Text("Confirm") }
                }
            }
        }
    }
}

@Composable
private fun ReverseDialog(payment: PaymentEntity, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var reason by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(20.dp)) {
                Text("Reverse payment", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "${Money.format(payment.amountPaise)} from ${Money.formatDateTime(payment.paidAt)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Brand.Muted
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "A reversal keeps both entries in the audit trail. The reason is required.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Brand.Muted
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it; error = null },
                    label = { Text("Reason") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(error!!, color = Brand.Danger, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Back") }
                    Button(
                        onClick = {
                            if (reason.isBlank()) error = "Enter the reversal reason."
                            else onConfirm(reason)
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Brand.Danger)
                    ) { Text("Reverse") }
                }
            }
        }
    }
}

@Composable
private fun EditOrderDialog(order: OrderEntity, onDismiss: () -> Unit, onConfirm: (OrderUpdateDraft) -> Unit) {
    var pickupAddress by remember { mutableStateOf(order.pickupAddress) }
    var notes by remember { mutableStateOf(order.notes) }
    var garmentCount by remember { mutableStateOf(order.garmentCount.toString()) }
    var priority by remember { mutableStateOf(order.priority) }
    var dueChoice by remember { mutableStateOf("keep") }
    var error by remember { mutableStateOf<String?>(null) }

    val dueAt = remember(order.dueAt, dueChoice) {
        when (dueChoice) {
            "today" -> Money.utcFromIst(Money.istNow().toLocalDate(), LocalTime.of(18, 0))
            "tomorrow" -> Money.utcFromIst(Money.istNow().toLocalDate().plusDays(1), LocalTime.of(18, 0))
            "2d" -> Money.utcFromIst(Money.istNow().toLocalDate().plusDays(2), LocalTime.of(18, 0))
            "3d" -> Money.utcFromIst(Money.istNow().toLocalDate().plusDays(3), LocalTime.of(18, 0))
            "clear" -> null
            else -> order.dueAt
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(
                Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text("Edit order", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = pickupAddress,
                    onValueChange = { pickupAddress = it },
                    label = { Text("Pickup address") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = garmentCount,
                    onValueChange = { garmentCount = it.filter(Char::isDigit) },
                    label = { Text("Garment count") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Text("Priority", style = MaterialTheme.typography.labelMedium, color = Brand.Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("Normal", priority == "normal") { priority = "normal" }
                    Pill("Urgent", priority == "urgent") { priority = "urgent" }
                }
                Spacer(Modifier.height(10.dp))
                Text("Due date", style = MaterialTheme.typography.labelMedium, color = Brand.Muted)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "keep" to "Keep",
                        "today" to "Today 6pm",
                        "tomorrow" to "Tomorrow",
                        "2d" to "+2 days",
                        "3d" to "+3 days",
                        "clear" to "Clear"
                    ).forEach { (key, label) ->
                        Pill(label, dueChoice == key) { dueChoice = key }
                    }
                }
                if (dueAt != null && dueChoice != "keep") {
                    Spacer(Modifier.height(6.dp))
                    Text("New due: ${Money.formatDateTime(dueAt)}", style = MaterialTheme.typography.bodyMedium, color = Brand.Muted)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(error!!, color = Brand.Danger, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Back") }
                    Button(
                        onClick = {
                            val count = garmentCount.toIntOrNull()
                            if (count == null || count < 0) error = "Enter a valid garment count."
                            else onConfirm(
                                OrderUpdateDraft(
                                    pickupAddress = pickupAddress,
                                    pickupAt = order.pickupAt,
                                    dueAt = dueAt,
                                    garmentCount = count,
                                    priority = priority,
                                    notes = notes
                                )
                            )
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Brand.Persimmon)
                    ) { Text("Save") }
                }
            }
        }
    }
}

private fun shareReceipt(
    context: android.content.Context,
    order: OrderEntity,
    local: LocalState,
    shopName: String?,
    shopPhone: String?
) {
    val customer = local.customer(order.customerId)
    val items = local.items(order.id)
    val paid = local.paid(order.id)
    val balance = local.balance(order)
    val text = buildString {
        appendLine(shopName ?: "The Loyal Dryclean")
        if (!shopPhone.isNullOrBlank()) appendLine(shopPhone)
        appendLine("Receipt ${order.orderNumber}")
        appendLine("Date: ${Money.formatDateTime(order.createdAt)}")
        customer?.let { appendLine("Customer: ${it.name} · ${it.phone}") }
        appendLine()
        items.forEach { item ->
            appendLine("${item.serviceName}  ${Money.quantityText(item.quantityMilli)} ${item.pricingUnit} × ${Money.format(item.ratePaise)} = ${Money.format(item.lineTotalPaise)}")
        }
        appendLine()
        appendLine("Subtotal: ${Money.format(order.subtotalPaise)}")
        if (order.discountPaise > 0) appendLine("Discount: -${Money.format(order.discountPaise)}")
        if (order.deliveryFeePaise > 0) appendLine("Delivery: ${Money.format(order.deliveryFeePaise)}")
        appendLine("Total: ${Money.format(order.totalPaise)}")
        appendLine("Paid: ${Money.format(paid)}")
        appendLine(if (order.status == "cancelled") "Status: cancelled" else "Balance: ${Money.format(balance)}")
        order.dueAt?.let { appendLine("Due: ${Money.formatDateTime(it)}") }
        appendLine()
        append("Thank you — The Loyal Dryclean")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Receipt ${order.orderNumber}")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Share receipt"))
}

private fun shareTag(context: android.content.Context, order: OrderEntity, local: LocalState) {
    val customer = local.customer(order.customerId)
    val items = local.items(order.id)
    val text = buildString {
        appendLine("TLDC TAG · ${order.orderNumber}")
        customer?.let { appendLine("${it.name} · ${it.phone}") }
        items.forEach { item ->
            appendLine("${item.serviceName} × ${Money.quantityText(item.quantityMilli)} ${item.pricingUnit}")
        }
        order.dueAt?.let { appendLine("Due ${Money.formatDateTime(it)}") }
        appendLine()
        append("The Loyal Dryclean")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Tag ${order.orderNumber}")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Share garment tag"))
}
