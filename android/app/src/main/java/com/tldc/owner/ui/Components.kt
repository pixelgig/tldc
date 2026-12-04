package com.tldc.owner.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tldc.owner.data.Money
import com.tldc.owner.data.SyncMeta

fun statusLabel(status: String): String = when (status) {
    "booked" -> "Booked"
    "picked_up" -> "Picked up"
    "in_process" -> "In process"
    "ready" -> "Ready"
    "delivered" -> "Delivered"
    "cancelled" -> "Cancelled"
    else -> status.replace('_', ' ').replaceFirstChar { it.uppercase() }
}

@Composable
fun StatusChip(status: String, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        "booked" -> Brand.Mist to Brand.Ocean
        "picked_up" -> Brand.Linen to Brand.Muted
        "in_process" -> Brand.AmberSoft to Brand.Amber
        "ready" -> Brand.SuccessSoft to Brand.Success
        "delivered" -> Color(0xFFE8E8E4) to Brand.Muted
        "cancelled" -> Brand.PersimmonSoft to Brand.Danger
        else -> Brand.Linen to Brand.Muted
    }
    Surface(color = bg, contentColor = fg, shape = RoundedCornerShape(50), modifier = modifier) {
        Text(
            statusLabel(status),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun KpiCard(
    label: String,
    value: String,
    caption: String,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = container)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                label.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = content.copy(alpha = 0.78f)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                value,
                style = MaterialTheme.typography.headlineMedium,
                color = content
            )
            Spacer(Modifier.height(4.dp))
            Text(
                caption,
                style = MaterialTheme.typography.bodyMedium,
                color = content.copy(alpha = 0.78f)
            )
        }
    }
}

@Composable
fun SectionCard(
    title: String? = null,
    action: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Brand.Line)
    ) {
        Column(Modifier.padding(16.dp)) {
            if (title != null || action != null) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (title != null) {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                    } else Spacer(Modifier.width(0.dp))
                    action?.invoke()
                }
                Spacer(Modifier.height(10.dp))
            }
            content()
        }
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, body: String, action: (@Composable () -> Unit)? = null) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = Brand.Muted, modifier = Modifier.size(36.dp))
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = Brand.Muted)
        if (action != null) {
            Spacer(Modifier.height(12.dp))
            action()
        }
    }
}

@Composable
fun KeyValueRow(label: String, value: String, strong: Boolean = false, valueColor: Color = Brand.Ink) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Brand.Muted)
        Spacer(Modifier.width(16.dp))
        Text(
            value,
            style = if (strong) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            color = valueColor,
            fontWeight = if (strong) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun SyncStrip(meta: SyncMeta, online: Boolean, onRefresh: () -> Unit) {
    val sameDay = meta.businessDate == Money.businessDateNow()
    val bg = if (online) Brand.Mist else Brand.AmberSoft
    val fg = if (online) Brand.Ocean else Brand.Amber
    Surface(color = bg, contentColor = fg, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(8.dp)
                    .background(if (online) Brand.Success else Brand.Amber, RoundedCornerShape(50))
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (online) "Live register" else "Offline — read only",
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    when {
                        !sameDay -> "Today's figures need a connection"
                        meta.lastConfirmedAt > 0 -> "Confirmed ${Money.formatDateTime(java.time.Instant.ofEpochMilli(meta.lastConfirmedAt).toString())}"
                        else -> "Waiting for the first sync"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = fg.copy(alpha = 0.8f)
                )
            }
            TextButton(onClick = onRefresh) { Text("Refresh", color = fg) }
        }
    }
}

@Composable
fun InfoRow(icon: ImageVector, title: String, body: String, tint: Color = Brand.Muted) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = Brand.Muted)
        }
    }
}

@Composable
fun ClickRow(
    title: String,
    subtitle: String,
    trailing: String? = null,
    trailingColor: Color = Brand.Ink,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Brand.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            Text(trailing, style = MaterialTheme.typography.titleMedium, color = trailingColor)
        }
    }
}

@Composable
fun DividerLine() {
    Spacer(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Brand.Line)
    )
}

@Composable
fun Pill(text: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) Brand.Ocean else Color.White,
        contentColor = if (selected) Color.White else Brand.Muted,
        border = if (selected) null else BorderStroke(1.dp, Brand.Line),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
fun LabeledValue(label: String, value: String, valueColor: Color = Brand.Ink) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Brand.Muted)
        Text(value, style = MaterialTheme.typography.bodyLarge, color = valueColor, fontWeight = FontWeight.Medium)
    }
}
