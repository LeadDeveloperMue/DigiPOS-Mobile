package com.example.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

class DigiPosRepository(private val database: AppDatabase) {
    private val userDao = database.userDao()
    private val productDao = database.productDao()
    private val transactionDao = database.salesTransactionDao()
    private val auditLogDao = database.auditLogDao()

    // --- Users ---
    val allUsers: Flow<List<User>> = userDao.getAllUsers()

    suspend fun getUserByUsername(username: String): User? {
        return userDao.getUserByUsername(username)
    }

    suspend fun insertUser(user: User, operator: String) {
        userDao.insertUser(user)
        insertAuditLog("USER_ADD", "Created user: ${user.username} with role: ${user.role}", operator)
    }

    suspend fun deleteUser(user: User, operator: String) {
        userDao.deleteUser(user)
        insertAuditLog("USER_DEL", "Deleted user: ${user.username}", operator)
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

    suspend fun saveProduct(product: Product, operator: String) {
        val existing = productDao.getProductByBarcode(product.barcode)
        productDao.insertProduct(product)
        if (existing == null) {
            insertAuditLog("PRODUCT_ADD", "Added product: ${product.name} (Barcode: ${product.barcode})", operator)
        } else {
            insertAuditLog("PRODUCT_EDIT", "Updated product: ${product.name}, stock now: ${product.stockQuantity}", operator)
        }
    }

    suspend fun deleteProduct(product: Product, operator: String) {
        productDao.deleteProduct(product)
        insertAuditLog("PRODUCT_DEL", "Deleted product: ${product.name} (Barcode: ${product.barcode})", operator)
    }

    suspend fun adjustStock(barcode: String, adjustment: Int, operator: String) {
        val prod = productDao.getProductByBarcode(barcode)
        if (prod != null) {
            val newQty = (prod.stockQuantity + adjustment).coerceAtLeast(0)
            productDao.updateStockQuantity(barcode, newQty)
            insertAuditLog("STOCK_ADJUST", "Adjusted stock for ${prod.name} by $adjustment (Before: ${prod.stockQuantity}, After: $newQty)", operator)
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

    /**
     * Executes a purchase transaction offline.
     * Decrements product stock quantities, writes AuditLogs, and saves SalesTransaction with line items safely.
     */
    suspend fun completeTransaction(
        transaction: SalesTransaction,
        items: List<TransactionItem>,
        operator: String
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
                                "Product ${prod.name} has dropped below threshold! Current Stock: $newStock",
                                "SYSTEM"
                            )
                        }
                    }
                }

                // Create transaction audit log
                insertAuditLog(
                    "TRANSACTION_COMPLETE",
                    "Completed Sale ${transaction.id}: Total USD ${transaction.total} via ${transaction.paymentMethod}",
                    operator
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

    suspend fun insertAuditLog(action: String, details: String, operator: String) {
        auditLogDao.insertLog(
            AuditLog(
                actionName = action,
                details = details,
                userOperator = operator
            )
        )
    }
}
