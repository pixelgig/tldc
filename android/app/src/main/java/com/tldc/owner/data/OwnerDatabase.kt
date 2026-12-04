package com.tldc.owner.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface OwnerDao {
    @Query("SELECT * FROM customers ORDER BY name COLLATE NOCASE")
    fun customersFlow(): Flow<List<CustomerEntity>>
    @Query("SELECT * FROM services ORDER BY sort_order, id")
    fun servicesFlow(): Flow<List<ServiceEntity>>
    @Query("SELECT * FROM orders ORDER BY created_at DESC")
    fun ordersFlow(): Flow<List<OrderEntity>>
    @Query("SELECT * FROM order_items")
    fun orderItemsFlow(): Flow<List<OrderItemEntity>>
    @Query("SELECT * FROM payments ORDER BY paid_at DESC")
    fun paymentsFlow(): Flow<List<PaymentEntity>>
    @Query("SELECT * FROM status_history ORDER BY timestamp DESC")
    fun statusHistoryFlow(): Flow<List<StatusHistoryEntity>>
    @Query("SELECT * FROM shop_settings WHERE id='shop'")
    fun shopFlow(): Flow<List<ShopSettingsEntity>>
    @Query("SELECT * FROM sync_meta")
    fun metaFlow(): Flow<List<SyncMetaEntity>>
    @Query("SELECT * FROM sync_meta")
    suspend fun metaSnapshot(): List<SyncMetaEntity>
    @Query("SELECT * FROM pending_operations ORDER BY created_at")
    fun pendingFlow(): Flow<List<PendingOperationEntity>>
    @Query("SELECT * FROM pending_operations ORDER BY created_at LIMIT 1")
    suspend fun firstPending(): PendingOperationEntity?

    @Query("SELECT * FROM customers")
    suspend fun customers(): List<CustomerEntity>
    @Query("SELECT * FROM services")
    suspend fun services(): List<ServiceEntity>
    @Query("SELECT * FROM orders")
    suspend fun orders(): List<OrderEntity>
    @Query("SELECT * FROM order_items")
    suspend fun orderItems(): List<OrderItemEntity>
    @Query("SELECT * FROM payments")
    suspend fun payments(): List<PaymentEntity>
    @Query("SELECT * FROM status_history")
    suspend fun statusHistory(): List<StatusHistoryEntity>
    @Query("SELECT * FROM shop_settings")
    suspend fun shop(): List<ShopSettingsEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomers(rows: List<CustomerEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertServices(rows: List<ServiceEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrders(rows: List<OrderEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrderItems(rows: List<OrderItemEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayments(rows: List<PaymentEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStatusHistory(rows: List<StatusHistoryEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShop(rows: List<ShopSettingsEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putMeta(row: SyncMetaEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putPending(row: PendingOperationEntity)
    @Query("DELETE FROM pending_operations WHERE id=:id")
    suspend fun deletePending(id: String)

    @Query("DELETE FROM customers")
    suspend fun clearCustomers()
    @Query("DELETE FROM services")
    suspend fun clearServices()
    @Query("DELETE FROM orders")
    suspend fun clearOrders()
    @Query("DELETE FROM order_items")
    suspend fun clearOrderItems()
    @Query("DELETE FROM payments")
    suspend fun clearPayments()
    @Query("DELETE FROM status_history")
    suspend fun clearStatusHistory()
    @Query("DELETE FROM shop_settings")
    suspend fun clearShop()
    @Query("DELETE FROM sync_meta")
    suspend fun clearMeta()
    @Query("DELETE FROM pending_operations")
    suspend fun clearPending()
}

@Database(
    entities = [
        CustomerEntity::class,
        ServiceEntity::class,
        OrderEntity::class,
        OrderItemEntity::class,
        PaymentEntity::class,
        StatusHistoryEntity::class,
        ShopSettingsEntity::class,
        SyncMetaEntity::class,
        PendingOperationEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class OwnerDatabase : RoomDatabase() {
    abstract fun dao(): OwnerDao
}
