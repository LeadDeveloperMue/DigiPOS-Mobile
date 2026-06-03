package com.digitaltechdynamics.digiposmobile.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

class DigiPosRepository(private val database: AppDatabase) {
    private val userDao = database.userDao()
    private val productDao = database.productDao()
    private val transactionDao = database.salesTransactionDao()
    private val auditLogDao = database.auditLogDao()
    private val storeSettingsDao = database.storeSettingsDao()

    // --- Users ---
    val allUsers: Flow<List<User>> = userDao.getAllUsers()

    suspend fun getUserByEmployeeCode(code: String): User? {
        return userDao.getUserByEmployeeCode(code)
    }

    suspend fun insertUser(user: User, operatorCode: String, operatorName: String) {
        userDao.insertUser(user)
        insertAuditLog("USER_ADD", operatorCode, operatorName, "Created user profile: ${user.fullName} (${user.employeeCode}) with role: ${user.role}")
    }

    suspend fun deleteUser(user: User, operatorCode: String, operatorName: String) {
        userDao.deleteUser(user)
        insertAuditLog("USER_DEL", operatorCode, operatorName, "Deleted user profile: ${user.fullName} (${user.employeeCode})")
    }

    suspend fun updateLockStatus(code: String, attempts: Int, lockedUntil: Long?) {
        userDao.updateLockStatus(code, attempts, lockedUntil)
    }

    // --- Products ---
    val allProducts: Flow<List<Product>> = productDao.getAllProducts()
    val lowStockProducts: Flow<List<Product>> = productDao.getLowStockProductsState()

    suspend fun getAllProductsDirect(): List<Product> {
        return productDao.getAllProductsDirect()
    }

    suspend fun getProductByBarcode(barcode: String): Product? {
        return productDao.getProductByBarcode(barcode)
    }

    suspend fun saveProduct(product: Product, operatorCode: String, operatorName: String) {
        val existing = productDao.getProductByBarcode(product.barcode)
        productDao.insertProduct(product)
        if (existing == null) {
            insertAuditLog("PRODUCT_ADD", operatorCode, operatorName, "Added product: ${product.name} (Barcode: ${product.barcode})")
        } else {
            insertAuditLog("PRODUCT_EDIT", operatorCode, operatorName, "Updated product: ${product.name}, stock now: ${product.stockQuantity}")
        }
    }

    suspend fun deleteProduct(product: Product, operatorCode: String, operatorName: String) {
        productDao.deleteProduct(product)
        insertAuditLog("PRODUCT_DEL", operatorCode, operatorName, "Deleted product: ${product.name} (Barcode: ${product.barcode})")
    }

    suspend fun adjustStock(barcode: String, adjustment: Int, operatorCode: String, operatorName: String) {
        val prod = productDao.getProductByBarcode(barcode)
        if (prod != null) {
            val newQty = (prod.stockQuantity + adjustment).coerceAtLeast(0)
            productDao.updateStockQuantity(barcode, newQty)
            insertAuditLog("STOCK_ADJUST", operatorCode, operatorName, "Adjusted stock for ${prod.name} by $adjustment (Before: ${prod.stockQuantity}, After: $newQty)")
        }
    }

    // --- Transactions ---
    val allTransactions: Flow<List<SalesTransaction>> = transactionDao.getAllTransactions()

    suspend fun getAllTransactionsDirect(): List<SalesTransaction> {
        return transactionDao.getAllTransactionsDirect()
    }

    suspend fun getItemsForTransaction(transactionId: String): List<TransactionItem> {
        return transactionDao.getItemsForTransaction(transactionId)
    }

    suspend fun getAllTransactionItemsDirect(): List<TransactionItem> {
        return transactionDao.getAllTransactionItemsDirect()
    }

    suspend fun completeTransaction(
        transaction: SalesTransaction,
        items: List<TransactionItem>,
        operatorCode: String,
        operatorName: String
    ): Boolean {
        return try {
            database.withTransaction {
                // Save the main transaction
                transactionDao.insertTransaction(transaction)

                // Save each line item and decrement inventory stock
                for (item in items) {
                    transactionDao.insertTransactionItem(item)

                    val prod = productDao.getProductByBarcode(item.barcode)
                    if (prod != null) {
                        val newStock = (prod.stockQuantity - item.quantity).coerceAtLeast(0)
                        productDao.updateStockQuantity(item.barcode, newStock)
                        
                        // Check for low stock alert log entries
                        if (newStock <= prod.lowStockThreshold) {
                            insertAuditLog(
                                "LOW_STOCK_ALERT",
                                "SYSTEM",
                                "SYSTEM",
                                "Product ${prod.name} has dropped below threshold! Current Stock: $newStock"
                            )
                        }
                    }
                }

                // Create transaction audit log
                insertAuditLog(
                    "TRANSACTION_COMPLETE",
                    operatorCode,
                    operatorName,
                    "Completed Sale ${transaction.id}: Total USD ${transaction.total} via ${transaction.paymentMethod}"
                )
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    // --- Audit Logs ---
    val allAuditLogs: Flow<List<AuditLog>> = auditLogDao.getAllLogs()

    // --- Store Settings ---
    val storeSettings: Flow<StoreSettings?> = storeSettingsDao.getSettings()

    suspend fun saveSettings(settings: StoreSettings, operatorCode: String, operatorName: String) {
        storeSettingsDao.insertSettings(settings)
        insertAuditLog("SETTINGS_UPDATE", operatorCode, operatorName, "Updated store settings: ${settings.storeName}")
    }
    
    suspend fun insertAuditLog(action: String, operatorCode: String, operatorName: String, details: String) {
        auditLogDao.insertLog(
            AuditLog(
                actionName = action,
                userEmployeeCode = operatorCode,
                userFullName = operatorName,
                details = details
            )
        )
    }
}
