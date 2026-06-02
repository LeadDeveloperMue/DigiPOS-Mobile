package com.example.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import com.example.ui.theme.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import java.text.SimpleDateFormat
import java.util.*

import androidx.compose.foundation.isSystemInDarkTheme

fun getProductEmoji(product: Product): String {
    val nameLower = product.name.lowercase()
    val catLower = product.category.lowercase()
    return when {
        nameLower.contains("bread") || catLower.contains("bakery") -> "🍞"
        nameLower.contains("milk") || nameLower.contains("dairy") || nameLower.contains("chimombe") -> "🥛"
        nameLower.contains("bean") || nameLower.contains("can") || nameLower.contains("soup") -> "🥫"
        nameLower.contains("soap") || nameLower.contains("clean") || catLower.contains("soap") || nameLower.contains("geisha") -> "🧼"
        nameLower.contains("salt") || nameLower.contains("pepper") -> "🧂"
        nameLower.contains("rice") || nameLower.contains("grain") || nameLower.contains("meal") -> "🍚"
        nameLower.contains("apple") || nameLower.contains("banana") || nameLower.contains("fruit") -> "🍎"
        nameLower.contains("tea") || nameLower.contains("coffee") || nameLower.contains("tanganda") -> "🍵"
        nameLower.contains("cordial") || nameLower.contains("mazoe") -> "🥤"
        nameLower.contains("soda") || nameLower.contains("juice") || nameLower.contains("drink") -> "🥤"
        nameLower.contains("oil") || nameLower.contains("butter") || nameLower.contains("zimgold") -> "🧈"
        nameLower.contains("sugar") || nameLower.contains("sweet") || nameLower.contains("huletts") -> "🍬"
        catLower.contains("grocery") || catLower.contains("pantry") -> "🛒"
        catLower.contains("snack") -> "🍿"
        else -> "📦"
    }
}

@Composable
fun DigiPosMainApp(viewModel: DigiPosViewModel) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val activeScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val latestReceipt by viewModel.latestReceipt.collectAsStateWithLifecycle()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (currentUser == null) {
                LoginScreen(viewModel = viewModel)
            } else {
                MainDashboardLayout(viewModel = viewModel, currentUser = currentUser!!, activeScreen = activeScreen)
            }

            // Receipt Sheet Overlay on Successful Sale
            latestReceipt?.let { receipt ->
                ReceiptDialog(receipt = receipt, viewModel = viewModel)
            }
        }
    }
}

