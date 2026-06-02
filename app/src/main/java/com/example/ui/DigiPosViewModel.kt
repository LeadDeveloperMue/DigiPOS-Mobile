package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

enum class ActiveScreen {
    POS,
    INVENTORY,
    REPORTS,
    USER_MGMT,
    AUDIT_LOGS
}

data class CartItem(
    val product: Product,
    val quantity: Int
)

data class ReceiptModel(
    val transaction: SalesTransaction,
    val items: List<TransactionItem>
)

class DigiPosViewModel(private val repository: DigiPosRepository) : ViewModel() {

    // --- State Holders ---
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _currentScreen = MutableStateFlow(ActiveScreen.POS)
    val currentScreen: StateFlow<ActiveScreen> = _currentScreen.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    // --- POS Cart States ---
    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    val cart: StateFlow<List<CartItem>> = _cart.asStateFlow()

    private val _posSearchQuery = MutableStateFlow("")
    val posSearchQuery: StateFlow<String> = _posSearchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _cartDiscount = MutableStateFlow(0.0) // Flat USD discount
    val cartDiscount: StateFlow<Double> = _cartDiscount.asStateFlow()

    // --- Inventory UI states ---
    private val _inventorySearchQuery = MutableStateFlow("")
    val inventorySearchQuery: StateFlow<String> = _inventorySearchQuery.asStateFlow()

    // --- Checkout & Payment States ---
    private val _showCheckoutDialog = MutableStateFlow(false)
    val showCheckoutDialog: StateFlow<Boolean> = _showCheckoutDialog.asStateFlow()

    private val _paymentMethod = MutableStateFlow("CASH") // "CASH" or "ECOCASH"
    val paymentMethod: StateFlow<String> = _paymentMethod.asStateFlow()

    private val _cashReceived = MutableStateFlow("") // Text Input
    val cashReceived: StateFlow<String> = _cashReceived.asStateFlow()

    // --- Receipt Preview State ---
    private val _latestReceipt = MutableStateFlow<ReceiptModel?>(null)
    val latestReceipt: StateFlow<ReceiptModel?> = _latestReceipt.asStateFlow()

    // --- Room Reactive Flows ---
    val allProducts: StateFlow<List<Product>> = repository.allProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lowStockProducts: StateFlow<List<Product>> = repository.lowStockProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTransactions: StateFlow<List<SalesTransaction>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allUsers: StateFlow<List<User>> = repository.allUsers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLog>> = repository.allAuditLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Categories ---
    val categories: StateFlow<List<String>> = allProducts
        .map { list -> listOf("All") + list.map { it.category }.distinct().sorted() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("All"))

