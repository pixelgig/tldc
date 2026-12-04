package com.tldc.owner.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
@Entity(tableName = "customers", indices = [Index(value = ["phone"], unique = true)])
data class CustomerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    @SerialName("alternate_phone") @ColumnInfo(name = "alternate_phone") val alternatePhone: String = "",
    val address: String = "",
    val landmark: String = "",
    @SerialName("care_notes") @ColumnInfo(name = "care_notes") val careNotes: String = "",
    @SerialName("created_at") @ColumnInfo(name = "created_at") val createdAt: String,
    @SerialName("updated_at") @ColumnInfo(name = "updated_at") val updatedAt: String,
    val version: Int
)

@Serializable
@Entity(tableName = "services")
data class ServiceEntity(
    @PrimaryKey val id: String,
    val name: String,
    @SerialName("name_hi") @ColumnInfo(name = "name_hi") val nameHi: String = "",
    val category: String,
    @SerialName("garment_type") @ColumnInfo(name = "garment_type") val garmentType: String = "",
    @SerialName("pricing_unit") @ColumnInfo(name = "pricing_unit") val pricingUnit: String,
    @SerialName("rate_paise") @ColumnInfo(name = "rate_paise") val ratePaise: Long? = null,
    @SerialName("turnaround_hours") @ColumnInfo(name = "turnaround_hours") val turnaroundHours: Int = 0,
    val description: String = "",
    val active: Int = 1,
    @SerialName("public_visible") @ColumnInfo(name = "public_visible") val publicVisible: Int = 0,
    @SerialName("sort_order") @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
    val version: Int
)

@Serializable
@Entity(tableName = "orders", indices = [Index("created_at"), Index("status"), Index("customer_id")])
data class OrderEntity(
    @PrimaryKey val id: String,
    @SerialName("order_number") @ColumnInfo(name = "order_number") val orderNumber: String,
    @SerialName("customer_id") @ColumnInfo(name = "customer_id") val customerId: String,
    val source: String,
    val status: String,
    @SerialName("pickup_address") @ColumnInfo(name = "pickup_address") val pickupAddress: String = "",
    @SerialName("pickup_at") @ColumnInfo(name = "pickup_at") val pickupAt: String? = null,
    @SerialName("due_at") @ColumnInfo(name = "due_at") val dueAt: String? = null,
    @SerialName("delivered_at") @ColumnInfo(name = "delivered_at") val deliveredAt: String? = null,
    @SerialName("subtotal_paise") @ColumnInfo(name = "subtotal_paise") val subtotalPaise: Long,
    @SerialName("discount_paise") @ColumnInfo(name = "discount_paise") val discountPaise: Long,
    @SerialName("delivery_fee_paise") @ColumnInfo(name = "delivery_fee_paise") val deliveryFeePaise: Long,
    @SerialName("total_paise") @ColumnInfo(name = "total_paise") val totalPaise: Long,
    @SerialName("garment_count") @ColumnInfo(name = "garment_count") val garmentCount: Int,
    val notes: String = "",
    val priority: String = "normal",
    val version: Int,
    @SerialName("created_at") @ColumnInfo(name = "created_at") val createdAt: String,
    @SerialName("updated_at") @ColumnInfo(name = "updated_at") val updatedAt: String
)

@Serializable
@Entity(tableName = "order_items", indices = [Index("order_id"), Index("service_id")])
data class OrderItemEntity(
    @PrimaryKey val id: String,
    @SerialName("order_id") @ColumnInfo(name = "order_id") val orderId: String,
    @SerialName("service_id") @ColumnInfo(name = "service_id") val serviceId: String,
    @SerialName("service_name") @ColumnInfo(name = "service_name") val serviceName: String,
    @SerialName("service_name_hi") @ColumnInfo(name = "service_name_hi") val serviceNameHi: String = "",
    @SerialName("pricing_unit") @ColumnInfo(name = "pricing_unit") val pricingUnit: String,
    @SerialName("quantity_milli") @ColumnInfo(name = "quantity_milli") val quantityMilli: Long,
    @SerialName("rate_paise") @ColumnInfo(name = "rate_paise") val ratePaise: Long,
    @SerialName("line_total_paise") @ColumnInfo(name = "line_total_paise") val lineTotalPaise: Long,
    val notes: String = ""
)

@Serializable
@Entity(tableName = "payments", indices = [Index("order_id"), Index("paid_at")])
data class PaymentEntity(
    @PrimaryKey val id: String,
    @SerialName("order_id") @ColumnInfo(name = "order_id") val orderId: String,
    @SerialName("amount_paise") @ColumnInfo(name = "amount_paise") val amountPaise: Long,
    val method: String,
    val reference: String = "",
    @SerialName("paid_at") @ColumnInfo(name = "paid_at") val paidAt: String,
    @SerialName("reversal_of") @ColumnInfo(name = "reversal_of") val reversalOf: String? = null
)

@Serializable
@Entity(tableName = "status_history", indices = [Index("order_id")])
data class StatusHistoryEntity(
    @PrimaryKey val id: String,
    @SerialName("order_id") @ColumnInfo(name = "order_id") val orderId: String,
    @SerialName("previous_status") @ColumnInfo(name = "previous_status") val previousStatus: String? = null,
    val status: String,
    val timestamp: String
)

@Serializable
@Entity(tableName = "shop_settings")
data class ShopSettingsEntity(
    @PrimaryKey val id: String = "shop",
    val name: String,
    val phone: String,
    val address: String = "",
    val hours: String = "",
    val version: Int
)

@Entity(tableName = "sync_meta")
data class SyncMetaEntity(
    @PrimaryKey val key: String,
    val value: String
)