// ==========================================
// 1. AUTHENTICATION / LOGIN SCREEN
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(viewModel: DigiPosViewModel) {
    val users by viewModel.allUsers.collectAsStateWithLifecycle()
    val loginError by viewModel.loginError.collectAsStateWithLifecycle()

    var selectedUsername by remember { mutableStateOf("") }
    var pinText by remember { mutableStateOf("") }

    // On first launch if users hasn't loaded (or list is empty), show a small tip
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.background
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .width(550.dp)
                .wrapContentHeight()
                .padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header Brand Icon & Name
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Storefront,
                        contentDescription = "DigiPOS icon",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "DigiPOS Mobile",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = "ZW Retail Terminal • Offline POS",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(bottom = 24.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(290.dp)
                ) {
                    // Left Column: User Selector
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Text(
                            text = "Select Operator",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        if (users.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outline,
                                        RoundedCornerShape(8.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outline,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                    .clip(RoundedCornerShape(8.dp))
                            ) {
                                items(users) { user ->
                                    val isSelected = selectedUsername == user.username
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedUsername = user.username
                                                pinText = "" // reset pin on changer
                                            }
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primary.copy(
                                                    alpha = 0.15f
                                                )
                                                else Color.Transparent
                                            )
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (user.role == UserRole.MANAGER) Icons.Default.AdminPanelSettings else Icons.Default.Person,
                                            contentDescription = "Role icon",
                                            tint = if (user.role == UserRole.MANAGER) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = user.username,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = user.role.name,
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (isSelected) {
                                            Spacer(modifier = Modifier.weight(1f))
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Selected",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }

                    // Right Column: Secure PIN Pad
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Enter Access PIN",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        // Masked PIN display dots
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    RoundedCornerShape(8.dp)
                                )
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outline,
                                    RoundedCornerShape(8.dp)
                                )
                        ) {
                            val dotsCount = 4
                            for (i in 0 until dotsCount) {
                                val active = pinText.length > i
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp)
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline
                                        )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Large Dial Pin Keyboard
                        Box(modifier = Modifier.fillMaxSize()) {
                            val keys = listOf(
                                "1", "2", "3",
                                "4", "5", "6",
                                "7", "8", "9",
                                "C", "0", "OK"
                            )
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(keys) { key ->
                                    val isAction = key == "C" || key == "OK"
                                    val containerColor = if (isAction) {
                                        if (key == "OK") MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    }
                                    val contentColor = if (key == "OK") {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else if (key == "C") {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }

                                    Box(
                                        modifier = Modifier
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(containerColor)
                                            .clickable {
                                                when (key) {
                                                    "C" -> {
                                                        if (pinText.isNotEmpty()) {
                                                            pinText = pinText.dropLast(1)
                                                        }
                                                    }
                                                    "OK" -> {
                                                        if (selectedUsername.isEmpty()) {
                                                            Toast
                                                                .makeText(
                                                                    context,
                                                                    "Please select an operator",
                                                                    Toast.LENGTH_SHORT
                                                                )
                                                                .show()
                                                        } else if (pinText.length < 4) {
                                                            Toast
                                                                .makeText(
                                                                    context,
                                                                    "PIN details must be at least 4 digits",
                                                                    Toast.LENGTH_SHORT
                                                                )
                                                                .show()
                                                        } else {
                                                            viewModel.login(selectedUsername, pinText)
                                                        }
                                                    }
                                                    else -> {
                                                        if (pinText.length < 4) {
                                                            pinText += key
                                                        }
                                                    }
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = key,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 16.sp,
                                            color = contentColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Error Display Box
                if (loginError != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Error",
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = loginError!!,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Demo PINs • Manager: admin [1234] | Cashier: cashier [0000]",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

// ==========================================
// 2. MAIN SPLIT DASHBOARD LAYOUT (LANDSCAPE)
// ==========================================
@Composable
fun MainDashboardLayout(
    viewModel: DigiPosViewModel,
    currentUser: User,
    activeScreen: ActiveScreen
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // MODULE SIDEBAR CONTROL PANEL (20% Width)
        Column(
            modifier = Modifier
                .width(220.dp)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // High Density Integrated Header & Avatar Block
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "DigiPOS Mobile",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.secondary,
                            letterSpacing = (-0.3).sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF22C55E)) // Green dot
                            )
                            Text(
                                text = "OFFLINE • ${currentUser.username.uppercase()}",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    val initials = currentUser.username.take(2).uppercase()
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Sidebar Screen Tabs
            val items = listOf(
                Triple(ActiveScreen.POS, "Point of Sale", Icons.Default.ShoppingCart),
                Triple(ActiveScreen.INVENTORY, "Inventory", Icons.Default.Inventory),
                Triple(ActiveScreen.REPORTS, "Reports", Icons.AutoMirrored.Filled.TrendingUp),
                Triple(ActiveScreen.USER_MGMT, "Operators", Icons.Default.Group),
                Triple(ActiveScreen.AUDIT_LOGS, "Audit Logs", Icons.AutoMirrored.Filled.ListAlt)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items.forEach { (scr, name, icon) ->
                    val isLockedForCashier = currentUser.role == UserRole.CASHIER && scr != ActiveScreen.POS
                    val isSelected = activeScreen == scr

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = !isLockedForCashier) { viewModel.setScreen(scr) },
                        color = when {
                            isLockedForCashier -> Color.Transparent
                            isSelected -> MaterialTheme.colorScheme.primary
                            else -> Color.Transparent
                        },
                        tonalElevation = if (isSelected) 4.dp else 0.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = name,
                                tint = when {
                                    isLockedForCashier -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = name,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp,
                                color = when {
                                    isLockedForCashier -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )

                            if (isLockedForCashier) {
                                Spacer(modifier = Modifier.weight(1f))
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Secured",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Power off button to switch operator or shut POS down
            Button(
                onClick = { viewModel.logout() },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("logout_button"),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PowerSettingsNew,
                    contentDescription = "Log Out",
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Operator Logout",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }

        VerticalDivider(color = MaterialTheme.colorScheme.outline)

        // MIDDLE CONTENT AND CART SIDEBAR VIEW
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Main Panel Workspace (Switched Screens)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    when (activeScreen) {
                        ActiveScreen.POS -> PosPanel(viewModel = viewModel)
                        ActiveScreen.INVENTORY -> InventoryPanel(viewModel = viewModel)
                        ActiveScreen.REPORTS -> ReportsPanel(viewModel = viewModel)
                        ActiveScreen.USER_MGMT -> UsersPanel(viewModel = viewModel)
                        ActiveScreen.AUDIT_LOGS -> AuditLogsPanel(viewModel = viewModel)
                    }
                }

                // If currently shopping on POS panel, render active checkout panel on the right (Static visible layout)
                if (activeScreen == ActiveScreen.POS) {
                    VerticalDivider(color = MaterialTheme.colorScheme.outline)
                    CheckoutCartPanel(viewModel = viewModel)
                }
            }
        }
    }
}

// ==========================================
// 3. MODULE PANE: POINT OF SALE WORKSPACE
// ==========================================
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PosPanel(viewModel: DigiPosViewModel) {
    val allProducts by viewModel.allProducts.collectAsStateWithLifecycle()
    val searchQuery by viewModel.posSearchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()

    var manualBarcodeText by remember { mutableStateOf("") }
    val context = LocalContext.current

    // Filters implementation
    val filteredProducts = allProducts.filter { prod ->
        val matchesQuery = prod.name.contains(searchQuery, ignoreCase = true) ||
                prod.barcode.contains(searchQuery, ignoreCase = true) ||
                prod.sku.contains(searchQuery, ignoreCase = true)
        val matchesCategory = selectedCategory == "All" || prod.category == selectedCategory
        matchesQuery && matchesCategory
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        // TOP CONTROLS ROW (Search & Simulated Barcode Input)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Search Input Block
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setPosQuery(it) },
                placeholder = { Text("Search product name, SKU or barcode...", fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Default.Search, "Search Icon", modifier = Modifier.size(18.dp)) },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("pos_search_input"),
                singleLine = true,
                shape = RoundedCornerShape(8.dp)
            )

            Spacer(modifier = Modifier.width(10.dp))

            // Simulated Scan Input barcode for rapid keyboard attachment or barcode scanner simulation on tablet
            OutlinedTextField(
                value = manualBarcodeText,
                onValueChange = { manualBarcodeText = it },
                label = { Text("Simulate Laser Scanner Barcode", fontSize = 10.sp) },
                singleLine = true,
                modifier = Modifier
                    .width(220.dp)
                    .height(52.dp),
                shape = RoundedCornerShape(8.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                trailingIcon = {
                    IconButton(
                        onClick = {
                            val code = manualBarcodeText.trim()
                            if (code.isNotEmpty()) {
                                val match = allProducts.find { it.barcode == code }
                                if (match != null) {
                                    viewModel.addToCart(match)
                                    Toast.makeText(context, "Added: ${match.name}", Toast.LENGTH_SHORT).show()
                                    manualBarcodeText = ""
                                } else {
                                    Toast.makeText(context, "Product barcode $code not found", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Simulate Scan Add",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        }

        // CATEGORIES CHIPS ROW
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            categories.forEach { cat ->
                val isSelected = selectedCategory == cat
                Button(
                    onClick = { viewModel.setCategoryFilter(cat) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp).testTag("category_chip_$cat")
                ) {
                    Text(text = cat, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // MAIN PRODUCT GRID SECT
        if (filteredProducts.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.SearchOff,
                        contentDescription = "No products found icon",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No matching items found in local catalog",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Change filters or add products in Inventory tab.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredProducts) { item ->
                    val isOutOfStock = item.stockQuantity <= 0
                    val isLowStock = !isOutOfStock && item.stockQuantity <= item.lowStockThreshold

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isOutOfStock) { viewModel.addToCart(item) },
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isLowStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // High Density Top Section (Emoji Box + Stock Level Badge)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                // Emoji container
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(
                                            color = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFF0F0F3),
                                            shape = RoundedCornerShape(8.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = getProductEmoji(item),
                                        fontSize = 18.sp
                                    )
                                }

                                // Stock standard/warning pills
                                val badgeBgColor = when {
                                    isOutOfStock -> Color(0xFFFEE2E2)
                                    isLowStock -> Color(0xFFFFEDD5)
                                    else -> Color(0xFFDCFCE7)
                                }
                                val badgeTextColor = when {
                                    isOutOfStock -> Color(0xFF991B1B)
                                    isLowStock -> Color(0xFF9A3412)
                                    else -> Color(0xFF166534)
                                }
                                val badgeLabel = when {
                                    isOutOfStock -> "0 Left"
                                    else -> "${item.stockQuantity} Left"
                                }

                                Box(
                                    modifier = Modifier
                                        .background(badgeBgColor, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = badgeLabel,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeTextColor
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Name
                            Text(
                                text = item.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            // SKU
                            Text(
                                text = "SKU: ${item.sku}",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            // Price banner primary
                            Text(
                                text = "USD $${"%.2f".format(item.sellingPrice)}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 4. POS ACTIVE CART PANEL VIEW (RIGHT 40%)
// ==========================================
@Composable
fun CheckoutCartPanel(viewModel: DigiPosViewModel) {
    val cartItems by viewModel.cart.collectAsStateWithLifecycle()
    val subtotal by viewModel.cartSubtotal.collectAsStateWithLifecycle()
    val discount by viewModel.cartDiscount.collectAsStateWithLifecycle()
    val total by viewModel.cartTotal.collectAsStateWithLifecycle()
    val showCheckoutDialog by viewModel.showCheckoutDialog.collectAsStateWithLifecycle()

    var showDiscountField by remember { mutableStateOf(false) }
    var discountInputText by remember { mutableStateOf("") }

    if (showCheckoutDialog) {
        CheckoutConfirmationDialog(viewModel = viewModel)
    }

    Column(
        modifier = Modifier
            .width(360.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(14.dp)
    ) {
        // CART HEADER
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ShoppingCart,
                contentDescription = "Cart",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Shopping Cart",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            Spacer(modifier = Modifier.weight(1f))
            Badge(containerColor = MaterialTheme.colorScheme.primary) {
                Text(
                    text = "${cartItems.sumOf { it.quantity }} items",
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        // CART LIST COMPONENT
        if (cartItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.ShoppingBag,
                        contentDescription = "Empty",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Active Cart is empty",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        fontSize = 13.sp
                    )
                    Text(
                        "Tap products on the left to add items.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(cartItems) { cartItem ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1.5f)) {
                                Text(
                                    text = cartItem.product.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1
                                )
                                Text(
                                    text = "USD $${"%.2f".format(cartItem.product.sellingPrice)} each",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Quantitative modifiers (+ / - buttons)
                            Row(
                                modifier = Modifier.weight(1.2f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(
                                            MaterialTheme.colorScheme.surfaceVariant,
                                            CircleShape
                                        )
                                        .clickable { viewModel.decrementInCart(cartItem.product) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("-", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                }

                                Text(
                                    text = cartItem.quantity.toString(),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                )

                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(
                                            MaterialTheme.colorScheme.surfaceVariant,
                                            CircleShape
                                        )
                                        .clickable { viewModel.addToCart(cartItem.product) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("+", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // Subtotal action items
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "USD $${"%.2f".format(cartItem.product.sellingPrice * cartItem.quantity)}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                IconButton(
                                    onClick = { viewModel.removeFromCart(cartItem.product) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Remove From Cart",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // CALCULATIONS PANEL BLOCK
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    MaterialTheme.colorScheme.surface,
                    RoundedCornerShape(12.dp)
                )
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outline,
                    RoundedCornerShape(12.dp)
                )
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Subtotal",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "USD $${"%.2f".format(subtotal)}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Action: Toggle Discount Drawer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { showDiscountField = !showDiscountField }
                ) {
                    Text(
                        text = "Discount (USD)",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (showDiscountField) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = "Toggle discount",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Text(
                    text = "- USD $${"%.2f".format(discount)}",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                )
            }

            if (showDiscountField) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = discountInputText,
                        onValueChange = { discountInputText = it },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        placeholder = { Text("0.00", fontSize = 11.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Button(
                        onClick = {
                            val v = discountInputText.toDoubleOrNull() ?: 0.0
                            viewModel.updateCartDiscount(v)
                            showDiscountField = false
                        },
                        modifier = Modifier.height(44.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Apply", fontSize = 11.sp)
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                modifier = Modifier.padding(vertical = 10.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TOTAL USD",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "USD $${"%.2f".format(total)}",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // CHECKOUT & CLEAR CART TAB FOOTER
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { viewModel.clearCart() },
                enabled = cartItems.isNotEmpty(),
                modifier = Modifier
                    .weight(0.8f)
                    .height(48.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Clear Cart", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = { viewModel.openCheckout() },
                enabled = cartItems.isNotEmpty(),
                modifier = Modifier
                    .weight(1.5f)
                    .height(48.dp)
                    .testTag("checkout_button"),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Wallet,
                    contentDescription = "Pay",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("PROCEED USD $${"%.2f".format(total)}", fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

// ==========================================
// 5. DIALOG: CHECKOUT & PAYMENT METHOD SELECT
// ==========================================
@Composable
fun CheckoutConfirmationDialog(viewModel: DigiPosViewModel) {
    val total by viewModel.cartTotal.collectAsStateWithLifecycle()
    val payMethod by viewModel.paymentMethod.collectAsStateWithLifecycle()
    val cashReceived by viewModel.cashReceived.collectAsStateWithLifecycle()
    val changeDue by viewModel.changeDue.collectAsStateWithLifecycle()

    var ecocashRefText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { viewModel.closeCheckout() },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Payments,
                    contentDescription = "Checkout",
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("DigiPOS Checkout Terminal", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(modifier = Modifier.width(420.dp)) {
                Text(
                    text = "Select Payment Option:",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // USD CASH OPTION CARD
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(72.dp)
                            .clickable { viewModel.setPaymentMethod("CASH") },
                        colors = CardDefaults.cardColors(
                            containerColor = if (payMethod == "CASH") MaterialTheme.colorScheme.primary.copy(
                                alpha = 0.15f
                            )
                            else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        border = BorderStroke(
                            width = 2.dp,
                            color = if (payMethod == "CASH") MaterialTheme.colorScheme.primary else Color.Transparent
                        )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AttachMoney,
                                contentDescription = "Cash pay",
                                tint = if (payMethod == "CASH") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Text("USD CASH", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                        }
                    }

                    // ECOCASH MOBILE MONEY CARD
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(72.dp)
                            .clickable { viewModel.setPaymentMethod("ECOCASH") },
                        colors = CardDefaults.cardColors(
                            containerColor = if (payMethod == "ECOCASH") EcoCashBlue.copy(alpha = 0.15f)
                            else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        border = BorderStroke(
                            width = 2.dp,
                            color = if (payMethod == "ECOCASH") EcoCashBlue else Color.Transparent
                        )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Smartphone,
                                contentDescription = "EcoCash payment icon",
                                tint = if (payMethod == "ECOCASH") EcoCashBlue else MaterialTheme.colorScheme.onSurface
                            )
                            Text("ECOCASH ZW", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Conditionally render Payment Method UI forms
                if (payMethod == "CASH") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Quick tender buttons row (Common US bills)
                        Text(
                            "Quick Tender USD Buttons",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val bills = listOf(5.0, 10.0, 20.0, 50.0, 100.0)
                            bills.forEach { bill ->
                                val active = bill >= total
                                SuggestionChip(
                                    onClick = { viewModel.setCashReceived(bill.toString()) },
                                    label = { Text("$$bill", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                    colors = SuggestionChipDefaults.suggestionChipColors(
                                        labelColor = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = cashReceived,
                            onValueChange = { viewModel.setCashReceived(it) },
                            label = { Text("Cash Received (USD)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cash_received_input"),
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Transaction details calculation card
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            PaddingValues(12.dp)
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Payment Amount Required:", fontSize = 12.sp)
                                    Text("USD $${"%.2f".format(total)}", fontWeight = FontWeight.Bold)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Payment Amount Provided:", fontSize = 12.sp)
                                    val prov = cashReceived.toDoubleOrNull() ?: 0.0
                                    Text("USD $${"%.2f".format(prov)}", fontWeight = FontWeight.Bold)
                                }
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "CHANGE DUE BACK",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        "USD $${"%.2f".format(changeDue)}",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 18.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // EcoCash workflow
                    Card(
                        colors = CardDefaults.cardColors(containerColor = EcoCashBlue.copy(alpha = 0.12f)),
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, EcoCashBlue)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "EcoCash Mobile Merchant Settlement",
                                fontWeight = FontWeight.Bold,
                                color = EcoCashBlue,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "1. Initiate matching USD charge of $${"%.2f".format(total)} via Merchant USSD Terminal.\n" +
                                        "2. Verify payment notification code on the secure terminal device before saving sale\n" +
                                        "3. Add reference number below to log transaction audit trail.",
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = ecocashRefText,
                        onValueChange = { ecocashRefText = it },
                        label = { Text("EcoCash Reference Code (Option)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            }
        },
        confirmButton = {
            val received = cashReceived.toDoubleOrNull() ?: 0.0
            val valid = payMethod == "ECOCASH" || received >= total

            Button(
                onClick = { viewModel.completeTransaction() },
                enabled = valid,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (payMethod == "ECOCASH") EcoCashBlue else MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("dialog_pay_button")
            ) {
                Text("CONFIRM PAYMENT", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = { viewModel.closeCheckout() }) {
                Text("CANCEL", color = MaterialTheme.colorScheme.error)
            }
        }
    )
}

// ==========================================
// 6. OVERLAY PANEL: COMPILED RECEIPT PREVIEW
// ==========================================
@Composable
fun ReceiptDialog(receipt: ReceiptModel, viewModel: DigiPosViewModel) {
    val textReceipt = viewModel.getReceiptWhatsAppText(receipt)
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = { viewModel.dismissReceipt() },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Success",
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Sale Complete!", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .width(420.dp)
                    .wrapContentHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Digital EscPOS Receipt Preview:",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                )

                // Render thermal receipt representation using monospace code fonts
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFAF7F2)),
                    border = BorderStroke(1.dp, Color(0xFFD4CBBB)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(290.dp)
                ) {
                    Box(modifier = Modifier.padding(12.dp)) {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            item {
                                Text(
                                    text = textReceipt,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = Color.Black,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    // Simulated Bluetooth Print Toasts
                    Toast
                        .makeText(
                            context,
                            "Connecting to Bluetooth ESC/POS Thermal Printer...",
                            Toast.LENGTH_SHORT
                        )
                        .show()
                },
                modifier = Modifier.testTag("receipt_print_button"),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.Print, "Print")
                Spacer(modifier = Modifier.width(6.dp))
                Text("Print (BT Thermal)")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Share to WhatsApp
                OutlinedButton(
                    onClick = {
                        val sendIntent: Intent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, textReceipt)
                            type = "text/plain"
                        }
                        val shareIntent = Intent.createChooser(sendIntent, "Share Receipt")
                        context.startActivity(shareIntent)
                    },
                    modifier = Modifier.testTag("receipt_share_button"),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Share, "Share", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("WhatsApp Share")
                }

                FilledTonalButton(
                    onClick = { viewModel.dismissReceipt() },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("receipt_done_button")
                ) {
                    Text("NEW SALE", fontWeight = FontWeight.Bold)
                }
            }
        }
    )
}

// ==========================================
// 7. MODULE PANE: INVENTORY OPERATIONS
// ==========================================
@Composable
fun InventoryPanel(viewModel: DigiPosViewModel) {
    val allProducts by viewModel.allProducts.collectAsStateWithLifecycle()
    val searchQuery by viewModel.inventorySearchQuery.collectAsStateWithLifecycle()

    var editingProduct by remember { mutableStateOf<Product?>(null) }

    // Forms fields states
    var barcode by remember { mutableStateOf("") }
    var sku by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var costPrice by remember { mutableStateOf("") }
    var sellingPrice by remember { mutableStateOf("") }
    var stockQty by remember { mutableStateOf("") }
    var lowThreshold by remember { mutableStateOf("5") }

    // Synchronize Form if edit action triggers
    LaunchedEffect(editingProduct) {
        if (editingProduct != null) {
            barcode = editingProduct!!.barcode
            sku = editingProduct!!.sku
            name = editingProduct!!.name
            category = editingProduct!!.category
            costPrice = editingProduct!!.costPrice.toString()
            sellingPrice = editingProduct!!.sellingPrice.toString()
            stockQty = editingProduct!!.stockQuantity.toString()
            lowThreshold = editingProduct!!.lowStockThreshold.toString()
        } else {
            barcode = ""
            sku = ""
            name = ""
            category = ""
            costPrice = ""
            sellingPrice = ""
            stockQty = ""
            lowThreshold = "5"
        }
    }

    val filteredProducts = allProducts.filter {
        it.name.contains(searchQuery, ignoreCase = true) ||
                it.barcode.contains(searchQuery, ignoreCase = true) ||
                it.sku.contains(searchQuery, ignoreCase = true)
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Left Column: Catalog Table rows (60% Width)
        Column(
            modifier = Modifier
                .weight(1.4f)
                .fillMaxHeight()
        ) {
            Text(
                "Inventory Stock Register",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                modifier = Modifier.padding(bottom = 6.dp)
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setInventoryQuery(it) },
                placeholder = { Text("Filter stock registry by barcode / SKU / name...", fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Default.FilterList, "Filter Icon", modifier = Modifier.size(18.dp)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .testTag("inventory_search_input"),
                singleLine = true,
                shape = RoundedCornerShape(8.dp)
            )

            // Table Rows Column
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline,
                        RoundedCornerShape(8.dp)
                    )
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
            ) {
                items(filteredProducts) { prod ->
                    val isLow = prod.stockQuantity <= prod.lowStockThreshold
                    val isOut = prod.stockQuantity <= 0

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { editingProduct = prod }
                            .background(
                                if (editingProduct?.barcode == prod.barcode) MaterialTheme.colorScheme.primary.copy(
                                    alpha = 0.12f
                                )
                                else Color.Transparent
                            )
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1.8f)) {
                            Text(
                                text = prod.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "SKU: ${prod.sku} | Barcode: ${prod.barcode}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            // Alert triggers in pill layout (Offline Rules)
                            if (isOut) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .background(
                                            MaterialTheme.colorScheme.error,
                                            RoundedCornerShape(4.dp)
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        "OUT OF STOCK",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onError
                                    )
                                }
                            } else if (isLow) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .background(CoralWarning.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        "LOW STOCK ALERT (Threshold ${prod.lowStockThreshold})",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CoralWarning
                                    )
                                }
                            }
                        }

                        // Cost Price / Profit calculation display helper
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "Cost: $${"%.2f".format(prod.costPrice)}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "Sell: $${"%.2f".format(prod.sellingPrice)}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Stock indicators section
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { viewModel.adjustProductStock(prod, -1) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Remove,
                                        "Reduce",
                                        modifier = Modifier.size(14.dp)
                                    )
                                }

                                Text(
                                    text = "${prod.stockQuantity}",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 15.sp,
                                    color = if (isLow) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )

                                IconButton(
                                    onClick = { viewModel.adjustProductStock(prod, 5) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Add,
                                        "Increment",
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(
                                "Stock Value: $${"%.2f".format(prod.sellingPrice * prod.stockQuantity)}",
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                }
            }
        }

        // Right Column: Product CRUD Editing Form (40% Width)
        Card(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Text(
                    text = if (editingProduct == null) "Create New Product" else "Edit Core Product",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = barcode,
                            onValueChange = { barcode = it },
                            label = { Text("Barcode / EAN") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("form_barcode_input"),
                            singleLine = true,
                            enabled = editingProduct == null, // Lock barcode identifier
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = sku,
                            onValueChange = { sku = it },
                            label = { Text("SKU Designation") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("form_sku_input"),
                            singleLine = true
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Product Display Name") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("form_name_input"),
                            singleLine = true
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = category,
                            onValueChange = { category = it },
                            label = { Text("Department / Category") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("form_category_input"),
                            singleLine = true
                        )
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = costPrice,
                                onValueChange = { costPrice = it },
                                label = { Text("Cost USD ($)") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("form_cost_input"),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                            )
                            OutlinedTextField(
                                value = sellingPrice,
                                onValueChange = { sellingPrice = it },
                                label = { Text("Sell USD ($)") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("form_selling_input"),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                            )
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = stockQty,
                                onValueChange = { stockQty = it },
                                label = { Text("Stock Level") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("form_stock_input"),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            OutlinedTextField(
                                value = lowThreshold,
                                onValueChange = { lowThreshold = it },
                                label = { Text("Low Stock Limit") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("form_threshold_input"),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // SAVE & DELETE OPERATIONS PANELS
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = {
                            val c = costPrice.toDoubleOrNull() ?: 0.0
                            val s = sellingPrice.toDoubleOrNull() ?: 0.0
                            val q = stockQty.toIntOrNull() ?: 0
                            val t = lowThreshold.toIntOrNull() ?: 5

                            if (barcode.trim().isNotEmpty() && name.trim().isNotEmpty()) {
                                viewModel.saveProduct(barcode, sku, name, category, c, s, q, t)
                                editingProduct = null
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("form_save_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Save, "Save")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("SAVE PRODUCT", fontWeight = FontWeight.Bold)
                    }

                    if (editingProduct != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { editingProduct = null },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("CANCEL")
                            }

                            Button(
                                onClick = {
                                    viewModel.deleteProduct(editingProduct!!)
                                    editingProduct = null
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                ),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(44.dp)
                                    .testTag("form_delete_button"),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.DeleteOutline, "Delete")
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("DELETE")
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 8. MODULE PANE: REPORTING & ANALYTICS WIDGETS
// ==========================================
@Composable
fun ReportsPanel(viewModel: DigiPosViewModel) {
    val transactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val allProducts by viewModel.allProducts.collectAsStateWithLifecycle()
    val lowStockCount by viewModel.lowStockProducts.collectAsStateWithLifecycle()

    val totalTurnover = transactions.sumOf { it.total }
    val cashSales = transactions.filter { it.paymentMethod == "CASH" }.sumOf { it.total }
    val ecocashSales = transactions.filter { it.paymentMethod == "ECOCASH" }.sumOf { it.total }
    val totalDiscountGained = transactions.sumOf { it.discount }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                "Executive Management Reports",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }

        // STATS ROW WIDGETS
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Today Turnovers block
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            "Total Turnover (USD)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            "$${"%.2f".format(totalTurnover)}",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // CASH SALES TALLY
                Card(modifier = Modifier.weight(0.8f)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            "Cash Settlement",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "$${"%.2f".format(cashSales)}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // ECOCASH SALES TALLY
                Card(modifier = Modifier.weight(0.8f)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            "EcoCash Settlement",
                            fontSize = 11.sp,
                            color = EcoCashBlue,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "$${"%.2f".format(ecocashSales)}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = EcoCashBlue
                        )
                    }
                }

                // LOW STOCK ALERTS CARDCOUNT
                Card(
                    modifier = Modifier.weight(0.6f),
                    colors = CardDefaults.cardColors(
                        containerColor = if (lowStockCount.isNotEmpty()) MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            "Low Stock Alerts",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (lowStockCount.isNotEmpty()) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "${lowStockCount.size} items",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (lowStockCount.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // CUSTOM VECTOR BAR GRAPH (DAILY SALES SPREAD) DRAWN ON CANVAS
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                ) {
                    Text(
                        "Sales Volume Historical Analytics (Last 10 Sales Transactions)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    if (transactions.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No sales data available of canvas graphics mapping yet.", fontSize = 12.sp)
                        }
                    } else {
                        // Gather latest 10 sales
                        val recentTransactions = transactions.take(10).reversed()
                        val maxTotal = recentTransactions.maxOf { it.total }.coerceAtLeast(10.0)

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            val canvasWidth = size.width
                            val canvasHeight = size.height

                            val paddingLeft = 40f
                            val paddingBottom = 40f
                            val graphWidth = canvasWidth - paddingLeft - 20f
                            val graphHeight = canvasHeight - paddingBottom - 10f

                            // Draw basic chart axis
                            drawLine(
                                color = Color.Gray,
                                start = Offset(paddingLeft, 10f),
                                end = Offset(paddingLeft, canvasHeight - paddingBottom),
                                strokeWidth = 1.5.dp.toPx()
                            )
                            drawLine(
                                color = Color.Gray,
                                start = Offset(paddingLeft, canvasHeight - paddingBottom),
                                end = Offset(canvasWidth - 10f, canvasHeight - paddingBottom),
                                strokeWidth = 1.5.dp.toPx()
                            )

                            // Render bars
                            val barCount = recentTransactions.size
                            val spacing = graphWidth / barCount
                            val barWidth = spacing * 0.6f

                            for (i in 0 until barCount) {
                                val tx = recentTransactions[i]
                                val barHeight = (tx.total / maxTotal) * graphHeight
                                val xPos = paddingLeft + (i * spacing) + (spacing - barWidth) / 2
                                val yPos = canvasHeight - paddingBottom - barHeight

                                // Render nice rounded top bar matching primary Theme (with gradient!)
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(EmeraldPrimary, EmeraldSecondary)
                                    ),
                                    topLeft = Offset(xPos, yPos.toFloat()),
                                    size = Size(barWidth, barHeight.toFloat()),
                                    cornerRadius = CornerRadius(8f, 8f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // HISTORICAL SALES TRANSACTION LOGS TABLE
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Text(
                        "Recent Sales Logs (Offline Historical Index)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )

                    if (transactions.isEmpty()) {
                        Text(
                            "No sales logs logged on-device yet.",
                            fontSize = 12.sp,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        val sdf = SimpleDateFormat("HH:mm • yyyy-MM-dd", Locale.getDefault())
                        transactions.take(20).forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "TX Ref: ${item.id}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "Cashier: ${item.cashierName} • ${sdf.format(Date(item.timestamp))}",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                if (item.paymentMethod == "CASH") MaterialTheme.colorScheme.primary.copy(
                                                    alpha = 0.12f
                                                )
                                                else EcoCashBlue.copy(alpha = 0.12f),
                                                RoundedCornerShape(4.dp)
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            item.paymentMethod,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (item.paymentMethod == "CASH") MaterialTheme.colorScheme.primary else EcoCashBlue
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Text(
                                        text = "USD $${"%.2f".format(item.total)}",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 9. MODULE PANE: OPERATOR MANAGEMENT (User Control)
// ==========================================
@Composable
fun UsersPanel(viewModel: DigiPosViewModel) {
    val users by viewModel.allUsers.collectAsStateWithLifecycle()

    var newUsername by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var newRole by remember { mutableStateOf(UserRole.CASHIER) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Left Panel Card: Operator listing (55% Width)
        Column(
            modifier = Modifier
                .weight(1.2f)
                .fillMaxHeight()
        ) {
            Text(
                "Secure POS Operators Panel",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline,
                        RoundedCornerShape(8.dp)
                    )
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.1f))
            ) {
                items(users) { usr ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (usr.role == UserRole.MANAGER) Icons.Default.AdminPanelSettings else Icons.Default.Person,
                                    contentDescription = "Role icon",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = usr.username,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "Role: ${usr.role.name}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Prevent self-deletion of 'admin' to avoid bricking system
                        if (usr.username != "admin") {
                            IconButton(onClick = { viewModel.deleteUser(usr) }) {
                                Icon(
                                    imageVector = Icons.Default.DeleteSweep,
                                    contentDescription = "Delete Operator Profile",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                }
            }
        }

        // Right Panel Card: User Creation Form (45% Width)
        Card(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Text(
                    "Generate Secure Operator Profile",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                OutlinedTextField(
                    value = newUsername,
                    onValueChange = { newUsername = it },
                    label = { Text("Operator Username") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("form_user_name_input"),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = newPin,
                    onValueChange = { newPin = it.filter { ch -> ch.isDigit() } },
                    label = { Text("4-Digit Access PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("form_user_pin_input"),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    "Assign Operator Role:",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { newRole = UserRole.CASHIER }
                    ) {
                        RadioButton(
                            selected = newRole == UserRole.CASHIER,
                            onClick = { newRole = UserRole.CASHIER }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("CASHIER (No access to Reports/Inventory)", fontSize = 11.sp)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { newRole = UserRole.MANAGER }
                    ) {
                        RadioButton(
                            selected = newRole == UserRole.MANAGER,
                            onClick = { newRole = UserRole.MANAGER }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("MANAGER (Full administrative privileges)", fontSize = 11.sp)
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Button(
                    onClick = {
                        if (newUsername.trim().isNotEmpty() && newPin.length == 4) {
                            viewModel.addNewUser(newUsername, newPin, newRole)
                            newUsername = ""
                            newPin = ""
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("form_user_add_button"),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.PersonAdd, "Add")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("GENERATE OPERATOR", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ==========================================
// 10. MODULE PANE: COMPLIANCE AUDIT TRAILS
// ==========================================
@Composable
fun AuditLogsPanel(viewModel: DigiPosViewModel) {
    val logs by viewModel.auditLogs.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "Store Compliance Audit Trails",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp
                )
                Text(
                    "Chronological record of local POS events & operations",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Badge(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                Text(
                    "Logs Cached Offline",
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Grid details log columns setup
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            if (logs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No audit log operations captured yet.")
                }
            } else {
                val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(logs) { log ->
                        val dotColor = when (log.actionName) {
                            "SECURITY_VIOLATION", "USER_DEL", "PRODUCT_DEL" -> MaterialTheme.colorScheme.error
                            "TRANSACTION_COMPLETE" -> MaterialTheme.colorScheme.primary
                            "STOCK_ADJUST" -> AmberPending
                            else -> EcoCashBlue
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Status Dot Indication
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1.5f)) {
                                Text(
                                    text = log.details,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )

                                Spacer(modifier = Modifier.height(2.dp))

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${log.actionName} • Op: ${log.userOperator} • ",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = sdf.format(Date(log.timestamp)),
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    }
                }
            }
        }
    }
}