    // --- Cart Calculations ---
    val cartSubtotal: StateFlow<Double> = _cart.map { items ->
        items.sumOf { it.product.sellingPrice * it.quantity }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val cartTotal: StateFlow<Double> = combine(cartSubtotal, _cartDiscount) { sub, disc ->
        (sub - disc).coerceAtLeast(0.0)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val changeDue: StateFlow<Double> = combine(cartTotal, _cashReceived, _paymentMethod) { total, cashText, payMethod ->
        if (payMethod == "ECOCASH") {
            0.0
        } else {
            val amount = cashText.toDoubleOrNull() ?: 0.0
            (amount - total).coerceAtLeast(0.0)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // --- Init ---
    init {
        // Log startup action
        viewModelScope.launch {
            repository.insertAuditLog("SYSTEM_START", "DigiPOS Mobile system runtime loaded successfully.", "SYSTEM")
        }
    }

    // --- User Actions & Security ---
    fun login(username: String, pin: String) {
        viewModelScope.launch {
            val user = repository.getUserByUsername(username)
            if (user == null) {
                _loginError.value = "Username not found."
            } else {
                val hashed = User.hashPassword(pin)
                if (user.passwordHash == hashed) {
                    _currentUser.value = user
                    _loginError.value = null
                    repository.insertAuditLog("LOGIN", "User ${user.username} logged in with role ${user.role}", user.username)
                } else {
                    _loginError.value = "Invalid PIN. Please try again."
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            val user = _currentUser.value
            if (user != null) {
                repository.insertAuditLog("LOGOUT", "User ${user.username} logged out", user.username)
            }
            _currentUser.value = null
            _cart.value = emptyList()
            _latestReceipt.value = null
            _currentScreen.value = ActiveScreen.POS
        }
    }

    fun setScreen(screen: ActiveScreen) {
        val user = _currentUser.value
        if (user == null) return

        // Guard MANAGER-only screens
        if (screen in listOf(ActiveScreen.REPORTS, ActiveScreen.USER_MGMT, ActiveScreen.AUDIT_LOGS)) {
            if (user.role != UserRole.MANAGER) {
                viewModelScope.launch {
                    repository.insertAuditLog(
                        "SECURITY_VIOLATION",
                        "Cashier ${user.username} attempted to access secure screen ${screen.name}",
                        user.username
                    )
                }
                return
            }
        }
        _currentScreen.value = screen
    }

    fun addNewUser(username: String, pin: String, role: UserRole) {
        val adminName = _currentUser.value?.username ?: "SYSTEM"
        viewModelScope.launch {
            val hashed = User.hashPassword(pin)
            val newUser = User(username = username, passwordHash = hashed, role = role)
            repository.insertUser(newUser, adminName)
        }
    }

    fun deleteUser(user: User) {
        val adminName = _currentUser.value?.username ?: "SYSTEM"
        viewModelScope.launch {
            repository.deleteUser(user, adminName)
        }
    }

    // --- Cart Management ---
    fun addToCart(product: Product) {
        val currentList = _cart.value.toMutableList()
        val index = currentList.indexOfFirst { it.product.barcode == product.barcode }

        if (index != -1) {
            val existing = currentList[index]
            val newQty = existing.quantity + 1
            if (newQty <= product.stockQuantity) {
                currentList[index] = existing.copy(quantity = newQty)
            }
        } else {
            if (product.stockQuantity > 0) {
                currentList.add(CartItem(product, 1))
            }
        }
        _cart.value = currentList
    }

    fun decrementInCart(product: Product) {
        val currentList = _cart.value.toMutableList()
        val index = currentList.indexOfFirst { it.product.barcode == product.barcode }

        if (index != -1) {
            val existing = currentList[index]
            if (existing.quantity > 1) {
                currentList[index] = existing.copy(quantity = existing.quantity - 1)
            } else {
                currentList.removeAt(index)
            }
        }
        _cart.value = currentList
    }

    fun removeFromCart(product: Product) {
        val currentList = _cart.value.filterNot { it.product.barcode == product.barcode }
        _cart.value = currentList
    }

    fun updateCartDiscount(discount: Double) {
        _cartDiscount.value = discount.coerceIn(0.0, cartSubtotal.value)
    }

    fun clearCart() {
        _cart.value = emptyList()
        _cartDiscount.value = 0.0
        _cashReceived.value = ""
        _showCheckoutDialog.value = false
    }

    // --- POS Search & Categories ---
    fun setPosQuery(query: String) {
        _posSearchQuery.value = query
    }

    fun setCategoryFilter(category: String) {
        _selectedCategory.value = category
    }

    fun setInventoryQuery(query: String) {
        _inventorySearchQuery.value = query
    }

    // --- Checkout Actions ---
    fun openCheckout() {
        if (_cart.value.isNotEmpty()) {
            _cashReceived.value = ""
            _paymentMethod.value = "CASH"
            _showCheckoutDialog.value = true
        }
    }

    fun closeCheckout() {
        _showCheckoutDialog.value = false
    }

    fun setPaymentMethod(method: String) {
        _paymentMethod.value = method
        if (method == "ECOCASH") {
            _cashReceived.value = cartTotal.value.toString()
        } else {
            _cashReceived.value = ""
        }
    }

    fun setCashReceived(text: String) {
        _cashReceived.value = text.filter { it.isDigit() || it == '.' }
    }

    fun completeTransaction() {
        val cashier = _currentUser.value?.username ?: "Unknown Cashier"
        val method = _paymentMethod.value
        val discount = _cartDiscount.value
        val total = cartTotal.value
        val subtotal = cartSubtotal.value
        val itemsList = _cart.value

        if (itemsList.isEmpty()) return

        // Verify adequate payment
        if (method == "CASH") {
            val received = _cashReceived.value.toDoubleOrNull() ?: 0.0
            if (received < total) return
        }

        viewModelScope.launch {
            val txId = "TX-${System.currentTimeMillis()}-${(100..999).random()}"
            val salesTx = SalesTransaction(
                id = txId,
                subtotal = subtotal,
                discount = discount,
                total = total,
                paymentMethod = method,
                cashierName = cashier
            )

            val txItems = itemsList.map { item ->
                TransactionItem(
                    transactionId = txId,
                    barcode = item.product.barcode,
                    productName = item.product.name,
                    quantity = item.quantity,
                    sellingPrice = item.product.sellingPrice,
                    totalPrice = item.product.sellingPrice * item.quantity
                )
            }

            val success = repository.completeTransaction(salesTx, txItems, cashier)
            if (success) {
                // Post-transaction receipt compilation
                _latestReceipt.value = ReceiptModel(salesTx, txItems)
                clearCart()
            }
        }
    }

    fun dismissReceipt() {
        _latestReceipt.value = null
    }

    // --- Inventory Controls ---
    fun saveProduct(
        barcode: String,
        sku: String,
        name: String,
        category: String,
        cost: Double,
        selling: Double,
        stock: Int,
        lowThreshold: Int
    ) {
        val cashier = _currentUser.value?.username ?: "SYSTEM"
        viewModelScope.launch {
            val prod = Product(
                barcode = barcode.trim(),
                sku = sku.trim(),
                name = name.trim(),
                category = category.trim().ifEmpty { "General" },
                costPrice = cost,
                sellingPrice = selling,
                stockQuantity = stock,
                lowStockThreshold = lowThreshold
            )
            repository.saveProduct(prod, cashier)
        }
    }

    fun deleteProduct(product: Product) {
        val cashier = _currentUser.value?.username ?: "SYSTEM"
        viewModelScope.launch {
            repository.deleteProduct(product, cashier)
        }
    }

    fun adjustProductStock(product: Product, quantityDiff: Int) {
        val cashier = _currentUser.value?.username ?: "SYSTEM"
        viewModelScope.launch {
            repository.adjustStock(product.barcode, quantityDiff, cashier)
        }
    }

    // --- Receipt Sharing Helper ---
    fun getReceiptWhatsAppText(receipt: ReceiptModel): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val dateStr = sdf.format(Date(receipt.transaction.timestamp))

        val builder = java.lang.StringBuilder()
        builder.append("====== DIGIPOS RECEIPT ======\n")
        builder.append("Store: DigiPOS General Store\n")
        builder.append("Date: $dateStr\n")
        builder.append("Transaction ID: ${receipt.transaction.id}\n")
        builder.append("Cashier: ${receipt.transaction.cashierName}\n")
        builder.append("-----------------------------\n")
        for (item in receipt.items) {
            builder.append("${item.productName}\n")
            builder.append("  ${item.quantity} x $${"%.2f".format(item.sellingPrice)} = $${"%.2f".format(item.totalPrice)}\n")
        }
        builder.append("-----------------------------\n")
        builder.append("Subtotal: $${"%.2f".format(receipt.transaction.subtotal)}\n")
        if (receipt.transaction.discount > 0) {
            builder.append("Discount: -$${"%.2f".format(receipt.transaction.discount)}\n")
        }
        builder.append("TOTAL: $${"%.2f".format(receipt.transaction.total)}\n")
        builder.append("Payment Method: ${receipt.transaction.paymentMethod}\n")
        builder.append("=============================\n")
        builder.append("Thank you for your business!\n")
        builder.append("Powered by DigiPOS Zimbabwe\n")
        return builder.toString()
    }
}

class DigiPosViewModelFactory(private val repository: DigiPosRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DigiPosViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return DigiPosViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