@Entity(tableName = "pending_operations")
data class PendingOperationEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "operation_json") val operationJson: String,
    @ColumnInfo(name = "created_at") val createdAt: Long
)

@Serializable
data class LoginRequest(val username: String, val password: String)

@Serializable
data class MobileLoginResponse(
    val token: String,
    @SerialName("expires_at") val expiresAt: Long,
    val username: String,
    val revision: Long,
    val authenticated: Boolean = true
)

@Serializable
data class SessionResponse(
    val authenticated: Boolean = true,
    @SerialName("schema_version") val schemaVersion: Int = 1,
    val revision: Long,
    @SerialName("change_seq") val changeSeq: Long = 0,
    @SerialName("business_date") val businessDate: String,
    @SerialName("today_start") val todayStart: String,
    @SerialName("today_end") val todayEnd: String,
    @SerialName("server_time") val serverTime: String,
    @SerialName("today_booked_paise") val todayBookedPaise: Long = 0,
    @SerialName("today_received_paise") val todayReceivedPaise: Long = 0,
    @SerialName("outstanding_paise") val outstandingPaise: Long = 0
)

@Serializable
data class BootstrapResponse(
    val revision: Long,
    @SerialName("change_seq") val changeSeq: Long = 0,
    @SerialName("schema_version") val schemaVersion: Int = 1,
    @SerialName("business_date") val businessDate: String,
    @SerialName("today_start") val todayStart: String,
    @SerialName("today_end") val todayEnd: String,
    @SerialName("server_time") val serverTime: String,
    @SerialName("today_booked_paise") val todayBookedPaise: Long = 0,
    @SerialName("today_received_paise") val todayReceivedPaise: Long = 0,
    @SerialName("outstanding_paise") val outstandingPaise: Long = 0,
    val services: List<ServiceEntity> = emptyList(),
    @SerialName("shop_settings") val shopSettings: List<ShopSettingsEntity> = emptyList(),
    val customers: List<CustomerEntity> = emptyList(),
    val orders: List<OrderEntity> = emptyList(),
    @SerialName("order_items") val orderItems: List<OrderItemEntity> = emptyList(),
    val payments: List<PaymentEntity> = emptyList(),
    @SerialName("status_history") val statusHistory: List<StatusHistoryEntity> = emptyList()
)

@Serializable
data class ChangeItem(
    val seq: Long,
    val revision: Long,
    val table: String,
    val action: String,
    val row: JsonObject
)

@Serializable
data class ChangesResponse(
    val revision: Long,
    @SerialName("change_seq") val changeSeq: Long,
    val changes: List<ChangeItem> = emptyList(),
    @SerialName("has_more") val hasMore: Boolean = false,
    @SerialName("reset_required") val resetRequired: Boolean = false
)

@Serializable
data class PageResponse(
    val table: String,
    val rows: List<JsonObject> = emptyList(),
    @SerialName("next_after") val nextAfter: String? = null,
    @SerialName("has_more") val hasMore: Boolean = false
)

@Serializable
data class CustomerHistoryResponse(
    val customer: CustomerEntity,
    val orders: List<OrderEntity> = emptyList(),
    @SerialName("order_items") val orderItems: List<OrderItemEntity> = emptyList(),
    val payments: List<PaymentEntity> = emptyList(),
    @SerialName("status_history") val statusHistory: List<StatusHistoryEntity> = emptyList()
)

@Serializable
data class OrderResponse(
    val order: OrderEntity,
    val customer: CustomerEntity? = null,
    @SerialName("order_items") val orderItems: List<OrderItemEntity> = emptyList(),
    val payments: List<PaymentEntity> = emptyList(),
    @SerialName("status_history") val statusHistory: List<StatusHistoryEntity> = emptyList()
)

val STAGES = listOf("booked", "picked_up", "in_process", "ready", "delivered")

@Serializable
data class CustomersResponse(val customers: List<CustomerEntity> = emptyList())

@Serializable
data class MutationAck(val revision: Long, val replayed: Boolean = false)

@Serializable
data class ApiErrorResponse(val error: String = "", val message: String = "")

@Serializable
data class Operation(
    val id: String,
    val type: String,
    val payload: JsonObject,
    @SerialName("base_revision") val baseRevision: Long,
    val at: String
)

data class LocalState(
    val customers: List<CustomerEntity> = emptyList(),
    val services: List<ServiceEntity> = emptyList(),
    val orders: List<OrderEntity> = emptyList(),
    val orderItems: List<OrderItemEntity> = emptyList(),
    val payments: List<PaymentEntity> = emptyList(),
    val statusHistory: List<StatusHistoryEntity> = emptyList(),
    val shop: ShopSettingsEntity? = null
) {
    fun customer(id: String) = customers.firstOrNull { it.id == id }
    fun order(id: String) = orders.firstOrNull { it.id == id }
    fun items(orderId: String) = orderItems.filter { it.orderId == orderId }
    fun payments(orderId: String) = payments.filter { it.orderId == orderId }
    fun paid(orderId: String): Long = payments(orderId).sumOf { it.amountPaise }
    fun balance(order: OrderEntity): Long = if (order.status == "cancelled") 0 else order.totalPaise - paid(order.id)
    fun history(orderId: String) = statusHistory.filter { it.orderId == orderId }.sortedByDescending { it.timestamp }
    fun servicesFor(language: String) = services.filter { it.active == 1 }.sortedBy { it.sortOrder }
}

data class SyncMeta(
    val revision: Long = 0,
    val changeSeq: Long = 0,
    val businessDate: String = "",
    val todayStart: String = "",
    val todayEnd: String = "",
    val lastConfirmedAt: Long = 0,
    val username: String = "",
    val todayBookedPaise: Long = 0,
    val todayReceivedPaise: Long = 0,
    val outstandingPaise: Long = 0
)
