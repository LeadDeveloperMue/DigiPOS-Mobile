package com.digitaltechdynamics.digiposmobile.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.digitaltechdynamics.digiposmobile.data.*
import com.digitaltechdynamics.digiposmobile.security.PinHasher
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

enum class ActiveScreen {
    POS,
    INVENTORY,
    REPORTS,
    USER_MGMT,
    AUDIT_LOGS,
    SETTINGS
}

data class CartItem(
    val product: Product,
    val quantity: Int
)

data class ReceiptModel(
    val transaction: SalesTransaction,
    val items: List<TransactionItem>
)

data class ManagerApprovalRequest(
    val actionName: String,
    val details: String,
    val onSuccess: () -> Unit
)

class DigiPosViewModel(private val repository: DigiPosRepository) : ViewModel() {

    // --- Active User & Lock States ---
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _currentScreen = MutableStateFlow(ActiveScreen.POS)
    val currentScreen: StateFlow<ActiveScreen> = _currentScreen.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    private val _selectedLoginUser = MutableStateFlow<User?>(null)
    val selectedLoginUser: StateFlow<User?> = _selectedLoginUser.asStateFlow()

    // --- Screen Inactivity Lock States ---
    private val _isScreenLocked = MutableStateFlow(false)
    val isScreenLocked: StateFlow<Boolean> = _isScreenLocked.asStateFlow()

    private val _lastActivityTime = MutableStateFlow(System.currentTimeMillis())
    val lastActivityTime: StateFlow<Long> = _lastActivityTime.asStateFlow()

    // --- System Settings & Configurations ---
    private val _exchangeRate = MutableStateFlow(13.56) // 1 USD = 13.56 ZWG (standard interbank rate)
    val exchangeRate: StateFlow<Double> = _exchangeRate.asStateFlow()

    private val _inactivityTimeoutManager = MutableStateFlow(15 * 60 * 1000L) // in ms
    val inactivityTimeoutManager: StateFlow<Long> = _inactivityTimeoutManager.asStateFlow()

    private val _inactivityTimeoutCashier = MutableStateFlow(5 * 60 * 1000L) // in ms
    val inactivityTimeoutCashier: StateFlow<Long> = _inactivityTimeoutCashier.asStateFlow()

    private val _globalLowStockThreshold = MutableStateFlow(5)
    val globalLowStockThreshold: StateFlow<Int> = _globalLowStockThreshold.asStateFlow()

    private val _biometricOverrideEnabled = MutableStateFlow(true)
    val biometricOverrideEnabled: StateFlow<Boolean> = _biometricOverrideEnabled.asStateFlow()

    private val _defaultPaymentPreference = MutableStateFlow("CASH") // "CASH", "ECOCASH"
    val defaultPaymentPreference: StateFlow<String> = _defaultPaymentPreference.asStateFlow()

    private val _paperlessReceipts = MutableStateFlow(false)
    val paperlessReceipts: StateFlow<Boolean> = _paperlessReceipts.asStateFlow()

    private val _dualCurrencyDisplay = MutableStateFlow(true) // Show ZWG secondary price under USD
    val dualCurrencyDisplay: StateFlow<Boolean> = _dualCurrencyDisplay.asStateFlow()

    private val _cashierThemeAccent = MutableStateFlow("Default") // "Default", "Dark Mode", "Emerald Green", "Warm Gold"
    val cashierThemeAccent: StateFlow<String> = _cashierThemeAccent.asStateFlow()

    // --- Manager Approval Flow States ---
    private val _pendingApprovalRequest = MutableStateFlow<ManagerApprovalRequest?>(null)
    val pendingApprovalRequest: StateFlow<ManagerApprovalRequest?> = _pendingApprovalRequest.asStateFlow()

    private val _approvalError = MutableStateFlow<String?>(null)
    val approvalError: StateFlow<String?> = _approvalError.asStateFlow()

