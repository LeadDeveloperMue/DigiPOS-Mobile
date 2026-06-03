package com.digitaltechdynamics.digiposmobile.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class UserRole {
    MANAGER,
    CASHIER
}

@Entity(tableName = "users")
data class User(
    @PrimaryKey val employeeCode: String, // e.g. MGR001, CSH001, CSH002
    val fullName: String,
    val role: UserRole,
    val pinHash: String,
    val failedAttempts: Int = 0,
    val lockedUntil: Long? = null // epoch millisecond when lock lifts
)

@Entity(tableName = "products")
data class Product(
    @PrimaryKey val barcode: String,
    val sku: String,
    val name: String,
    val category: String,
    val costPrice: Double,
    val sellingPrice: Double,
    val stockQuantity: Int,
    val lowStockThreshold: Int = 5
)

@Entity(tableName = "sales_transactions")
data class SalesTransaction(
    @PrimaryKey val id: String, // e.g. TX-1717332211999
    val timestamp: Long = System.currentTimeMillis(),
    val subtotal: Double,
    val discount: Double,
    val tax: Double = 0.0,
    val total: Double,
    val paymentMethod: String, // "CASH", "ECOCASH"
    val cashierName: String,
    val cashierCode: String = "" // Under core DTD requirements
)

@Entity(tableName = "transaction_items")
data class TransactionItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val transactionId: String,
    val barcode: String,
    val productName: String,
    val quantity: Int,
    val sellingPrice: Double,
    val totalPrice: Double
)

@Entity(tableName = "audit_logs")
data class AuditLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val actionName: String, // "LOGIN", "LOGOUT", "FAILED_LOGIN", "LOCKOUT", "MANAGER_OVERRIDE", "SALE", "DISCOUNT", "INVENTORY_CHANGE"
    val userEmployeeCode: String,
    val userFullName: String,
    val details: String
)

@Entity(tableName = "store_settings")
data class StoreSettings(
    @PrimaryKey val id: Int = 1, // Singleton
    val storeName: String = "My Store",
    val logoUri: String? = null,
    val address: String = "",
    val contacts: String = "",
    val vatPercentage: Double = 0.0
)
