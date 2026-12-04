package com.tldc.owner.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tldc.owner.data.CustomerEntity
import com.tldc.owner.data.Money

@Composable
fun CustomersScreen(
    vm: OwnerViewModel,
    data: UIData,
    online: Boolean,
    onCustomer: (String) -> Unit,
    onNewOrder: () -> Unit,
    onRefresh: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var serverResults by remember { mutableStateOf<List<CustomerEntity>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    val local = data.local

    val customers = (local.customers + serverResults)
        .distinctBy { it.id }
        .filter {
            query.isBlank() || it.name.contains(query.trim(), true) ||
                it.phone.contains(query.trim()) ||
                it.address.contains(query.trim(), true)
        }
        .sortedBy { it.name.lowercase() }

    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item {
            Column {
                Text("Customers", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "${local.customers.size} saved on this phone · full lookup online",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Brand.Muted
                )
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it; serverResults = emptyList() },
                placeholder = { Text("Name, phone or address") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        if (query.trim().length < 2) {
                            vm.notify("Type at least two characters to search the register.")
                        } else {
                            searching = true
                            vm.searchCustomers(query.trim()) { results ->
                                serverResults = results
                                searching = false
                                if (results.isEmpty()) vm.notify("No customer matched that search.")
                            }
                        }
                    },
                    enabled = !searching,
                    modifier = Modifier.weight(1f)
                ) { Text(if (searching) "Searching…" else "Search full register") }
                Button(
                    onClick = onNewOrder,
                    enabled = online,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Brand.Persimmon)
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New order")
                }
            }
        }
        item {
            TextButton(onClick = onRefresh) { Text("Refresh saved records") }
        }

        if (customers.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Default.Person,
                    title = if (query.isBlank()) "No customers saved yet" else "No match on this phone",
                    body = if (query.isBlank()) {
                        "Create an order to add a customer, or search the full register online."
                    } else {
                        "Tap “Search full register” to look up this name or phone on the server."
                    }
                )
            }
        } else {
            items(customers, key = { it.id }) { customer ->
                CustomerCard(customer, data, onClick = { onCustomer(customer.id) })
            }
        }
        item { Spacer(Modifier.height(4.dp)) }
    }
}

@Composable
private fun CustomerCard(customer: CustomerEntity, data: UIData, onClick: () -> Unit) {
    val orders = data.local.orders.filter { it.customerId == customer.id }
    val open = orders.count { it.status != "delivered" && it.status != "cancelled" }
    val due = orders.filter { it.status != "cancelled" }.sumOf { data.local.balance(it) }
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.White),
        border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Line),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(42.dp)
                    .background(Brand.Mist, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    customer.name.trim().take(1).uppercase().ifBlank { "?" },
                    style = MaterialTheme.typography.titleMedium,
                    color = Brand.Ocean,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(customer.name, style = MaterialTheme.typography.titleMedium)
                Text(customer.phone, style = MaterialTheme.typography.bodyMedium, color = Brand.Muted)
                if (customer.address.isNotBlank()) {
                    Text(
                        customer.address,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Brand.Muted,
                        maxLines = 1
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "$open open",
                    style = MaterialTheme.typography.labelMedium,
                    color = Brand.Muted
                )
                if (due > 0) {
                    Text(Money.format(due), style = MaterialTheme.typography.titleMedium, color = Brand.Danger)
                } else {
                    Text("Settled", style = MaterialTheme.typography.labelMedium, color = Brand.Success)
                }
            }
        }
    }
}
