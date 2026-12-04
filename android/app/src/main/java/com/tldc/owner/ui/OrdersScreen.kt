package com.tldc.owner.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tldc.owner.data.Money
import com.tldc.owner.data.OrderEntity

private enum class OrderFilter(val label: String) {
    All("All"),
    Open("Open"),
    Due("Due today"),
    Unpaid("Unpaid"),
    Today("Booked today")
}

@Composable
fun OrdersScreen(
    data: UIData,
    online: Boolean,
    onOrder: (String) -> Unit,
    onNewOrder: () -> Unit,
    onRefresh: () -> Unit
) {
    val local = data.local
    var query by rememberSaveable { mutableStateOf("") }
    var filterName by rememberSaveable { mutableStateOf(OrderFilter.All.name) }
    val filter = runCatching { OrderFilter.valueOf(filterName) }.getOrDefault(OrderFilter.All)
    val today = Money.businessDateNow()
    val now = Money.istNow().toLocalDate()

    val orders = local.orders
        .asSequence()
        .filter { order ->
            when (filter) {
                OrderFilter.All -> true
                OrderFilter.Open -> order.status != "delivered" && order.status != "cancelled"
                OrderFilter.Due -> order.status != "delivered" && order.status != "cancelled" && Money.localDate(order.dueAt) == now
                OrderFilter.Unpaid -> order.status != "cancelled" && local.balance(order) > 0
                OrderFilter.Today -> Money.istDateKey(order.createdAt) == today
            }
        }
        .filter { order ->
            if (query.isBlank()) true
            else {
                val customer = local.customer(order.customerId)
                listOf(order.orderNumber, customer?.name.orEmpty(), customer?.phone.orEmpty())
                    .any { it.contains(query.trim(), ignoreCase = true) }
            }
        }
        .sortedByDescending { it.createdAt }
        .toList()

    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Orders", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "${orders.size} shown · ${local.orders.size} saved on this phone",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Brand.Muted
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Order number, customer or phone") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OrderFilter.entries.forEach { option ->
                    Pill(option.label, filter == option) { filterName = option.name }
                }
            }
        }
        item {
            Button(
                onClick = onNewOrder,
                enabled = online,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Brand.Persimmon)
            ) {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(6.dp))
                Text("New order")
            }
        }

        if (orders.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Default.ShoppingCart,
                    title = if (local.orders.isEmpty()) "No orders on this phone yet" else "No matching orders",
                    body = if (local.orders.isEmpty()) {
                        "Connect to the register and refresh. Bookings appear here once confirmed."
                    } else {
                        "Try a different filter or clear the search."
                    }
                )
            }
        } else {
            items(orders, key = { it.id }) { order ->
                OrderCard(order, data, onClick = { onOrder(order.id) })
            }
        }

        item { Spacer(Modifier.height(6.dp)) }
    }
}

@Composable
private fun OrderCard(order: OrderEntity, data: UIData, onClick: () -> Unit) {
    val customer = data.local.customer(order.customerId)
    val balance = data.local.balance(order)
    val itemCount = data.local.items(order.id).size
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.White),
        border = BorderStroke(1.dp, Brand.Line),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    order.orderNumber,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                StatusChip(order.status)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                customer?.name ?: "Customer not in the local cache",
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                listOfNotNull(
                    customer?.phone,
                    "$itemCount line${if (itemCount == 1) "" else "s"}",
                    order.dueAt?.let { "Due ${Money.formatDate(it)}" }
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = Brand.Muted
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text("Total", style = MaterialTheme.typography.labelMedium, color = Brand.Muted)
                    Text(Money.format(order.totalPaise), style = MaterialTheme.typography.titleMedium)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        if (order.status == "cancelled") "Cancelled" else "Balance",
                        style = MaterialTheme.typography.labelMedium,
                        color = Brand.Muted
                    )
                    Text(
                        Money.format(balance),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (balance > 0) Brand.Danger else Brand.Success
                    )
                }
            }
        }
    }
}
