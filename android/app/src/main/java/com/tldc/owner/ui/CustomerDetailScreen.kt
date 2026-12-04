package com.tldc.owner.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tldc.owner.data.Money

@Composable
fun CustomerDetailScreen(
    vm: OwnerViewModel,
    data: UIData,
    customerId: String,
    online: Boolean,
    onBack: () -> Unit,
    onOrder: (String) -> Unit,
    onNewOrder: () -> Unit
) {
    val context = LocalContext.current
    val customer = data.local.customers.firstOrNull { it.id == customerId }
    val orders = data.local.orders.filter { it.customerId == customerId }.sortedByDescending { it.createdAt }
    val billed = orders.filter { it.status != "cancelled" }.sumOf { it.totalPaise }
    val paid = orders.sumOf { data.local.paid(it.id) }
    val outstanding = orders.sumOf { data.local.balance(it) }

    LaunchedEffect(customerId) { vm.loadCustomer(customerId) }

    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            Text(customer?.name ?: "Customer", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            IconButton(onClick = { vm.loadCustomer(customerId) }) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh customer")
            }
        }

        if (customer == null) {
            EmptyState(
                icon = Icons.Default.Person,
                title = "Customer not saved on this phone",
                body = "Open once with a connection to load this customer and their order history."
            )
            return@Column
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionCard {
                    Column {
                        Text(customer.name, style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(customer.phone, style = MaterialTheme.typography.bodyLarge, color = Brand.Muted)
                        if (customer.alternatePhone.isNotBlank()) {
                            Text(customer.alternatePhone, style = MaterialTheme.typography.bodyMedium, color = Brand.Muted)
                        }
                        if (customer.address.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(customer.address, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (customer.landmark.isNotBlank()) {
                            Text(customer.landmark, style = MaterialTheme.typography.bodyMedium, color = Brand.Muted)
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${customer.phone}")))
                                    }.onFailure { vm.notify("No dialer app available on this device.") }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Call, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Call")
                            }
                            OutlinedButton(
                                onClick = {
                                    val number = customer.phone.removePrefix("+")
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$number"))
                                    runCatching {
                                        context.startActivity(intent)
                                    }.onFailure { vm.notify("No app available to open WhatsApp link.") }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("WhatsApp")
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = onNewOrder,
                            enabled = online,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Brand.Persimmon)
                        ) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New order for ${customer.name.substringBefore(' ')}")
                        }
                        if (customer.careNotes.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text("Care notes", style = MaterialTheme.typography.labelMedium, color = Brand.Muted)
                            Text(customer.careNotes, style = MaterialTheme.typography.bodyMedium, color = Brand.Amber)
                        }
                    }
                }
            }

            item {
                SectionCard(title = "Lifetime") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        LabeledValue("Orders", orders.size.toString())
                        LabeledValue("Billed", Money.format(billed))
                        LabeledValue("Paid", Money.format(paid))
                        LabeledValue("Due", Money.format(outstanding), if (outstanding > 0) Brand.Danger else Brand.Success)
                    }
                }
            }

            if (orders.isNotEmpty()) {
                item { Text("Order history", style = MaterialTheme.typography.titleMedium) }
                items(orders, key = { it.id }) { order ->
                    SectionCard(modifier = Modifier.padding(0.dp)) {
                        ClickRow(
                            title = "${order.orderNumber} · ${statusLabel(order.status)}",
                            subtitle = "${Money.formatDateTime(order.createdAt)} · ${data.local.items(order.id).size} lines",
                            trailing = Money.format(data.local.balance(order)),
                            trailingColor = if (data.local.balance(order) > 0) Brand.Danger else Brand.Success
                        ) { onOrder(order.id) }
                    }
                }
            } else {
                item {
                    EmptyState(
                        icon = Icons.Default.Person,
                        title = "No orders yet",
                        body = "Start a booking for this customer."
                    )
                }
            }
        }
    }
}