    // --- POS Cart States ---
    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    val cart: StateFlow<List<CartItem>> = _cart.asStateFlow()

    private val _uiMessage = MutableSharedFlow<String>()
    val uiMessage = _uiMessage.asSharedFlow()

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

    val storeSettings: StateFlow<StoreSettings> = repository.storeSettings
        .map { it ?: StoreSettings() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StoreSettings())

    fun updateStoreSettings(newSettings: StoreSettings) {
        val user = _currentUser.value
        viewModelScope.launch {
            repository.saveSettings(newSettings, user?.employeeCode ?: "SYSTEM", user?.fullName ?: "SYSTEM")
        }
    }

    // --- Categories ---
    val categories: StateFlow<List<String>> = allProducts
        .map { list -> listOf("All") + list.map { it.category }.distinct().sorted() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("All"))

    // --- Cart Calculations ---
    val cartSubtotal: StateFlow<Double> = _cart.map { items ->
        items.sumOf { it.product.sellingPrice * it.quantity }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val cartTax: StateFlow<Double> = combine(cartSubtotal, _cartDiscount, storeSettings) { sub, disc, settings ->
        val subAfterDisc = (sub - disc).coerceAtLeast(0.0)
        if (settings.vatPercentage > 0) {
            subAfterDisc * (settings.vatPercentage / 100.0)
        } else {
            0.0
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val cartTotal: StateFlow<Double> = combine(cartSubtotal, _cartDiscount, cartTax) { sub, disc, tax ->
        ((sub - disc).coerceAtLeast(0.0) + tax)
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
            repository.insertAuditLog("SYSTEM_START", "SYSTEM", "SYSTEM", "DigiPOS Mobile system runtime loaded successfully.")
        }
    }

    // --- Inactivity Tracking ---
    fun notifyUserInteraction() {
        _lastActivityTime.value = System.currentTimeMillis()
    }

    fun checkInactivityLock() {
        val currentUserVal = _currentUser.value ?: return
        if (_isScreenLocked.value) return

        val diff = System.currentTimeMillis() - _lastActivityTime.value
        val threshold = if (currentUserVal.role == UserRole.MANAGER) {
            _inactivityTimeoutManager.value
        } else {
            _inactivityTimeoutCashier.value
        }

        if (diff >= threshold) {
            _isScreenLocked.value = true
            viewModelScope.launch {
                repository.insertAuditLog(
                    action = "LOCK_INACTIVITY",
                    operatorCode = currentUserVal.employeeCode,
                    operatorName = currentUserVal.fullName,
                    details = "Terminal lock enabled due to inactivity (${threshold / 60000} mins limit)."
                )
            }
        }
    }

    // --- PIN-based Login Flow Actions ---
    fun selectLoginUser(user: User?) {
        _selectedLoginUser.value = user
        _loginError.value = null
    }

    fun login(user: User, pin: String) {
        viewModelScope.launch {
            // Re-fetch user fresh to handle lock status
            val dbUser = repository.getUserByEmployeeCode(user.employeeCode) ?: user
            val now = System.currentTimeMillis()

            // Verify lockout Status
            if (dbUser.lockedUntil != null && now < dbUser.lockedUntil) {
                val remainingSecs = ((dbUser.lockedUntil - now) / 1000).toInt()
                val mins = remainingSecs / 60
                val secs = remainingSecs % 60
                _loginError.value = "Account Locked for 5 Failed Attempts. Try again in ${mins}m ${secs}s."
                return@launch
            }

            // Verify Pin rules
            if (dbUser.role == UserRole.MANAGER && pin.length < 6) {
                _loginError.value = "Manager PIN must be at least 6 digits."
                return@launch
            }
            if (dbUser.role == UserRole.CASHIER && (pin.length < 4 || pin.length > 6)) {
                _loginError.value = "Cashier PIN must be 4 to 6 digits."
                return@launch
            }

            val isValid = PinHasher.verifyPin(pin, dbUser.pinHash)
            if (isValid) {
                // Success! Reset failed attempts
                repository.updateLockStatus(dbUser.employeeCode, 0, null)
                val updatedUser = dbUser.copy(failedAttempts = 0, lockedUntil = null)

                _currentUser.value = updatedUser
                _selectedLoginUser.value = null
                _loginError.value = null
                _isScreenLocked.value = false
                _lastActivityTime.value = System.currentTimeMillis()

                repository.insertAuditLog(
                    action = "LOGIN",
                    operatorCode = updatedUser.employeeCode,
                    operatorName = updatedUser.fullName,
                    details = "${updatedUser.fullName} (${updatedUser.employeeCode}) authenticated successfully. Role: ${updatedUser.role}."
                )
            } else {
                val nextFailed = dbUser.failedAttempts + 1
                if (nextFailed >= 5) {
                    val lockTime = now + 15 * 60 * 1000L // 15 Mins
                    repository.updateLockStatus(dbUser.employeeCode, nextFailed, lockTime)
                    
                    repository.insertAuditLog(
                        action = "LOCKOUT",
                        operatorCode = dbUser.employeeCode,
                        operatorName = dbUser.fullName,
                        details = "User locked out for 15 minutes due to 5 consecutive PIN failures."
                    )
                    _loginError.value = "Too many failed attempts. Account locked for 15 minutes."
                } else {
                    repository.updateLockStatus(dbUser.employeeCode, nextFailed, null)
                    _loginError.value = "Invalid PIN. Code: $pin (Attempt $nextFailed of 5)."
                    repository.insertAuditLog(
                        action = "FAILED_LOGIN",
                        operatorCode = dbUser.employeeCode,
                        operatorName = dbUser.fullName,
                        details = "Failed PIN entry attempt (Attempt $nextFailed of 5)."
                    )
                }
            }
        }
    }

    fun unlockScreen(pin: String): Boolean {
        val user = _currentUser.value ?: return false
        val now = System.currentTimeMillis()

        // Check lock status
        if (user.lockedUntil != null && now < user.lockedUntil) {
            return false
        }

        val isValid = PinHasher.verifyPin(pin, user.pinHash)
        if (isValid) {
            viewModelScope.launch {
                repository.updateLockStatus(user.employeeCode, 0, null)
                repository.insertAuditLog(
                    action = "UNLOCK",
                    operatorCode = user.employeeCode,
                    operatorName = user.fullName,
                    details = "Terminal unlocked successfully."
                )
            }
            _isScreenLocked.value = false
            _lastActivityTime.value = System.currentTimeMillis()
            return true
        } else {
            viewModelScope.launch {
                val dbUser = repository.getUserByEmployeeCode(user.employeeCode) ?: user
                val nextFailed = dbUser.failedAttempts + 1
                if (nextFailed >= 5) {
                    val lockTime = now + 15 * 60 * 1000L
                    repository.updateLockStatus(user.employeeCode, nextFailed, lockTime)
                    repository.insertAuditLog(
                        action = "LOCKOUT",
                        operatorCode = user.employeeCode,
                        operatorName = user.fullName,
                        details = "User locked out during screen unlock due to 5 failed attempts."
                    )
                    _isScreenLocked.value = false // Lockout forces total logout
                    logout()
                } else {
                    repository.updateLockStatus(user.employeeCode, nextFailed, null)
                    repository.insertAuditLog(
                        action = "FAILED_UNLOCK",
                        operatorCode = user.employeeCode,
                        operatorName = user.fullName,
                        details = "Failed unlock attempt (Attempt $nextFailed of 5)."
                    )
                }
            }
            return false
        }
    }

    fun unlockScreenBiometric(): Boolean {
        val user = _currentUser.value ?: return false
        // Managers are authorized for biometric quick unlock
        if (user.role != UserRole.MANAGER) return false

        viewModelScope.launch {
            repository.updateLockStatus(user.employeeCode, 0, null)
            repository.insertAuditLog(
                action = "UNLOCK_BIOMETRIC",
                operatorCode = user.employeeCode,
                operatorName = user.fullName,
                details = "Terminal unlocked via Quick Unlock Biometric fingerprint scan."
            )
        }
        _isScreenLocked.value = false
        _lastActivityTime.value = System.currentTimeMillis()
        return true
    }

    fun logout() {
        viewModelScope.launch {
            val user = _currentUser.value
            if (user != null) {
                repository.insertAuditLog(
                    action = "LOGOUT",
                    operatorCode = user.employeeCode,
                    operatorName = user.fullName,
                    details = "User ${user.fullName} logged out manually."
                )
            }
            _currentUser.value = null
            _selectedLoginUser.value = null
            _cart.value = emptyList()
            _latestReceipt.value = null
            _isScreenLocked.value = false
            _currentScreen.value = ActiveScreen.POS
        }
    }

    fun setScreen(screen: ActiveScreen) {
        val user = _currentUser.value ?: return
        notifyUserInteraction()

        // Guard MANAGER-only screens
        if (screen in listOf(ActiveScreen.REPORTS, ActiveScreen.USER_MGMT, ActiveScreen.AUDIT_LOGS)) {
            if (user.role != UserRole.MANAGER) {
                viewModelScope.launch {
                    repository.insertAuditLog(
                        "SECURITY_VIOLATION",
                        user.employeeCode,
                        user.fullName,
                        "Cashier attempted unauthorized access of reports/management screen: ${screen.name}."
                    )
                }
                return
            }
        }
        _currentScreen.value = screen
    }

    fun addNewUser(code: String, name: String, pin: String, role: UserRole) {
        val current = _currentUser.value
        val operatorCode = current?.employeeCode ?: "SYSTEM"
        val operatorName = current?.fullName ?: "SYSTEM"
        viewModelScope.launch {
            val hashed = PinHasher.hashPin(pin)
            val newUser = User(employeeCode = code, fullName = name, pinHash = hashed, role = role)
            repository.insertUser(newUser, operatorCode, operatorName)
        }
    }

    fun deleteUser(user: User) {
        val current = _currentUser.value
        val operatorCode = current?.employeeCode ?: "SYSTEM"
        val operatorName = current?.fullName ?: "SYSTEM"
        viewModelScope.launch {
            repository.deleteUser(user, operatorCode, operatorName)
        }
    }

    // --- Core Manager Authorizations (Overrides) ---
    // Safely execute sensitive Cashier operations after Manager override verification.
    fun requestManagerApproval(actionName: String, details: String, onSuccess: () -> Unit) {
        val current = _currentUser.value ?: return
        if (current.role == UserRole.MANAGER) {
            // Manager doesn't need approval! Execute immediately.
            onSuccess()
        } else {
            // Prompt Cashier for Manager PIN
            _approvalError.value = null
            _pendingApprovalRequest.value = ManagerApprovalRequest(actionName, details, onSuccess)
        }
    }

    fun cancelManagerApproval() {
        _pendingApprovalRequest.value = null
        _approvalError.value = null
    }

    fun submitManagerOverride(managerCode: String, pin: String): Boolean {
        val request = _pendingApprovalRequest.value ?: return false
        val activeCashier = _currentUser.value ?: return false
        _approvalError.value = null

        var success = false
        // Fetch manager from repo synchronously inside coroutine
        viewModelScope.launch {
            val dbManager = repository.getUserByEmployeeCode(managerCode)
            if (dbManager == null || dbManager.role != UserRole.MANAGER) {
                _approvalError.value = "Authorized Manager profile not found."
                return@launch
            }

            // Verify if locked
            val now = System.currentTimeMillis()
            if (dbManager.lockedUntil != null && now < dbManager.lockedUntil) {
                _approvalError.value = "Manager profile locked. Choose another manager."
                return@launch
            }

            // Verify PIN
            if (PinHasher.verifyPin(pin, dbManager.pinHash)) {
                // Success!
                repository.updateLockStatus(dbManager.employeeCode, 0, null)
                repository.insertAuditLog(
                    action = "MANAGER_OVERRIDE",
                    operatorCode = dbManager.employeeCode,
                    operatorName = dbManager.fullName,
                    details = "Manager Approved override for cashier ${activeCashier.fullName} (${activeCashier.employeeCode}). Action: ${request.actionName} - ${request.details}"
                )
                // Execute cashier's pending block
                request.onSuccess()
                _pendingApprovalRequest.value = null
                success = true
            } else {
                val nextFailed = dbManager.failedAttempts + 1
                if (nextFailed >= 5) {
                    val lockTime = now + 15 * 60 * 1000L
                    repository.updateLockStatus(dbManager.employeeCode, nextFailed, lockTime)
                    _approvalError.value = "Manager locked due to too many failed verification attempts!"
                    repository.insertAuditLog(
                        action = "LOCKOUT",
                        operatorCode = dbManager.employeeCode,
                        operatorName = dbManager.fullName,
                        details = "Manager Locked out during override attempt."
                    )
                } else {
                    repository.updateLockStatus(dbManager.employeeCode, nextFailed, null)
                    _approvalError.value = "Incorrect Manager PIN (Attempt $nextFailed of 5)."
                    repository.insertAuditLog(
                        action = "FAILED_MANAGER_OVERRIDE",
                        operatorCode = dbManager.employeeCode,
                        operatorName = dbManager.fullName,
                        details = "Failed manager override PIN attempt for cashier ${activeCashier.fullName}."
                    )
                }
            }
        }
        return success
    }

    fun submitManagerOverrideBiometric(managerCode: String): Boolean {
        val request = _pendingApprovalRequest.value ?: return false
        val activeCashier = _currentUser.value ?: return false
        _approvalError.value = null

        var success = false
        viewModelScope.launch {
            val dbManager = repository.getUserByEmployeeCode(managerCode)
            if (dbManager == null || dbManager.role != UserRole.MANAGER) {
                _approvalError.value = "Authorized Manager profile not found."
                return@launch
            }

            // Verify if locked
            val now = System.currentTimeMillis()
            if (dbManager.lockedUntil != null && now < dbManager.lockedUntil) {
                _approvalError.value = "Manager profile locked. Choose another manager."
                return@launch
            }

            // Successful Biometric Authentication! Reset failed attempts
            repository.updateLockStatus(dbManager.employeeCode, 0, null)
            repository.insertAuditLog(
                action = "MANAGER_OVERRIDE_BIOMETRIC",
                operatorCode = dbManager.employeeCode,
                operatorName = dbManager.fullName,
                details = "Manager Approved override via fingerprint scan for cashier ${activeCashier.fullName} (${activeCashier.employeeCode}). Action: ${request.actionName} - ${request.details}"
            )
            // Execute cashier's pending block
            request.onSuccess()
            _pendingApprovalRequest.value = null
            success = true
        }
        return success
    }

    // --- Cart Management ---
    fun addToCart(product: Product) {
        notifyUserInteraction()
        val currentList = _cart.value.toMutableList()
        val index = currentList.indexOfFirst { it.product.barcode == product.barcode }

        if (index != -1) {
            val existing = currentList[index]
            val newQty = existing.quantity + 1
            if (newQty <= product.stockQuantity) {
                currentList[index] = existing.copy(quantity = newQty)
            } else {
                viewModelScope.launch {
                    _uiMessage.emit("Out of Stock: Cannot add more ${product.name}")
                }
            }
        } else {
            if (product.stockQuantity > 0) {
                currentList.add(CartItem(product, 1))
            } else {
                viewModelScope.launch {
                    _uiMessage.emit("Out of Stock: ${product.name} is currently unavailable")
                }
            }
        }
        _cart.value = currentList
    }

    fun decrementInCart(product: Product) {
        notifyUserInteraction()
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
        notifyUserInteraction()
        val currentList = _cart.value.filterNot { it.product.barcode == product.barcode }
        _cart.value = currentList
    }

    fun updateCartDiscount(discount: Double) {
        notifyUserInteraction()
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
        notifyUserInteraction()
        _posSearchQuery.value = query
    }

    fun setCategoryFilter(category: String) {
        notifyUserInteraction()
        _selectedCategory.value = category
    }

    fun setInventoryQuery(query: String) {
        notifyUserInteraction()
        _inventorySearchQuery.value = query
    }

    // --- Checkout Actions ---
    fun openCheckout() {
        notifyUserInteraction()
        if (_cart.value.isNotEmpty()) {
            _cashReceived.value = ""
            _paymentMethod.value = _defaultPaymentPreference.value
            _showCheckoutDialog.value = true
        }
    }

    fun closeCheckout() {
        _showCheckoutDialog.value = false
    }

    fun setPaymentMethod(method: String) {
        notifyUserInteraction()
        _paymentMethod.value = method
        if (method == "ECOCASH") {
            _cashReceived.value = cartTotal.value.toString()
        } else {
            _cashReceived.value = ""
        }
    }

    fun setCashReceived(text: String) {
        notifyUserInteraction()
        _cashReceived.value = text.filter { it.isDigit() || it == '.' }
    }

    fun completeTransaction() {
        notifyUserInteraction()
        val user = _currentUser.value ?: return
        val method = _paymentMethod.value
        val discount = _cartDiscount.value
        val total = cartTotal.value
        val subtotal = cartSubtotal.value
        val tax = cartTax.value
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
                tax = tax,
                total = total,
                paymentMethod = method,
                cashierName = user.fullName,
                cashierCode = user.employeeCode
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

            val success = repository.completeTransaction(salesTx, txItems, user.employeeCode, user.fullName)
            if (success) {
                _latestReceipt.value = ReceiptModel(salesTx, txItems)
                clearCart()
            }
        }
    }

    fun dismissReceipt() {
        notifyUserInteraction()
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
        val user = _currentUser.value ?: return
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
            repository.saveProduct(prod, user.employeeCode, user.fullName)
        }
    }

