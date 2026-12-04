package com.tldc.owner.data

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import java.io.IOException
import java.util.UUID

sealed interface SessionState {
    data object Loading : SessionState
    data object SignedOut : SessionState
    data class SignedIn(val username: String, val expired: Boolean = false) : SessionState
}

data class RepoState(
    val session: SessionState = SessionState.Loading,
    val local: LocalState = LocalState(),
    val meta: SyncMeta = SyncMeta(),
    val pending: PendingOperationEntity? = null,
    val syncing: Boolean = false
)

data class NewOrderItemDraft(
    val serviceId: String,
    val quantity: String,
    val rateRupees: String,
    val notes: String = ""
)

data class NewCustomerDraft(
    val name: String,
    val phone: String,
    val address: String = "",
    val careNotes: String = ""
)

data class NewOrderDraft(
    val existingCustomerId: String?,
    val newCustomer: NewCustomerDraft?,
    val items: List<NewOrderItemDraft>,
    val source: String = "phone",
    val status: String = "booked",
    val priority: String = "normal",
    val dueAt: String?,
    val pickupAt: String? = null,
    val pickupAddress: String = "",
    val notes: String = "",
    val garmentCount: Int,
    val discountPaise: Long = 0,
    val deliveryFeePaise: Long = 0,
    val initialPaymentPaise: Long = 0,
    val initialMethod: String = "cash"
)

data class OrderUpdateDraft(
    val pickupAddress: String,
    val pickupAt: String?,
    val dueAt: String?,
    val garmentCount: Int,
    val priority: String,
    val notes: String
)

