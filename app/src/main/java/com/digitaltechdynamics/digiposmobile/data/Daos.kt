package com.digitaltechdynamics.digiposmobile.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY fullName ASC")
    fun getAllUsers(): Flow<List<User>>

    @Query("SELECT * FROM users WHERE employeeCode = :code LIMIT 1")
    suspend fun getUserByEmployeeCode(code: String): User?

    @Query("SELECT COUNT(*) FROM users")
    suspend fun getUserCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: User)

    @Delete
    suspend fun deleteUser(user: User)

    @Query("UPDATE users SET failedAttempts = :attempts, lockedUntil = :lockedUntil WHERE employeeCode = :code")
    suspend fun updateLockStatus(code: String, attempts: Int, lockedUntil: Long?)
}

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY name ASC")
    fun getAllProducts(): Flow<List<Product>>

    @Query("SELECT * FROM products ORDER BY name ASC")
    suspend fun getAllProductsDirect(): List<Product>

    @Query("SELECT * FROM products WHERE barcode = :barcode LIMIT 1")
    suspend fun getProductByBarcode(barcode: String): Product?

    @Query("SELECT * FROM products WHERE stockQuantity <= lowStockThreshold")
    fun getLowStockProductsState(): Flow<List<Product>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: Product)

    @Query("UPDATE products SET stockQuantity = :newQty WHERE barcode = :barcode")
    suspend fun updateStockQuantity(barcode: String, newQty: Int)

    @Delete
    suspend fun deleteProduct(product: Product)
}

@Dao
interface SalesTransactionDao {
    @Query("SELECT * FROM sales_transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<SalesTransaction>>

    @Query("SELECT * FROM sales_transactions ORDER BY timestamp DESC")
    suspend fun getAllTransactionsDirect(): List<SalesTransaction>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: SalesTransaction)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactionItem(item: TransactionItem)

    @Query("SELECT * FROM transaction_items WHERE transactionId = :transactionId")
    suspend fun getItemsForTransaction(transactionId: String): List<TransactionItem>

    @Query("SELECT * FROM transaction_items")
    suspend fun getAllTransactionItemsDirect(): List<TransactionItem>
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC LIMIT 200")
    fun getAllLogs(): Flow<List<AuditLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: AuditLog)
}

@Dao
interface StoreSettingsDao {
    @Query("SELECT * FROM store_settings WHERE id = 1 LIMIT 1")
    fun getSettings(): Flow<StoreSettings?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSettings(settings: StoreSettings)
}