    fun deleteProduct(product: Product) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.deleteProduct(product, user.employeeCode, user.fullName)
        }
    }

    fun adjustProductStock(product: Product, quantityDiff: Int) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.adjustStock(product.barcode, quantityDiff, user.employeeCode, user.fullName)
        }
    }

    // --- Receipt Sharing Helper ---
    fun getReceiptWhatsAppText(receipt: ReceiptModel): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val dateStr = sdf.format(Date(receipt.transaction.timestamp))
        val settings = storeSettings.value

        val builder = java.lang.StringBuilder()
        builder.append("====== ${settings.storeName.uppercase()} ======\n")
        builder.append("Address: ${settings.address}\n")
        builder.append("Contact: ${settings.contacts}\n")
        builder.append("Date: $dateStr\n")
        builder.append("Transaction ID: ${receipt.transaction.id}\n")
        builder.append("Cashier: ${receipt.transaction.cashierName} (${receipt.transaction.cashierCode})\n")
        builder.append("-----------------------------\n")
        for (item in receipt.items) {
            builder.append("${item.productName}\n")
            builder.append("  ${item.quantity} x $${"%.2f".format(item.sellingPrice)} = $${"%.2f".format(item.totalPrice)}\n")
        }
        builder.append("-----------------------------\n")
        builder.append("Subtotal: $${"%.2f".format(receipt.transaction.subtotal)} USD\n")
        if (receipt.transaction.discount > 0) {
            builder.append("Discount: -$${"%.2f".format(receipt.transaction.discount)} USD\n")
        }
        if (receipt.transaction.tax > 0) {
            builder.append("VAT (${settings.vatPercentage}%): $${"%.2f".format(receipt.transaction.tax)} USD\n")
        }
        builder.append("TOTAL: $${"%.2f".format(receipt.transaction.total)} USD\n")
        if (_dualCurrencyDisplay.value) {
            val converted = receipt.transaction.total * _exchangeRate.value
            builder.append("TOTAL (ZWG): ${"%.2f".format(converted)} ZWG\n")
            builder.append("Rate: 1.00 USD @ ${"%.2f".format(_exchangeRate.value)} ZWG\n")
        }
        builder.append("Payment Method: ${receipt.transaction.paymentMethod}\n")
        builder.append("=============================\n")
        builder.append("Thank you for your business!\n")
        builder.append("Powered by DigiPOS Zimbabwe\n")
        return builder.toString()
    }

    // --- Recommended Settings Action Methods ---
    fun updateExchangeRate(rate: Double) {
        viewModelScope.launch {
            _exchangeRate.value = rate
            val user = _currentUser.value
            repository.insertAuditLog(
                action = "SETTINGS_UPDATE",
                operatorCode = user?.employeeCode ?: "SYSTEM",
                operatorName = user?.fullName ?: "SYSTEM INITIALIZER",
                details = "Exchange rate updated to 1 USD = $rate ZWG."
            )
        }
    }

    fun updateInactivityTimeoutManager(minutes: Int) {
        _inactivityTimeoutManager.value = minutes * 60 * 1000L
        viewModelScope.launch {
            val user = _currentUser.value
            repository.insertAuditLog(
                action = "SETTINGS_UPDATE",
                operatorCode = user?.employeeCode ?: "SYSTEM",
                operatorName = user?.fullName ?: "SYSTEM INITIALIZER",
                details = "Manager inactivity auto-lock threshold updated to $minutes minutes."
            )
        }
    }

    fun updateInactivityTimeoutCashier(minutes: Int) {
        _inactivityTimeoutCashier.value = minutes * 60 * 1000L
        viewModelScope.launch {
            val user = _currentUser.value
            repository.insertAuditLog(
                action = "SETTINGS_UPDATE",
                operatorCode = user?.employeeCode ?: "SYSTEM",
                operatorName = user?.fullName ?: "SYSTEM INITIALIZER",
                details = "Cashier inactivity auto-lock threshold updated to $minutes minutes."
            )
        }
    }

    fun updateGlobalLowStockThreshold(threshold: Int) {
        _globalLowStockThreshold.value = threshold
        viewModelScope.launch {
            val user = _currentUser.value
            repository.insertAuditLog(
                action = "SETTINGS_UPDATE",
                operatorCode = user?.employeeCode ?: "SYSTEM",
                operatorName = user?.fullName ?: "SYSTEM INITIALIZER",
                details = "Global low-stock alert threshold updated to $threshold items."
            )
        }
    }

    fun updateBiometricOverrideEnabled(enabled: Boolean) {
        _biometricOverrideEnabled.value = enabled
        viewModelScope.launch {
            val user = _currentUser.value
            repository.insertAuditLog(
                action = "SETTINGS_UPDATE",
                operatorCode = user?.employeeCode ?: "SYSTEM",
                operatorName = user?.fullName ?: "SYSTEM INITIALIZER",
                details = "Biometric override system status updated to (Enabled = $enabled)."
            )
        }
    }

    fun updateDefaultPaymentPreference(pref: String) {
        _defaultPaymentPreference.value = pref
    }

    fun updatePaperlessReceipts(enabled: Boolean) {
        _paperlessReceipts.value = enabled
    }

    fun updateDualCurrencyDisplay(enabled: Boolean) {
        _dualCurrencyDisplay.value = enabled
    }

    fun updateCashierThemeAccent(theme: String) {
        _cashierThemeAccent.value = theme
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