class OwnerRepository(
    private val context: Context,
    private val db: OwnerDatabase,
    private val api: ApiClient,
    private val sessionStore: SessionStore
) {
    private val dao = db.dao()
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false; encodeDefaults = true }
    private val _session = MutableStateFlow<SessionState>(SessionState.Loading)
    val session: StateFlow<SessionState> = _session.asStateFlow()
    private val mutex = Mutex()
    private val base: String get() = ServerConfig.baseUrl(context)

    private data class Core(
        val customers: List<CustomerEntity>,
        val services: List<ServiceEntity>,
        val orders: List<OrderEntity>,
        val items: List<OrderItemEntity>,
        val payments: List<PaymentEntity>
    )

    val local: Flow<LocalState> = run {
        val core = combine(dao.customersFlow(), dao.servicesFlow(), dao.ordersFlow(), dao.orderItemsFlow(), dao.paymentsFlow()) {
                customers, services, orders, items, payments -> Core(customers, services, orders, items, payments)
        }
        combine(core, dao.statusHistoryFlow(), dao.shopFlow()) { c, history, shops ->
            LocalState(
                customers = c.customers,
                services = c.services,
                orders = c.orders,
                orderItems = c.items,
                payments = c.payments,
                statusHistory = history,
                shop = shops.firstOrNull()
            )
        }
    }
    val meta: Flow<SyncMeta> = dao.metaFlow().map { rows ->
        val map = rows.associate { it.key to it.value }
        SyncMeta(
            revision = map["revision"]?.toLongOrNull() ?: 0,
            changeSeq = map["change_seq"]?.toLongOrNull() ?: 0,
            businessDate = map["business_date"].orEmpty(),
            todayStart = map["today_start"].orEmpty(),
            todayEnd = map["today_end"].orEmpty(),
            lastConfirmedAt = map["last_confirmed_at"]?.toLongOrNull() ?: 0,
            username = map["username"].orEmpty(),
            todayBookedPaise = map["today_booked_paise"]?.toLongOrNull() ?: 0,
            todayReceivedPaise = map["today_received_paise"]?.toLongOrNull() ?: 0,
            outstandingPaise = map["outstanding_paise"]?.toLongOrNull() ?: 0
        )
    }
    val pending: Flow<PendingOperationEntity?> = dao.pendingFlow().map { rows -> rows.firstOrNull() }

    suspend fun start() {
        _session.value = if (sessionStore.token() != null) {
            SessionState.SignedIn(sessionStore.username(), expired = sessionStore.expiresAt() * 1000L < System.currentTimeMillis())
        } else {
            SessionState.SignedOut
        }
    }

    suspend fun login(username: String, password: String): Result<Unit> = runCatching {
        val result = api.login(base, username.trim().lowercase(), password)
        val previous = currentMeta().username
        sessionStore.save(result.token, result.expiresAt, result.username)
        if (previous.isNotEmpty() && previous != result.username) clearLocal()
        db.withTransaction { dao.putMeta(SyncMetaEntity("username", result.username)) }
        _session.value = SessionState.SignedIn(result.username)
        runCatching {
            mutex.withLock { refreshLocked(forceBootstrap = true, allowPending = false) }
        }
        Unit
    }.onFailure { error ->
        if (error is NotAuthenticatedException) _session.value = SessionState.SignedOut
    }

    suspend fun logout() = mutex.withLock {
        val token = sessionStore.token()
        if (token != null) api.logout(base, token)
        sessionStore.clear()
        clearLocal()
        _session.value = SessionState.SignedOut
    }

    suspend fun refresh(): Result<Unit> = runCatching {
        mutex.withLock { refreshLocked(forceBootstrap = false, allowPending = true) }
    }.onFailure { error ->
        if (error is NotAuthenticatedException) {
            sessionStore.clear()
            _session.value = SessionState.SignedOut
        }
    }

    private suspend fun refreshLocked(forceBootstrap: Boolean, allowPending: Boolean) {
        val token = sessionStore.token() ?: throw NotAuthenticatedException()
        var meta = currentMeta()
        var deferredConflict: ApiException? = null
        if (allowPending && dao.firstPending() != null) {
            try {
                retryPendingLocked(token)
            } catch (e: ApiException) {
                if (e.status == 409) deferredConflict = e else throw e
            }
            meta = currentMeta()
        }
        var needBootstrap = forceBootstrap || meta.revision == 0L
        var guard = 0
        while (guard++ < 50) {
            val session = api.session(base, token)
            val dateChanged = meta.businessDate.isNotEmpty() && meta.businessDate != session.businessDate
            if (needBootstrap || dateChanged) {
                applyBootstrap(api.bootstrap(base, token))
                meta = currentMeta()
                needBootstrap = false
                continue
            }
            if (session.revision == meta.revision && session.changeSeq == meta.changeSeq) {
                saveMeta(
                    meta.copy(
                        changeSeq = session.changeSeq,
                        businessDate = session.businessDate,
                        todayStart = session.todayStart,
                        todayEnd = session.todayEnd,
                        lastConfirmedAt = System.currentTimeMillis(),
                        todayBookedPaise = session.todayBookedPaise,
                        todayReceivedPaise = session.todayReceivedPaise,
                        outstandingPaise = session.outstandingPaise
                    )
                )
                if (deferredConflict != null) throw deferredConflict
                return
            }
            if (session.revision < meta.revision || session.changeSeq < meta.changeSeq) {
                needBootstrap = true
                continue
            }
            val change = api.changes(base, token, meta.revision, meta.changeSeq)
            if (change.resetRequired) {
                needBootstrap = true
                continue
            }
            if (change.changes.isEmpty() && !change.hasMore) {
                // The revision moved but the journal has no matching rows (for example a
                // migration seeded only part of the history). A bounded bootstrap repairs it.
                needBootstrap = true
                continue
            }
            applyChanges(change.changes)
            meta = meta.copy(revision = change.revision, changeSeq = change.changeSeq)
            saveMeta(meta)
        }
        applyBootstrap(api.bootstrap(base, token))
        if (deferredConflict != null) throw deferredConflict
    }

    private suspend fun retryPendingLocked(token: String) {
        val pending = dao.firstPending() ?: return
        val op = runCatching { json.decodeFromString(Operation.serializer(), pending.operationJson) }.getOrNull() ?: run {
            dao.deletePending(pending.id)
            return
        }
        try {
            api.mutate(base, token, op)
            dao.deletePending(pending.id)
        } catch (e: ApiException) {
            if (e.status == 409) throw e
            if (e.status in 400..499) dao.deletePending(pending.id)
            throw e
        }
    }

    suspend fun searchCustomers(query: String): List<CustomerEntity> {
        val token = sessionStore.token() ?: return emptyList()
        val result = api.searchCustomers(base, token, query)
        db.withTransaction { dao.upsertCustomers(result.customers) }
        return result.customers
    }

    suspend fun loadCustomer(id: String): Result<Unit> = runCatching {
        val token = sessionStore.token() ?: throw NotAuthenticatedException()
        val result = api.customer(base, token, id)
        db.withTransaction {
            dao.upsertCustomers(listOf(result.customer))
            dao.upsertOrders(result.orders)
            dao.upsertOrderItems(result.orderItems)
            dao.upsertPayments(result.payments)
            dao.upsertStatusHistory(result.statusHistory)
        }
    }

    suspend fun loadOrder(id: String): Result<Unit> = runCatching {
        val token = sessionStore.token() ?: throw NotAuthenticatedException()
        val result = api.order(base, token, id)
        db.withTransaction {
            result.customer?.let { dao.upsertCustomers(listOf(it)) }
            dao.upsertOrders(listOf(result.order))
            dao.upsertOrderItems(result.orderItems)
            dao.upsertPayments(result.payments)
            dao.upsertStatusHistory(result.statusHistory)
        }
    }

    suspend fun createOrder(draft: NewOrderDraft): Result<String> {
        val orderId = UUID.randomUUID().toString()
        val result = submit("order.create") { _, local ->
            val existing = draft.existingCustomerId
            val newCustomer = draft.newCustomer
            buildJsonObject {
                put("id", orderId)
                if (existing != null) put("customer_id", existing) else if (newCustomer != null) {
                    putJsonObject("customer") {
                        put("id", UUID.randomUUID().toString())
                        put("name", newCustomer.name.trim())
                        put("phone", Money.normalizePhone(newCustomer.phone))
                        put("address", newCustomer.address.trim())
                        put("care_notes", newCustomer.careNotes.trim())
                    }
                }
                putJsonArray("items") {
                    draft.items.forEach { item ->
                        val service = local.services.firstOrNull { it.id == item.serviceId }
                            ?: throw IllegalArgumentException("Service not found")
                        addJsonObject {
                            put("id", UUID.randomUUID().toString())
                            put("service_id", service.id)
                            put("service_version", service.version)
                            put("quantity_milli", Money.toMilli(item.quantity, service.pricingUnit))
                            put("rate_paise", Money.toPaise(item.rateRupees))
                            put("notes", item.notes.trim())
                        }
                    }
                }
                put("source", draft.source)
                put("status", draft.status)
                put("priority", draft.priority)
                put("due_at", draft.dueAt)
                put("pickup_at", draft.pickupAt)
                if (draft.pickupAddress.isNotBlank()) put("pickup_address", draft.pickupAddress.trim())
                put("notes", draft.notes.trim())
                put("garment_count", draft.garmentCount)
                put("discount_paise", draft.discountPaise)
                put("delivery_fee_paise", draft.deliveryFeePaise)
                put("initial_payment_paise", draft.initialPaymentPaise)
                put("initial_method", draft.initialMethod)
                put("initial_payment_id", UUID.randomUUID().toString())
            }
        }
        return result.map { orderId }
    }

    suspend fun updateOrder(orderId: String, version: Int, draft: OrderUpdateDraft): Result<Unit> = submit("order.update") { _, _ ->
        buildJsonObject {
            put("id", orderId)
            put("version", version)
            put("pickup_address", draft.pickupAddress.trim())
            put("pickup_at", draft.pickupAt)
            put("due_at", draft.dueAt)
            put("garment_count", draft.garmentCount)
            put("priority", draft.priority)
            put("notes", draft.notes.trim())
        }
    }

    suspend fun advanceStatus(orderId: String, version: Int, status: String): Result<Unit> = submit("order.stage") { _, _ ->
        buildJsonObject {
            put("id", orderId)
            put("version", version)
            put("status", status)
        }
    }

    suspend fun addPayment(orderId: String, version: Int, amountPaise: Long, method: String, reference: String): Result<Unit> = submit("payment.add") { _, _ ->
        buildJsonObject {
            put("id", UUID.randomUUID().toString())
            put("order_id", orderId)
            put("version", version)
            put("amount_paise", amountPaise)
            put("method", method)
            put("reference", reference.trim())
        }
    }

    suspend fun reversePayment(orderId: String, version: Int, originalId: String, reason: String): Result<Unit> = submit("payment.reverse") { _, _ ->
        buildJsonObject {
            put("id", UUID.randomUUID().toString())
            put("order_id", orderId)
            put("version", version)
            put("original_id", originalId)
            put("reference", reason.trim())
        }
    }

    private suspend fun submit(type: String, payload: (Long, LocalState) -> JsonObject): Result<Unit> = runCatching {
        mutex.withLock {
            val token = sessionStore.token() ?: throw NotAuthenticatedException()
            retryPendingLocked(token)
            try {
                refreshLocked(forceBootstrap = false, allowPending = false)
            } catch (e: IOException) {
                if (currentMeta().revision <= 0L) throw e
            }
            val revision = currentMeta().revision
            val op = Operation(
                id = UUID.randomUUID().toString(),
                type = type,
                payload = payload(revision, currentLocal()),
                baseRevision = revision,
                at = Money.nowUtcIso()
            )
            val opJson = json.encodeToString(Operation.serializer(), op)
            dao.putPending(PendingOperationEntity(op.id, opJson, System.currentTimeMillis()))
            try {
                api.mutate(base, token, op)
            } catch (e: IOException) {
                throw e
            } catch (e: ApiException) {
                if (e.status != 409) dao.deletePending(op.id)
                throw e
            }
            dao.deletePending(op.id)
            // The server has confirmed the write. A failed post-write refresh must not
            // turn that confirmation into an error; the next refresh will catch up.
            runCatching { refreshLocked(forceBootstrap = false, allowPending = false) }
        }
    }

    suspend fun discardPending() = mutex.withLock {
        val p = dao.firstPending() ?: return@withLock
        dao.deletePending(p.id)
    }

    private suspend fun applyBootstrap(boot: BootstrapResponse) {
        db.withTransaction {
            dao.upsertServices(boot.services)
            dao.upsertShop(boot.shopSettings)
            dao.upsertCustomers(boot.customers)
            dao.upsertOrders(boot.orders)
            dao.upsertOrderItems(boot.orderItems)
            dao.upsertPayments(boot.payments)
            dao.upsertStatusHistory(boot.statusHistory)
            putMetaRows(
                SyncMeta(
                    revision = boot.revision,
                    changeSeq = boot.changeSeq,
                    businessDate = boot.businessDate,
                    todayStart = boot.todayStart,
                    todayEnd = boot.todayEnd,
                    lastConfirmedAt = System.currentTimeMillis(),
                    username = currentMeta().username,
                    todayBookedPaise = boot.todayBookedPaise,
                    todayReceivedPaise = boot.todayReceivedPaise,
                    outstandingPaise = boot.outstandingPaise
                )
            )
        }
    }

    private suspend fun applyChanges(rows: List<ChangeItem>) {
        if (rows.isEmpty()) return
        db.withTransaction {
            val customers = mutableListOf<CustomerEntity>()
            val services = mutableListOf<ServiceEntity>()
            val orders = mutableListOf<OrderEntity>()
            val items = mutableListOf<OrderItemEntity>()
            val payments = mutableListOf<PaymentEntity>()
            val history = mutableListOf<StatusHistoryEntity>()
            val shops = mutableListOf<ShopSettingsEntity>()
            for (c in rows) {
                when (c.table) {
                    "customers" -> customers += api.decodeRow(c.row, CustomerEntity.serializer())
                    "services" -> services += api.decodeRow(c.row, ServiceEntity.serializer())
                    "orders" -> orders += api.decodeRow(c.row, OrderEntity.serializer())
                    "order_items" -> items += api.decodeRow(c.row, OrderItemEntity.serializer())
                    "payments" -> payments += api.decodeRow(c.row, PaymentEntity.serializer())
                    "status_history" -> history += api.decodeRow(c.row, StatusHistoryEntity.serializer())
                    "shop_settings" -> shops += api.decodeRow(c.row, ShopSettingsEntity.serializer())
                }
            }
            if (customers.isNotEmpty()) dao.upsertCustomers(customers)
            if (services.isNotEmpty()) dao.upsertServices(services)
            if (orders.isNotEmpty()) dao.upsertOrders(orders)
            if (items.isNotEmpty()) dao.upsertOrderItems(items)
            if (payments.isNotEmpty()) dao.upsertPayments(payments)
            if (history.isNotEmpty()) dao.upsertStatusHistory(history)
            if (shops.isNotEmpty()) dao.upsertShop(shops)
        }
    }

    private suspend fun saveMeta(meta: SyncMeta) = db.withTransaction { putMetaRows(meta) }

    private suspend fun putMetaRows(meta: SyncMeta) {
        dao.putMeta(SyncMetaEntity("revision", meta.revision.toString()))
        dao.putMeta(SyncMetaEntity("change_seq", meta.changeSeq.toString()))
        dao.putMeta(SyncMetaEntity("business_date", meta.businessDate))
        dao.putMeta(SyncMetaEntity("today_start", meta.todayStart))
        dao.putMeta(SyncMetaEntity("today_end", meta.todayEnd))
        dao.putMeta(SyncMetaEntity("last_confirmed_at", meta.lastConfirmedAt.toString()))
        dao.putMeta(SyncMetaEntity("today_booked_paise", meta.todayBookedPaise.toString()))
        dao.putMeta(SyncMetaEntity("today_received_paise", meta.todayReceivedPaise.toString()))
        dao.putMeta(SyncMetaEntity("outstanding_paise", meta.outstandingPaise.toString()))
        if (meta.username.isNotEmpty()) dao.putMeta(SyncMetaEntity("username", meta.username))
    }

    private suspend fun currentMeta(): SyncMeta {
        val rows = dao.metaSnapshot()
        val map = rows.associate { it.key to it.value }
        return SyncMeta(
            revision = map["revision"]?.toLongOrNull() ?: 0,
            changeSeq = map["change_seq"]?.toLongOrNull() ?: 0,
            businessDate = map["business_date"].orEmpty(),
            todayStart = map["today_start"].orEmpty(),
            todayEnd = map["today_end"].orEmpty(),
            lastConfirmedAt = map["last_confirmed_at"]?.toLongOrNull() ?: 0,
            username = map["username"].orEmpty(),
            todayBookedPaise = map["today_booked_paise"]?.toLongOrNull() ?: 0,
            todayReceivedPaise = map["today_received_paise"]?.toLongOrNull() ?: 0,
            outstandingPaise = map["outstanding_paise"]?.toLongOrNull() ?: 0
        )
    }

    private suspend fun currentLocal(): LocalState = LocalState(
        customers = dao.customers(), services = dao.services(), orders = dao.orders(),
        orderItems = dao.orderItems(), payments = dao.payments(), statusHistory = dao.statusHistory(),
        shop = dao.shop().firstOrNull()
    )

    private suspend fun clearLocal() = db.withTransaction {
        dao.clearCustomers(); dao.clearServices(); dao.clearOrders(); dao.clearOrderItems()
        dao.clearPayments(); dao.clearStatusHistory(); dao.clearShop(); dao.clearMeta(); dao.clearPending()
    }

    suspend fun exportJson(): String {
        val s = currentLocal()
        val meta = currentMeta()
        return buildJsonObject {
            put("format", "tldc-android-cache")
            put("schema_version", 2)
            put("exported_at", Money.nowUtcIso())
            put("revision", meta.revision)
            put("business_date", meta.businessDate)
            putJsonArray("customers") { s.customers.forEach { add(kotlinx.serialization.json.Json.parseToJsonElement(json.encodeToString(CustomerEntity.serializer(), it))) } }
            putJsonArray("services") { s.services.forEach { add(kotlinx.serialization.json.Json.parseToJsonElement(json.encodeToString(ServiceEntity.serializer(), it))) } }
            putJsonArray("orders") { s.orders.forEach { add(kotlinx.serialization.json.Json.parseToJsonElement(json.encodeToString(OrderEntity.serializer(), it))) } }
            putJsonArray("order_items") { s.orderItems.forEach { add(kotlinx.serialization.json.Json.parseToJsonElement(json.encodeToString(OrderItemEntity.serializer(), it))) } }
            putJsonArray("payments") { s.payments.forEach { add(kotlinx.serialization.json.Json.parseToJsonElement(json.encodeToString(PaymentEntity.serializer(), it))) } }
            putJsonArray("status_history") { s.statusHistory.forEach { add(kotlinx.serialization.json.Json.parseToJsonElement(json.encodeToString(StatusHistoryEntity.serializer(), it))) } }
            putJsonArray("shop_settings") { s.shop?.let { add(kotlinx.serialization.json.Json.parseToJsonElement(json.encodeToString(ShopSettingsEntity.serializer(), it))) } }
        }.toString()
    }
}
