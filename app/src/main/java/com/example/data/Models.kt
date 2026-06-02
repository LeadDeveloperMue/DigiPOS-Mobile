package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.security.MessageDigest

enum class UserRole {
    MANAGER,
    CASHIER
}

@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val username: String,
    val passwordHash: String, // SHA-256 hashed PIN
    val role: UserRole
) {
    companion object {
        fun hashPassword(pin: String): String {
            val md = MessageDigest.getInstance("SHA-256")
            val digest = md.digest(pin.toByteArray())
            return digest.fold("") { str, it -> str + "%02x".format(it) }
        }
    }
}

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
    val total: Double,
    val paymentMethod: String, // "CASH", "ECOCASH"
    val cashierName: String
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
    val actionName: String, // "LOGIN", "LOGOUT", "STOCK_ADJUST", "STOCK_ADD", "TRANSACTION", "PRODUCT_DEL"
    val details: String,
    val userOperator: String
)
