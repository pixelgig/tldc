package com.tldc.owner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tldc.owner.data.Money
import com.tldc.owner.data.OrderEntity
import java.time.LocalDate

@Composable
fun DashboardScreen(
    vm: OwnerViewModel,
    data: UIData,
    online: Boolean,
    onNewOrder: () -> Unit,
    onOrder: (String) -> Unit,
    onCustomers: () -> Unit
) {
    val local = data.local
    val meta = data.meta
    val today = Money.businessDateNow()
    val confirmedToday = meta.lastConfirmedAt > 0 && meta.businessDate == today
    val open = local.orders.filter { it.status != "delivered" && it.status != "cancelled" }
    val todayDate = runCatching { LocalDate.parse(today) }.getOrNull()
    val dueToday = if (todayDate == null) 0 else open.count { Money.localDate(it.dueAt) == todayDate }
    val ready = open.count { it.status == "ready" }
    val shopName = local.shop?.name ?: "The Loyal Dryclean"
    val username = meta.username.ifBlank { "owner" }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    greeting(),
                    style = MaterialTheme.typography.labelLarge,
                    color = Brand.Muted
                )
                Text(shopName, style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Owner register · ${username} · ${Money.formatBusinessDate(today)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Brand.Muted
                )
            }
        }

        item { SyncStrip(meta = meta, online = online, onRefresh = { vm.refresh() }) }

        data.pending?.let { pending ->
            item {
                androidx.compose.material3.Card(
                    colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = Brand.AmberSoft),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(
                            "Waiting for server confirmation",
                            style = MaterialTheme.typography.titleMedium,
                            color = Brand.Amber
                        )
                        Text(
                            "The last change is kept on this phone. Retrying reuses the same operation ID, so it cannot book or charge twice.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Brand.Amber
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { vm.retryPending() }) { Text("Retry now") }
                            TextButton(onClick = { vm.discardPending() }) { Text("Discard") }
                        }
                        pending.let {
                            Text(
                                "Saved ${Money.formatDateTime(java.time.Instant.ofEpochMilli(it.createdAt).toString())}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Brand.Amber
                            )
                        }
                    }
                }
            }
        }

        item {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    KpiCard(
                        label = "Booked today",
                        value = if (confirmedToday) Money.format(meta.todayBookedPaise) else "—",
                        caption = if (confirmedToday) "Orders booked today (IST)" else "Connect to confirm",
                        container = Brand.Ocean,
                        content = androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        label = "Received today",
                        value = if (confirmedToday) Money.format(meta.todayReceivedPaise) else "—",
                        caption = if (confirmedToday) "Includes older orders" else "Connect to confirm",
                        container = Brand.Linen,
                        content = Brand.Ink,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(12.dp))
                KpiCard(
                    label = "Outstanding",
                    value = if (confirmedToday) Money.format(meta.outstandingPaise) else "—",
                    caption = "Unpaid balance across open orders",
                    container = Brand.PersimmonSoft,
                    content = Brand.Danger,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onNewOrder,
                    enabled = online,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Brand.Persimmon)
                ) {
                    Icon(Icons.Default.Add, null)
                    Spacer(Modifier.width(6.dp))
                    Text("New order")
                }
                OutlinedButton(
                    onClick = onCustomers,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Search, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Find customer")
                }
            }
        }

        item {
            SectionCard(title = "Today at a glance") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    LabeledValue("Open orders", open.size.toString())
                    LabeledValue("Due today", dueToday.toString())
                    LabeledValue("Ready", ready.toString())
                }
            }
        }

        item {
            SectionCard(
                title = "Orders needing attention",
                action = {
                    if (open.isNotEmpty()) {
                        TextButton(onClick = { onOrder(open.first().id) }) { Text("Open latest") }
                    }
                }
            ) {
                if (open.isEmpty()) {
                    EmptyState(
                        icon = Icons.Default.ShoppingCart,
                        title = "No open orders",
                        body = "New bills appear here as soon as the server confirms them."
                    )
                } else {
                    Column {
                        attentionOrders(open).forEach { order ->
                            val customer = local.customer(order.customerId)
                            val balance = local.balance(order)
                            ClickRow(
                                title = order.orderNumber,
                                subtitle = listOfNotNull(
                                    customer?.name,
                                    statusLabel(order.status),
                                    order.dueAt?.let { "Due ${Money.formatDate(it)}" }
                                ).joinToString(" · "),
                                trailing = Money.format(balance),
                                trailingColor = if (balance > 0) Brand.Danger else Brand.Success,
                                onClick = { onOrder(order.id) }
                            )
                            DividerLine()
                        }
                    }
                }
            }
        }

        if (!online) {
            item {
                SectionCard {
                    InfoRow(
                        icon = Icons.Default.Info,
                        title = "Saved records are read-only",
                        body = "You are offline. Orders, balances and payments below are the last confirmed copies. Booking and payments resume when the server is reachable.",
                        tint = Brand.Amber
                    )
                }
            }
        }

        item {
            SectionCard(title = "Quick look") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onCustomers,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Person, null, modifier = Modifier.width(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Customers")
                    }
                    Text(
                        "All figures are confirmed by the TLDC server for ${Money.formatBusinessDate(today)}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Brand.Muted
                    )
                }
            }
        }

        item {
            Text(
                if (online) "Live figures refresh quietly. Unchanged data is not re-downloaded."
                else "Last confirmed ${Money.formatDateTime(meta.lastConfirmedAt.takeIf { it > 0 }?.let { java.time.Instant.ofEpochMilli(it).toString() })}",
                style = MaterialTheme.typography.bodyMedium,
                color = Brand.Muted,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
    }
}

private fun attentionOrders(orders: List<OrderEntity>): List<OrderEntity> =
    orders.sortedWith(
        compareBy<OrderEntity> { it.dueAt == null }
            .thenBy { it.dueAt ?: it.createdAt }
    ).take(6)

private fun greeting(): String {
    val hour = Money.istNow().hour
    return when (hour) {
        in 4..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }
}
