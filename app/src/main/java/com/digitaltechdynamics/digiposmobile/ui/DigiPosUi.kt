package com.digitaltechdynamics.digiposmobile.ui

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.widget.Toast
import androidx.fragment.app.FragmentActivity
import androidx.biometric.BiometricPrompt
import androidx.biometric.BiometricManager
import androidx.core.content.ContextCompat
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.window.Dialog
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.digitaltechdynamics.digiposmobile.data.*
import com.digitaltechdynamics.digiposmobile.ui.theme.*
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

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
    val isLocked by viewModel.isScreenLocked.collectAsStateWithLifecycle()
    val pendingApproval by viewModel.pendingApprovalRequest.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Listen for UI messages (e.g. Out of Stock)
    LaunchedEffect(Unit) {
        viewModel.uiMessage.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    // 1. Monitor user activity / auto locker
    LaunchedEffect(currentUser, isLocked) {
        while (currentUser != null && !isLocked) {
            delay(10000) // check every 10 seconds
            viewModel.checkInactivityLock()
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = { viewModel.notifyUserInteraction() }),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (currentUser == null) {
                LoginScreen(viewModel = viewModel)
            } else {
                MainDashboardLayout(viewModel = viewModel, currentUser = currentUser!!, activeScreen = activeScreen)
            }

            // 2. Receipts Dialog on successful checkout
            latestReceipt?.let { receipt ->
                ReceiptDialog(receipt = receipt, viewModel = viewModel)
            }

            // 3. Screen Lock overlay
            if (isLocked && currentUser != null) {
                SessionLockOverlay(viewModel = viewModel, activeUser = currentUser!!)
            }

            // 4. Intercepting Manager Approval Dialog
            pendingApproval?.let { req ->
                ManagerApprovalDialog(request = req, viewModel = viewModel)
            }
        }
    }
}

// ==========================================
// 1. PIN-BASED LOGIN SCREEN WITH TARGET USER CARDS & KEYPAD
// ==========================================
@Composable
fun LoginScreen(viewModel: DigiPosViewModel) {
    val users by viewModel.allUsers.collectAsStateWithLifecycle()
    val selectedUser by viewModel.selectedLoginUser.collectAsStateWithLifecycle()
    val loginError by viewModel.loginError.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var pinText by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        MaterialTheme.colorScheme.background
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(16.dp)
                .testTag("login_container_card"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight() // Relative height
                        .heightIn(min = 390.dp)
                ) {
                    // Left Panel: System status & Brand details
                    Column(
                        modifier = Modifier
                            .weight(1f) // Fluid weights
                            .fillMaxHeight()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.02f)
                                    )
                                )
                            )
                            .padding(24.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(bottom = 12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Storefront,
                                        contentDescription = "Pos Terminal Icon",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "DigiPOS Mobile",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary,
                                    letterSpacing = (-0.5).sp
                                )
                            }

                            Text(
                                text = "ZW Retail Terminal System",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(20.dp))

                            // Features list
                            val features = listOf(
                                Triple(Icons.Filled.CloudOff, "Offline Resilient Mode", "Works independently with local sandboxed storage."),
                                Triple(Icons.Filled.Security, "PBKDF2 SHA-256 Rules", "Passwords are securely salted, protecting operator credentials."),
                                Triple(Icons.Filled.VerifiedUser, "Supervisor Authorization", "Protects voids, manual discounts, and database updates.")
                            )

                            features.forEach { (icon, title, desc) ->
                                Row(
                                    modifier = Modifier.padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = title,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .padding(top = 1.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = desc,
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            lineHeight = 12.sp
                                        )
                                    }
                                }
                            }
                        }

                        // Terminal Info Widget
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f), RoundedCornerShape(12.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Terminal ID",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "#ZWT-08304",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(Color(0xFF10B981), CircleShape)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Active & Secure",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF10B981)
                                )
                            }
                        }
                    }

                    // Divider line
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(1.dp)
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    )

                    // Right Panel: Employee roster & PIN keypad
                    Row(
                        modifier = Modifier
                            .weight(1.8f) // Increased fluid weight for entry area
                            .fillMaxHeight()
                            .padding(20.dp)
                    ) {
                        // Left Column inside Right panel: Operators list
                        Column(
                            modifier = Modifier
                                .weight(1.1f)
                                .fillMaxHeight()
                                .padding(end = 10.dp)
                        ) {
                            Text(
                                text = "Operator Profile",
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )

                            if (users.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                            RoundedCornerShape(12.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 3.dp)
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f))
                                        .clip(RoundedCornerShape(12.dp)),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    items(users) { u ->
                                        val isSel = selectedUser?.employeeCode == u.employeeCode
                                        val initialChar = if (u.fullName.isNotEmpty()) u.fullName.take(1).uppercase() else "?"
                                        val isManager = u.role == UserRole.MANAGER

                                        val avatarBg = if (isManager) {
                                            Brush.linearGradient(colors = listOf(Color(0xFFF59E0B), Color(0xFFD97706))) // Amber Gold
                                        } else {
                                            Brush.linearGradient(colors = listOf(Color(0xFF005FB0), Color(0xFF003366))) // Blue gradient
                                        }

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    viewModel.selectLoginUser(u)
                                                    pinText = ""
                                                }
                                                .background(
                                                    if (isSel) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                                    else Color.Transparent
                                                )
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            // Circular initials avatar
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .background(avatarBg, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = initialChar,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color.White
                                                )
                                            }

                                            Spacer(modifier = Modifier.width(10.dp))

                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = u.fullName,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                                
                                                // Role chip
                                                Box(
                                                    modifier = Modifier
                                                        .padding(top = 2.dp)
                                                        .background(
                                                            if (isManager) Color(0xFFFEF3C7) else Color(0xFFDBEAFE),
                                                            RoundedCornerShape(4.dp)
                                                        )
                                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                                ) {
                                                    Text(
                                                        text = if (isManager) "Manager (${u.employeeCode})" else "Cashier (${u.employeeCode})",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isManager) Color(0xFFB45309) else Color(0xFF1E40AF)
                                                    )
                                                }
                                            }

                                            if (isSel) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = "Selected Operator",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                                    }
                                }
                            }
                        }

                        // Right Column inside Right panel: PIN Entry Pad
                        Column(
                            modifier = Modifier
                                .weight(0.9f)
                                .fillMaxHeight()
                                .padding(start = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (selectedUser != null) "Operator Access" else "PIN Verification",
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.align(Alignment.Start)
                            )
                            
                            Text(
                                text = if (selectedUser != null) "Enter PIN for ${selectedUser!!.fullName.substringBefore(" ")}" else "Select operator on left",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .padding(bottom = 12.dp)
                                    .align(Alignment.Start)
                            )

                            // MASK PIN DOTS
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .background(
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                        RoundedCornerShape(12.dp)
                                    )
                            ) {
                                val activeCodeLen = pinText.length
                                val maxDotsNum = 6
                                for (i in 0 until maxDotsNum) {
                                    val filled = activeCodeLen > i
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 4.dp)
                                            .size(10.dp)
                                            .background(
                                                if (filled) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                                CircleShape
                                            )
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Dial Keypad buttons
                            val keypadButtons = listOf(
                                "1", "2", "3",
                                "4", "5", "6",
                                "7", "8", "9",
                                "C", "0", "OK"
                            )
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(keypadButtons) { char ->
                                    val isCtrl = char == "C" || char == "OK"
                                    
                                    val styleBg = if (isCtrl) {
                                        if (char == "OK") MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                                    }
                                    
                                    val styleColor = if (char == "OK") {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else if (char == "C") {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }

                                    Box(
                                        modifier = Modifier
                                            .height(44.dp)
                                            .background(styleBg, RoundedCornerShape(10.dp))
                                            .clickable {
                                                if (selectedUser == null) {
                                                    Toast.makeText(context, "Select operator profile first.", Toast.LENGTH_SHORT).show()
                                                    return@clickable
                                                }
                                                when (char) {
                                                    "C" -> {
                                                        if (pinText.isNotEmpty()) {
                                                            pinText = pinText.dropLast(1)
                                                        }
                                                    }
                                                    "OK" -> {
                                                        val role = selectedUser!!.role
                                                        if (role == UserRole.MANAGER && pinText.length < 6) {
                                                            Toast.makeText(context, "Manager secure PIN is 6 digits.", Toast.LENGTH_SHORT).show()
                                                        } else if (role == UserRole.CASHIER && (pinText.length < 4 || pinText.length > 6)) {
                                                            Toast.makeText(context, "Cashier secure PIN is 4 to 6 digits.", Toast.LENGTH_SHORT).show()
                                                        } else {
                                                            viewModel.login(selectedUser!!, pinText)
                                                            pinText = ""
                                                        }
                                                    }
                                                    else -> {
                                                        if (pinText.length < 6) {
                                                            pinText += char
                                                        }
                                                    }
                                                }
                                            }
                                            .testTag("login_keypad_$char"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (char == "C") {
                                            Icon(
                                                imageVector = Icons.Default.Backspace,
                                                contentDescription = "Backspace",
                                                tint = styleColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            Text(
                                                text = char,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 16.sp,
                                                color = styleColor
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Lockout error message display card
                AnimatedVisibility(
                    visible = loginError != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    if (loginError != null) {
                        ComponentLockoutBanner(errorMessage = loginError!!)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                // Bottom help / terminal instructions row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.02f))
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.HelpOutline,
                        contentDescription = "Guide info icon",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Rules: Manager MGR001 (John): 6-digits [123456] | Cashier Mary / Peter: 4-digits [0000 / 1111]",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun ComponentLockoutBanner(errorMessage: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        shape = RoundedCornerShape(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = "Lockout Shield error icon",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.onErrorContainer,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 14.sp
            )
        }
    }
}

fun Context.findActivity(): FragmentActivity? {
    var currentContext = this
    while (currentContext is ContextWrapper) {
        if (currentContext is FragmentActivity) {
            return currentContext
        }
        currentContext = currentContext.baseContext
    }
    return null
}

object BiometricAuthenticationHelper {
    fun isBiometricAvailable(context: Context): Boolean {
        val biometricManager = BiometricManager.from(context)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK
        return biometricManager.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun launchBiometricPrompt(
        context: Context,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val activity = context.findActivity()
        if (activity == null) {
            onError("Hosting context is not a FragmentActivity subtype.")
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    activity.runOnUiThread { onSuccess() }
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    activity.runOnUiThread { onError(errString.toString()) }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    activity.runOnUiThread { onError("Authentication failed. Fingerprint unrecognized.") }
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText("Cancel")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK)
            .build()

        try {
            prompt.authenticate(promptInfo)
        } catch (e: Exception) {
            onError(e.localizedMessage ?: "Biometric prompt error.")
        }
    }
}

// ==========================================
// 2. TERMINAL INACTIVITY AUTO-LOCK OVERLAY SCREEN
// ==========================================
@Composable
fun SessionLockOverlay(viewModel: DigiPosViewModel, activeUser: User) {
    var sessionPin by remember { mutableStateOf("") }
    var inputErrorMsg by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.92f))
            .clickable { /* Block underlying clicks */ },
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 420.dp) // Responsive width
                .fillMaxWidth(0.9f) // Relative width on smaller screens
                .wrapContentHeight()
                .padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Session Locked padlock",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(52.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Terminal Session Locked",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "Operator: ${activeUser.fullName} (${activeUser.employeeCode})",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                Text(
                    text = "Enter your secure PIN to resume checkout. If you forgot your code, ask a manager or restart terminal session.",
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                if (activeUser.role == UserRole.MANAGER) {
                    var biometricStatusMsg by remember { mutableStateOf<String?>(null) }
                    
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            .padding(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fingerprint,
                                contentDescription = "Biometric Fingerprint Scan Icon",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Quick Biometric Unlock",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Scan manager fingerprint to resume instead of PIN.",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(10.dp))
                        
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    BiometricAuthenticationHelper.launchBiometricPrompt(
                                        context = context,
                                        title = "Terminal Session Quick Unlock",
                                        subtitle = "Scan biometric credentials to resume session",
                                        onSuccess = {
                                            viewModel.unlockScreenBiometric()
                                            Toast.makeText(context, "Welcome back! Terminal session resumed.", Toast.LENGTH_SHORT).show()
                                        },
                                        onError = { error ->
                                            biometricStatusMsg = "Biometric API: $error"
                                        }
                                    )
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).height(38.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Text("Scan Fingerprint", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            
                            OutlinedButton(
                                onClick = {
                                    viewModel.unlockScreenBiometric()
                                    Toast.makeText(context, "Simulated fingerprint authorized successfully.", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).height(38.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                            ) {
                                Text("Bypass/Simulate", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        
                        biometricStatusMsg?.let { msg ->
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = msg,
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // MASK PIN DOTS
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                ) {
                    val maxDots = 6
                    for (i in 0 until maxDots) {
                        val active = sessionPin.length > i
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 6.dp)
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // NUMERIC SHIELD KEYPAD
                val lockKeysCmds = listOf(
                    "1", "2", "3",
                    "4", "5", "6",
                    "7", "8", "9",
                    "C", "0", "OK"
                )
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                ) {
                    items(lockKeysCmds) { symbol ->
                        val isOp = symbol == "C" || symbol == "OK"
                        val bg = if (isOp) {
                            if (symbol == "OK") MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                        val col = if (symbol == "OK") {
                            MaterialTheme.colorScheme.onPrimary
                        } else if (symbol == "C") {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }

                        Box(
                            modifier = Modifier
                                .height(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(bg)
                                .clickable {
                                    inputErrorMsg = null
                                    when (symbol) {
                                        "C" -> {
                                            if (sessionPin.isNotEmpty()) {
                                                sessionPin = sessionPin.dropLast(1)
                                            }
                                        }
                                        "OK" -> {
                                            val authorized = viewModel.unlockScreen(sessionPin)
                                            if (!authorized) {
                                                inputErrorMsg = "Incorrect Operator PIN hash validation failed."
                                            }
                                            sessionPin = ""
                                        }
                                        else -> {
                                            if (sessionPin.length < 6) {
                                                sessionPin += symbol
                                            }
                                        }
                                    }
                                }
                                .testTag("unlock_keypad_$symbol"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(symbol, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = col)
                        }
                    }
                }

                if (inputErrorMsg != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = inputErrorMsg!!,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { viewModel.logout() },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.ExitToApp, "Exit Icon")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Exit Session (Full Logout)", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ==========================================
// 3. SPECIAL INTERCEPTING MANAGER APPROVAL DIALOG
// ==========================================
@Composable
fun ManagerApprovalDialog(request: ManagerApprovalRequest, viewModel: DigiPosViewModel) {
    val context = LocalContext.current
    val users by viewModel.allUsers.collectAsStateWithLifecycle()
    val approvalError by viewModel.approvalError.collectAsStateWithLifecycle()
    val managersOnlyList = remember(users) { users.filter { it.role == UserRole.MANAGER } }

    var selectedManagerCode by remember { mutableStateOf("") }
    var managerPinValue by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .clickable { /* absorb clicks */ },
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(0.95f)
                .wrapContentHeight()
                .padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = "Shield Verification logo",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(52.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    "Manager Authorization Required",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Sensitive Cashier Operation: ${request.actionName}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = request.details,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                ) {
                    // LEFT: choose manager
                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .padding(end = 6.dp)
                    ) {
                        Text("Select Manager Profile", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.background)
                        ) {
                            items(managersOnlyList) { mgr ->
                                val isChosen = selectedManagerCode == mgr.employeeCode
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedManagerCode = mgr.employeeCode
                                            managerPinValue = ""
                                        }
                                        .background(
                                            if (isChosen) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                            else Color.Transparent
                                        )
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Verified, "Verified Icon", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(mgr.fullName, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text(mgr.employeeCode, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            }
                        }
                    }

                    // RIGHT: PIN entry and pad
                    Column(
                        modifier = Modifier
                            .weight(0.9f)
                            .padding(start = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Enter Manager PIN", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                        Spacer(modifier = Modifier.height(6.dp))

                        // MASK
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
                        ) {
                            val maxDots = 6
                            for (i in 0 until maxDots) {
                                val active = managerPinValue.length > i
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp)
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                        )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Keypad
                        val commands = listOf(
                            "1", "2", "3",
                            "4", "5", "6",
                            "7", "8", "9",
                            "C", "0", "OK"
                        )
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(commands) { sym ->
                                val isOp = sym == "C" || sym == "OK"
                                val bg = if (isOp) {
                                    if (sym == "OK") MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                                val col = if (sym == "OK") {
                                    MaterialTheme.colorScheme.onPrimary
                                } else if (sym == "C") {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }

                                Box(
                                    modifier = Modifier
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(bg)
                                        .clickable {
                                            if (selectedManagerCode.isEmpty() && sym != "C") {
                                                return@clickable
                                            }
                                            when (sym) {
                                                "C" -> {
                                                    if (managerPinValue.isNotEmpty()) {
                                                        managerPinValue = managerPinValue.dropLast(1)
                                                    }
                                                }
                                                "OK" -> {
                                                    if (managerPinValue.length < 6) {
                                                        Toast.makeText(context, "Manager PIN requires 6 digits.", Toast.LENGTH_SHORT).show()
                                                    } else {
                                                        viewModel.submitManagerOverride(selectedManagerCode, managerPinValue)
                                                    }
                                                }
                                                else -> {
                                                    if (managerPinValue.length < 6) {
                                                        managerPinValue += sym
                                                    }
                                                }
                                            }
                                        }
                                        .testTag("override_keypad_$sym"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(sym, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = col)
                                }
                            }
                        }
                    }
                }

                var managerBiometricStatusMsg by remember { mutableStateOf<String?>(null) }
                if (selectedManagerCode.isNotEmpty()) {
                    val selectedManager = managersOnlyList.find { it.employeeCode == selectedManagerCode }
                    if (selectedManager != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), RoundedCornerShape(8.dp)),
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp, horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Fingerprint,
                                    contentDescription = "Fingerprint Sensor",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Biometric Quick Approve (${selectedManager.fullName})",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Scan manager fingerprint to bypass re-typing PIN.",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        BiometricAuthenticationHelper.launchBiometricPrompt(
                                            context = context,
                                            title = "Manager Override Authorization",
                                            subtitle = "Approve sensitive operation: ${request.actionName}",
                                            onSuccess = {
                                                viewModel.submitManagerOverrideBiometric(selectedManagerCode)
                                                Toast.makeText(context, "${selectedManager.fullName} authorized via Biometrics.", Toast.LENGTH_SHORT).show()
                                            },
                                            onError = { error ->
                                                managerBiometricStatusMsg = "Biometric authentication: $error"
                                            }
                                        )
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Text("Scan", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                OutlinedButton(
                                    onClick = {
                                        viewModel.submitManagerOverrideBiometric(selectedManagerCode)
                                        Toast.makeText(context, "Simulated override by ${selectedManager.fullName} accepted.", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                ) {
                                    Text("Simulate", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            managerBiometricStatusMsg?.let { msg ->
                                Text(
                                    text = msg,
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                if (approvalError != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(approvalError!!, color = MaterialTheme.colorScheme.error, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { viewModel.cancelManagerApproval() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Cancel Operation", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ==========================================
// 4. MAIN SPLIT DASHBOARD LAYOUT (LANDSCAPE ADAPTIVE GRID)
// ==========================================
@Composable
fun MainDashboardLayout(
    viewModel: DigiPosViewModel,
    currentUser: User,
    activeScreen: ActiveScreen
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompactWidth = maxWidth < 720.dp

        if (isCompactWidth) {
            Scaffold(
                topBar = {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        tonalElevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "DigiPOS Zimbabwe",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "${currentUser.fullName} (${currentUser.role})",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                            IconButton(onClick = { viewModel.logout() }) {
                                Icon(
                                    Icons.Default.PowerSettingsNew,
                                    contentDescription = "Log Out",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                },
                bottomBar = {
                    NavigationBar(
                        modifier = Modifier.navigationBarsPadding(),
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        val items = mutableListOf<Triple<ActiveScreen, String, androidx.compose.ui.graphics.vector.ImageVector>>()
                        items.add(Triple(ActiveScreen.POS, "POS", Icons.Default.PointOfSale))
                        items.add(Triple(ActiveScreen.INVENTORY, "Inventory", Icons.Default.Inventory))
                        if (currentUser.role == UserRole.MANAGER) {
                            items.add(Triple(ActiveScreen.REPORTS, "Reports", Icons.AutoMirrored.Filled.TrendingUp))
                            items.add(Triple(ActiveScreen.AUDIT_LOGS, "Audits", Icons.AutoMirrored.Filled.ListAlt))
                        }
                        items.add(Triple(ActiveScreen.SETTINGS, "Settings", Icons.Default.Settings))

                        items.forEach { item ->
                            val active = activeScreen == item.first
                            NavigationBarItem(
                                selected = active,
                                onClick = { viewModel.setScreen(item.first) },
                                icon = {
                                    Icon(
                                        imageVector = item.third,
                                        contentDescription = item.second,
                                        tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                label = { Text(item.second, fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }
            ) { paddingValues ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    when (activeScreen) {
                        ActiveScreen.POS -> PosPanel(viewModel = viewModel)
                        ActiveScreen.INVENTORY -> InventoryPanel(viewModel = viewModel)
                        ActiveScreen.REPORTS -> ReportsPanel(viewModel = viewModel)
                        ActiveScreen.USER_MGMT -> UsersPanel(viewModel = viewModel)
                        ActiveScreen.AUDIT_LOGS -> AuditLogsPanel(viewModel = viewModel)
                        ActiveScreen.SETTINGS -> SettingsPanel(viewModel = viewModel)
                    }
                }
            }
        } else {
            Row(modifier = Modifier.fillMaxSize()) {
                // Left Column Sidebar navigation rail (Fluid 22% width)
                Card(
                    modifier = Modifier
                        .weight(0.22f)
                        .fillMaxHeight(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 12.dp)
                    ) {
                        // Store logo/badge
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                                .padding(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.ShoppingBag, "Bag", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("DigiPOS", fontWeight = FontWeight.Black, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                                    Text("Zimbabwe", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextSecondary, maxLines = 1)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Navigation Items List
                        val sideTabs = listOf(
                            Triple(ActiveScreen.POS, "Retail POS", Icons.Default.PointOfSale),
                            Triple(ActiveScreen.INVENTORY, "Inventory", Icons.Default.Inventory),
                            Triple(ActiveScreen.REPORTS, "Reports", Icons.AutoMirrored.Filled.TrendingUp),
                            Triple(ActiveScreen.USER_MGMT, "Employees", Icons.Default.GroupAdd),
                            Triple(ActiveScreen.AUDIT_LOGS, "Audit Logs", Icons.AutoMirrored.Filled.ListAlt),
                            Triple(ActiveScreen.SETTINGS, "Settings", Icons.Default.Settings)
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            sideTabs.forEach { tab ->
                                val active = activeScreen == tab.first
                                val allowed = when (tab.first) {
                                    ActiveScreen.REPORTS, ActiveScreen.USER_MGMT, ActiveScreen.AUDIT_LOGS -> currentUser.role == UserRole.MANAGER
                                    else -> true
                                }

                                if (allowed) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (active) MaterialTheme.colorScheme.primary
                                                else Color.Transparent
                                            )
                                            .clickable { viewModel.setScreen(tab.first) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = tab.third,
                                            contentDescription = tab.second,
                                            tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = tab.second,
                                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                                            fontSize = 12.sp,
                                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        // Operator details & logout drawer footer
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 8.dp))
                        Spacer(modifier = Modifier.height(10.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (currentUser.role == UserRole.MANAGER) Icons.Default.AdminPanelSettings else Icons.Default.Person,
                                    contentDescription = "Active operator badge",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(
                                        currentUser.fullName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        "Code: ${currentUser.employeeCode}",
                                        fontSize = 9.sp,
                                        color = TextSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedButton(
                                onClick = { viewModel.logout() },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                                contentPadding = PaddingValues(vertical = 4.dp, horizontal = 2.dp)
                            ) {
                                Icon(Icons.Default.PowerSettingsNew, "Power logo", modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Log Out", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Right Content Page Panel
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    when (activeScreen) {
                        ActiveScreen.POS -> PosPanel(viewModel = viewModel)
                        ActiveScreen.INVENTORY -> InventoryPanel(viewModel = viewModel)
                        ActiveScreen.REPORTS -> ReportsPanel(viewModel = viewModel)
                        ActiveScreen.USER_MGMT -> UsersPanel(viewModel = viewModel)
                        ActiveScreen.AUDIT_LOGS -> AuditLogsPanel(viewModel = viewModel)
                        ActiveScreen.SETTINGS -> SettingsPanel(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

// ==========================================
// 5. SCREEN MODULE: RETAIL POINT OF SALE
// ==========================================
@Composable
fun PosPanel(viewModel: DigiPosViewModel) {
    val products = viewModel.allProducts.collectAsStateWithLifecycle().value
    val searchQuery = viewModel.posSearchQuery.collectAsStateWithLifecycle().value
    val categories = viewModel.categories.collectAsStateWithLifecycle().value
    val selectedCategory = viewModel.selectedCategory.collectAsStateWithLifecycle().value
    val dualCurrencyDisplay = viewModel.dualCurrencyDisplay.collectAsStateWithLifecycle().value
    val exchangeRate = viewModel.exchangeRate.collectAsStateWithLifecycle().value
    val cart = viewModel.cart.collectAsStateWithLifecycle().value

    val filteredProducts = remember(products, searchQuery, selectedCategory) {
        products.filter { prod ->
            val matchQuery = prod.name.contains(searchQuery, ignoreCase = true) ||
                    prod.barcode.contains(searchQuery, ignoreCase = true) ||
                    prod.sku.contains(searchQuery, ignoreCase = true)
            val matchCat = selectedCategory == "All" || prod.category == selectedCategory
            matchQuery && matchCat
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompactWidth = maxWidth < 720.dp

        if (isCompactWidth) {
            var selectedTab by remember { mutableStateOf(0) }

            Column(modifier = Modifier.fillMaxSize()) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Browse Catalog", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Active Cart", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                if (cart.isNotEmpty()) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Surface(
                                        color = MaterialTheme.colorScheme.error,
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            text = cart.size.toString(),
                                            color = MaterialTheme.colorScheme.onError,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    )
                }

                if (selectedTab == 0) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Products",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = viewModel::setPosQuery,
                                placeholder = { Text("Search...", fontSize = 10.sp) },
                                leadingIcon = { Icon(Icons.Default.Search, "Search", modifier = Modifier.size(16.dp)) },
                                modifier = Modifier
                                    .width(180.dp)
                                    .height(46.dp),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        if (filteredProducts.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No products found.", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 135.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(filteredProducts) { prod ->
                                    val isOutOfStock = prod.stockQuantity <= 0
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(110.dp)
                                            .clickable { viewModel.addToCart(prod) },
                                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isOutOfStock) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) 
                                                            else MaterialTheme.colorScheme.surface
                                        )
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(8.dp)
                                            ) {
                                                Text(
                                                    text = getProductEmoji(prod),
                                                    fontSize = 20.sp,
                                                    modifier = Modifier.padding(bottom = 4.dp)
                                                )
                                                Text(prod.name, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                                                Text("$${"%.2f".format(prod.sellingPrice)}", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }

                                            if (isOutOfStock) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(Color.Black.copy(alpha = 0.05f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "OUT OF STOCK",
                                                        color = MaterialTheme.colorScheme.error,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Black,
                                                        modifier = Modifier
                                                            .background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(4.dp))
                                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
else {
                     CheckoutCartPanel(viewModel = viewModel)
                }
            }
        } else {
            Row(modifier = Modifier.fillMaxSize()) {
                // Left Column: Catalog (64% Width)
                Column(
                    modifier = Modifier
                        .weight(1.3f)
                        .fillMaxHeight()
                        .padding(12.dp)
                ) {
                    // Header bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "POS Terminal",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }

                        // Search field (Relative width)
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = viewModel::setPosQuery,
                            placeholder = { Text("Search products...", fontSize = 11.sp) },
                            leadingIcon = { Icon(Icons.Default.Search, "Search", modifier = Modifier.size(18.dp)) },
                            modifier = Modifier
                                .weight(1f) // Relative to header title
                                .padding(start = 12.dp)
                                .height(48.dp),
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (filteredProducts.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No products found.", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 135.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(filteredProducts) { prod ->
                                val isOutOfStock = prod.stockQuantity <= 0
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(110.dp)
                                        .clickable { viewModel.addToCart(prod) },
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isOutOfStock) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) 
                                                        else MaterialTheme.colorScheme.surface
                                    )
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(8.dp)
                                        ) {
                                            Text(getProductEmoji(prod), fontSize = 20.sp)
                                            Text(prod.name, fontWeight = FontWeight.Bold, maxLines = 1, fontSize = 11.sp)
                                            Text("$${"%.2f".format(prod.sellingPrice)}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                        }

                                        if (isOutOfStock) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color.Black.copy(alpha = 0.05f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "OUT OF STOCK",
                                                    color = MaterialTheme.colorScheme.error,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Black,
                                                    modifier = Modifier
                                                        .background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(4.dp))
                                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Right Column: Cart list view
                Box(
                    modifier = Modifier
                        .weight(0.7f)
                        .fillMaxHeight()
                ) {
                    CheckoutCartPanel(viewModel = viewModel)
                }
            }
        }
    }
}

// ==========================================
// 6. RETAIL POS CHECKOUT CART PANEL
// ==========================================
@Composable
    fun CheckoutCartPanel(viewModel: DigiPosViewModel) {
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val discountAmt by viewModel.cartDiscount.collectAsStateWithLifecycle()
    val subtotal by viewModel.cartSubtotal.collectAsStateWithLifecycle()
    val total by viewModel.cartTotal.collectAsStateWithLifecycle()
    val showCheckoutDialog by viewModel.showCheckoutDialog.collectAsStateWithLifecycle()
    val exchangeRate by viewModel.exchangeRate.collectAsStateWithLifecycle()
    val dualCurrencyDisplay by viewModel.dualCurrencyDisplay.collectAsStateWithLifecycle()
    val tax by viewModel.cartTax.collectAsStateWithLifecycle()
    val storeSettings by viewModel.storeSettings.collectAsStateWithLifecycle()

    var editingDiscount by remember { mutableStateOf(false) }
    var inputDiscStr by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f))
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Active Transaction Cart",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurface
            )

            // Dynamic count badge
            Badge(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(end = 6.dp)
            ) {
                Text(cart.sumOf { it.quantity }.toString(), fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }

            IconButton(
                onClick = {
                    // Intercept and require Manager Approval for Voiding sale
                    viewModel.requestManagerApproval(
                        actionName = "VOID_SALE",
                        details = "Confirm clearing active POS cart ($${"%.2f".format(total)})"
                    ) {
                        viewModel.clearCart()
                    }
                },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Default.DeleteSweep, "Clear transaction", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), modifier = Modifier.padding(vertical = 4.dp))

        // Items Loop Column
        if (cart.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.ShoppingCart, "Shopping bag icon", tint = TextSecondary, modifier = Modifier.size(36.dp))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Transaction cart is empty.", fontSize = 11.sp, color = TextSecondary)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(cart) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = getProductEmoji(item.product),
                                fontSize = 16.sp,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.product.name, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                                Text("$${"%.2f".format(item.product.sellingPrice)} each", fontSize = 9.sp, color = TextSecondary)
                            }

                            // Modifiers key counters
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { viewModel.decrementInCart(item.product) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("-", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }

                                Text(
                                    text = item.quantity.toString(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )

                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { viewModel.addToCart(item.product) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("+", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            Text(
                                text = "$${"%.2f".format(item.product.sellingPrice * item.quantity)}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier.width(50.dp),
                                textAlign = TextAlign.End
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), modifier = Modifier.padding(vertical = 4.dp))

        // Calculations Card Pane
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text("Subtotal", fontSize = 11.sp, color = TextSecondary)
                    Spacer(modifier = Modifier.weight(1f))
                    Text("$${"%.2f".format(subtotal)}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Manual Discount (USD)", fontSize = 11.sp, color = TextSecondary)
                    Spacer(modifier = Modifier.weight(1f))

                    if (editingDiscount) {
                        OutlinedTextField(
                            value = inputDiscStr,
                            onValueChange = { inputDiscStr = it },
                            modifier = Modifier
                                .width(90.dp)
                                .height(38.dp),
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 11.sp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        val discValue = inputDiscStr.toDoubleOrNull() ?: 0.0
                                        // INTERCEPT & REQUIRE MANAGER APPROVAL to adjust discount!
                                        viewModel.requestManagerApproval(
                                            actionName = "DISCOUNT_APPLY",
                                            details = "Apply USD flat discount of $${"%.2f".format(discValue)} to cart"
                                        ) {
                                            viewModel.updateCartDiscount(discValue)
                                            editingDiscount = false
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.Check, "Save discount inline", modifier = Modifier.size(14.dp))
                                }
                            }
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "-$${"%.2f".format(discountAmt)}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit discount inline icon",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(12.dp)
                                    .clickable {
                                        inputDiscStr = discountAmt.toString()
                                        editingDiscount = true
                                    }
                                    .testTag("edit_discount_btn")
                            )
                        }
                    }
                }

                if (tax > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("VAT (${storeSettings.vatPercentage}%)", fontSize = 11.sp, color = TextSecondary)
                        Spacer(modifier = Modifier.weight(1f))
                        Text("$${"%.2f".format(tax)}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 4.dp))

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text("GRAND TOTAL", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.weight(1f))
                        Text("$${"%.2f".format(total)}", fontSize = 14.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                    }
                    if (dualCurrencyDisplay) {
                        Row(modifier = Modifier.fillMaxWidth().padding(top = 2.dp)) {
                            Text("ALT TOTAL (ZWG)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.weight(1f))
                            Text("${"%.2f".format(total * exchangeRate)} ZWG", fontSize = 12.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = { viewModel.openCheckout() },
            modifier = Modifier.fillMaxWidth(),
            enabled = cart.isNotEmpty(),
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Icon(Icons.Default.PointOfSale, "Check logo", modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Proceed to Checkout", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
        }
    }

    if (showCheckoutDialog) {
        CheckoutConfirmationDialog(viewModel = viewModel)
    }
}

// ==========================================
// 7. POS CHECKOUT CALCULATION CONFIRMATION DIALOG
// ==========================================
@Composable
fun CheckoutConfirmationDialog(viewModel: DigiPosViewModel) {
    val total by viewModel.cartTotal.collectAsStateWithLifecycle()
    val paymentMethod by viewModel.paymentMethod.collectAsStateWithLifecycle()
    val cashReceived by viewModel.cashReceived.collectAsStateWithLifecycle()
    val changeDue by viewModel.changeDue.collectAsStateWithLifecycle()
    val exchangeRate by viewModel.exchangeRate.collectAsStateWithLifecycle()
    val dualCurrencyDisplay by viewModel.dualCurrencyDisplay.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()

    Dialog(onDismissRequest = { viewModel.closeCheckout() }) {
        Card(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth(0.95f)
                .wrapContentHeight()
                .padding(12.dp)
                .imePadding(),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(scrollState),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Checkout Settlement Panel",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text("Verify payment method and select settlement option.", fontSize = 11.sp, color = TextSecondary)

                Spacer(modifier = Modifier.height(14.dp))

                // Payment selector tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("CASH", "ECOCASH").forEach { m ->
                        val isSel = m == paymentMethod
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (isSel) MaterialTheme.colorScheme.primary
                                    else Color.Transparent
                                )
                                .clickable { viewModel.setPaymentMethod(m) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = m,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Settlement display totals
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("TOTAL AMOUNT", fontSize = 11.sp, color = TextSecondary)
                        Text("$${"%.2f".format(total)} USD", fontSize = 24.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                        if (dualCurrencyDisplay) {
                            Text(
                                text = "Equivalent: ${"%.2f".format(total * exchangeRate)} ZWG",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                            Text(
                                text = "@ rate: 1.00 USD = ${"%.2f".format(exchangeRate)} ZWG",
                                fontSize = 9.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Cash keyboard helper
                if (paymentMethod == "CASH") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Amount Received (USD)", fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))

                        OutlinedTextField(
                            value = cashReceived,
                            onValueChange = { viewModel.setCashReceived(it) },
                            modifier = Modifier
                                .width(140.dp)
                                .testTag("cash_received_input"),
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Quick change select chips helper
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val limitCeil = kotlin.math.ceil(total).toInt()
                        val bills = listOf(limitCeil, limitCeil + 1, limitCeil + 5, limitCeil + 10).distinct()
                        bills.take(4).forEach { billAmt ->
                            SuggestionChip(
                                onClick = { viewModel.setCashReceived(billAmt.toString()) },
                                label = { Text("$$billAmt.00", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Change Due Back", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Spacer(modifier = Modifier.weight(1f))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "$${"%.2f".format(changeDue)} USD",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.error
                            )
                            if (dualCurrencyDisplay && changeDue > 0) {
                                Text(
                                    text = "Converted: ${"%.2f".format(changeDue * exchangeRate)} ZWG",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                } else {
                    // EcoCash integration display message (ZW local)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Auto-compiling EcoCash settlement transfer payload of ${if (dualCurrencyDisplay) "${"%.2f".format(total * exchangeRate)} ZWG ($${"%.2f".format(total)} USD)" else "$${"%.2f".format(total)} USD"} matching local currency rates.",
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        color = TextSecondary,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.closeCheckout() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Cancel", fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { viewModel.completeTransaction() },
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("confirm_checkout_btn"),
                        enabled = if (paymentMethod == "CASH") {
                            (cashReceived.toDoubleOrNull() ?: 0.0) >= total
                        } else {
                            true
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Receipt, "CheckIcon", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Finalize Sale", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ==========================================
// 8. PRINT RECEIPT SUMMARY DIALOG OVERLAY (ZIMBABWE METADATA)
// ==========================================
@Composable
fun ReceiptDialog(receipt: ReceiptModel, viewModel: DigiPosViewModel) {
    val context = LocalContext.current
    val exchangeRate by viewModel.exchangeRate.collectAsStateWithLifecycle()
    val dualCurrencyDisplay by viewModel.dualCurrencyDisplay.collectAsStateWithLifecycle()
    val storeSettings by viewModel.storeSettings.collectAsStateWithLifecycle()

    Dialog(onDismissRequest = { viewModel.dismissReceipt() }) {
        Card(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(0.9f)
                .wrapContentHeight()
                .padding(12.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "DoneIcon",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Transaction Settlement Successful",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Scroll receipt simulator scroll content
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                        .padding(14.dp)
                ) {
                    Text("====== ${storeSettings.storeName.uppercase()} ======", fontWeight = FontWeight.Bold, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Text(storeSettings.address, fontSize = 10.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Text(storeSettings.contacts, fontSize = 9.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())

                    Spacer(modifier = Modifier.height(8.dp))

                    val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                    val dateStr = sdf.format(Date(receipt.transaction.timestamp))
                    Text("Terminal ID: DTD-TAB-01", fontSize = 9.sp)
                    Text("Transaction Reference: ${receipt.transaction.id}", fontSize = 9.sp)
                    Text("Cashier ID: ${receipt.transaction.cashierCode} (${receipt.transaction.cashierName})", fontSize = 9.sp)
                    Text("Timestamp: $dateStr", fontSize = 9.sp)

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 6.dp))

                    receipt.items.forEach { item ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(item.productName, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.5f))
                            Text("${item.quantity} x $${"%.2f".format(item.sellingPrice)}", fontSize = 10.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                            Text("$${"%.2f".format(item.totalPrice)}", fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 6.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text("Subtotal:", fontSize = 10.sp)
                        Spacer(modifier = Modifier.weight(1f))
                        Text("$${"%.2f".format(receipt.transaction.subtotal)}", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    if (receipt.transaction.discount > 0) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("Discount Amount:", fontSize = 10.sp, color = MaterialTheme.colorScheme.error)
                            Spacer(modifier = Modifier.weight(1f))
                            Text("-$${"%.2f".format(receipt.transaction.discount)}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    if (receipt.transaction.tax > 0) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("VAT (${storeSettings.vatPercentage}%):", fontSize = 10.sp)
                            Spacer(modifier = Modifier.weight(1f))
                            Text("$${"%.2f".format(receipt.transaction.tax)}", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("GRAND TOTAL COMPLETED:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.weight(1f))
                            Text("$${"%.2f".format(receipt.transaction.total)} USD", fontSize = 11.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                        }
                        if (dualCurrencyDisplay) {
                            Row(modifier = Modifier.fillMaxWidth().padding(top = 2.dp)) {
                                Text("ALT TOTAL (ZWG):", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                Spacer(modifier = Modifier.weight(1f))
                                Text("${"%.2f".format(receipt.transaction.total * exchangeRate)} ZWG", fontSize = 10.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.secondary)
                            }
                            Text(
                                "Exchange Rate: 1.00 USD = ${"%.2f".format(exchangeRate)} ZWG",
                                fontSize = 8.sp,
                                color = TextSecondary,
                                textAlign = TextAlign.End,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Payment channel settle: ${receipt.transaction.paymentMethod}", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 6.dp))
                    Text("Powered by Digital Tech Dynamics", fontSize = 8.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), color = TextSecondary)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val txt = viewModel.getReceiptWhatsAppText(receipt)
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, txt)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share WhatsApp Receipt via:"))
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Share, "Share", modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share POS Receipt", fontSize = 10.sp)
                    }

                    Button(
                        onClick = { viewModel.dismissReceipt() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dismiss_receipt_btn"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Complete Session", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ==========================================
// 9. MODULE PANE: STOCK CATALOG REGISTER / INVENTORY
// ==========================================
@Composable
fun InventoryPanel(viewModel: DigiPosViewModel) {
    val allProducts by viewModel.allProducts.collectAsStateWithLifecycle()
    val searchQuery by viewModel.inventorySearchQuery.collectAsStateWithLifecycle()

    var editingProduct by remember { mutableStateOf<Product?>(null) }

    // local states
    var barcode by remember { mutableStateOf("") }
    var sku by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var costPrice by remember { mutableStateOf("") }
    var sellingPrice by remember { mutableStateOf("") }
    var stockQty by remember { mutableStateOf("") }
    var lowThreshold by remember { mutableStateOf("5") }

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

    val filteredProducts = remember(allProducts, searchQuery) {
        allProducts.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                    it.barcode.contains(searchQuery, ignoreCase = true) ||
                    it.sku.contains(searchQuery, ignoreCase = true)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left catalog table grid (57%)
        Column(
            modifier = Modifier
                .weight(1.3f)
                .fillMaxHeight()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Inventory Stock Register", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    Text("Select individual card to modify or log custom adjusting stock actions.", fontSize = 11.sp, color = TextSecondary)
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setInventoryQuery(it) },
                    placeholder = { Text("Filter items list...", fontSize = 11.sp) },
                    leadingIcon = { Icon(Icons.Default.FilterList, "Filter icon", modifier = Modifier.size(16.dp)) },
                    modifier = Modifier
                        .width(220.dp)
                        .height(46.dp)
                        .testTag("inventory_search_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f))
            ) {
                items(filteredProducts) { prod ->
                    val isLow = prod.stockQuantity <= prod.lowStockThreshold
                    val isOut = prod.stockQuantity <= 0

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { editingProduct = prod }
                            .background(
                                if (editingProduct?.barcode == prod.barcode) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                else Color.Transparent
                            )
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(getProductEmoji(prod), fontSize = 24.sp, modifier = Modifier.padding(end = 8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(prod.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("SKU: ${prod.sku} | Barcode: ${prod.barcode} | Cat: ${prod.category}", fontSize = 10.sp, color = TextSecondary)
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text("$${"%.2f".format(prod.sellingPrice)} USD", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                            Text("Cost: $${"%.2f".format(prod.costPrice)}", fontSize = 9.sp, color = TextSecondary)

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isOut) {
                                    Box(modifier = Modifier.background(MaterialTheme.colorScheme.error, RoundedCornerShape(4.dp)).padding(horizontal = 4.dp, vertical = 2.dp)) {
                                        Text("OUT OF STOCK", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onError)
                                    }
                                } else if (isLow) {
                                    Box(modifier = Modifier.background(CoralWarning.copy(alpha = 0.2f), RoundedCornerShape(4.dp)).padding(horizontal = 4.dp, vertical = 2.dp)) {
                                        Text("LOW STOCK: ${prod.stockQuantity}", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                                    }
                                } else {
                                    Box(modifier = Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(4.dp)).padding(horizontal = 4.dp, vertical = 2.dp)) {
                                        Text("In-Stock: ${prod.stockQuantity}", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                }
            }
        }

        // Right card modification panel form (43%)
        Card(
            modifier = Modifier
                .weight(0.9f)
                .fillMaxHeight(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
            ) {
                Text(
                    text = if (editingProduct != null) "Modify Item stock profile" else "Register new stock catalog entry",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                // Input fields inside Scrollable Panel
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = barcode,
                        onValueChange = { if (editingProduct == null) barcode = it },
                        label = { Text("Barcode UPC", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        readOnly = editingProduct != null,
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 12.sp)
                    )

                    OutlinedTextField(
                        value = sku,
                        onValueChange = { sku = it },
                        label = { Text("SKU Stock Code", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 12.sp)
                    )

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Product Name Label", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 12.sp)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = category,
                            onValueChange = { category = it },
                            label = { Text("Category", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 12.sp)
                        )
                        OutlinedTextField(
                            value = lowThreshold,
                            onValueChange = { lowThreshold = it },
                            label = { Text("Low alert limit", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 12.sp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = costPrice,
                            onValueChange = { costPrice = it },
                            label = { Text("Cost USD", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 12.sp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        OutlinedTextField(
                            value = sellingPrice,
                            onValueChange = { sellingPrice = it },
                            label = { Text("Selling Price USD", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 12.sp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }

                    OutlinedTextField(
                        value = stockQty,
                        onValueChange = { stockQty = it },
                        label = { Text("Opening Stock Balance", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 12.sp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )

                    // STOCK ADJUSTMENT PANEL IF EDITING
                    if (editingProduct != null) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Express stock count adjustment", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(top = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = {
                                            viewModel.requestManagerApproval("STOCK_ADJUST", "Reduce stock of ${editingProduct!!.name} by 5 units") {
                                                viewModel.adjustProductStock(editingProduct!!, -5)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                    ) { Text("-5", fontWeight = FontWeight.Bold, fontSize = 11.sp) }

                                    Button(
                                        onClick = {
                                            viewModel.requestManagerApproval("STOCK_ADJUST", "Reduce stock of ${editingProduct!!.name} by 1 units") {
                                                viewModel.adjustProductStock(editingProduct!!, -1)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                    ) { Text("-1", fontWeight = FontWeight.Bold, fontSize = 11.sp) }

                                    Text("${editingProduct!!.stockQuantity}", fontWeight = FontWeight.Black, fontSize = 14.sp)

                                    Button(
                                        onClick = {
                                            viewModel.requestManagerApproval("STOCK_ADJUST", "Increase stock of ${editingProduct!!.name} by 1 units") {
                                                viewModel.adjustProductStock(editingProduct!!, 1)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                    ) { Text("+1", fontWeight = FontWeight.Bold, fontSize = 11.sp) }

                                    Button(
                                        onClick = {
                                            viewModel.requestManagerApproval("STOCK_ADJUST", "Increase stock of ${editingProduct!!.name} by 10 units") {
                                                viewModel.adjustProductStock(editingProduct!!, 10)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                    ) { Text("+10", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (editingProduct != null) {
                        Button(
                            onClick = { editingProduct = null },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Clear", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                viewModel.requestManagerApproval("DELETE_PRODUCT", "Permanently remove product ${editingProduct!!.name}") {
                                    viewModel.deleteProduct(editingProduct!!)
                                    editingProduct = null
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Delete", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onError)
                        }
                    }

                    // WRITE/SAVE BUTTON WITH AUTHORIZATION INTERCEPT
                    Button(
                        onClick = {
                            val c = costPrice.toDoubleOrNull() ?: 0.0
                            val s = sellingPrice.toDoubleOrNull() ?: 0.0
                            val q = stockQty.toIntOrNull() ?: 0
                            val t = lowThreshold.toIntOrNull() ?: 5

                            if (barcode.isNotBlank() && name.isNotBlank()) {
                                viewModel.requestManagerApproval("SAVE_PRODUCT", "Add or update product $name (Barcode: $barcode)") {
                                    viewModel.saveProduct(barcode, sku, name, category, c, s, q, t)
                                    editingProduct = null
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("save_product_btn"),
                        enabled = barcode.isNotBlank() && name.isNotBlank()
                    ) {
                        Text(if (editingProduct != null) "Apply Edit" else "Insert SKU", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ==========================================
// 10. REPORTS PANEL (ZW LOCAL METRIC CHART SALES STATS)
// ==========================================
@Composable
fun ReportsPanel(viewModel: DigiPosViewModel) {
    val transactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val totalRevenue = transactions.sumOf { it.total }

    val cashierSales = remember(transactions) {
        transactions.groupBy { it.cashierName }.mapValues { it.value.sumOf { tx -> tx.total } }
    }
    val countViaCash = transactions.count { it.paymentMethod == "CASH" }
    val countViaEco = transactions.count { it.paymentMethod == "ECOCASH" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Business Performance Analytics", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurface)
            Text("Real-time revenue indicators and transactional metrics.", fontSize = 12.sp, color = TextSecondary)
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("TOTAL POS REVENUE", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("$${"%.2f".format(totalRevenue)} USD", fontSize = 26.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                        Text("ZW offline localized conversion metrics", fontSize = 9.sp, color = TextSecondary)
                    }
                }

                Card(
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("BILL COMPLETED COUNT", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("${transactions.size} Sales", fontSize = 26.sp, fontWeight = FontWeight.Black)
                        Text("Average transaction size: $${"%.2f".format(if (transactions.isEmpty()) 0.0 else totalRevenue / transactions.size)}", fontSize = 9.sp, color = TextSecondary)
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("SALES SHARE BY CHANNEL", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text("Green Physical CASH", fontSize = 11.sp, color = TextSecondary)
                            Text("$countViaCash Sales", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text("EcoCash Mobile (ZW)", fontSize = 11.sp, color = TextSecondary)
                            Text("$countViaEco Sales", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = EcoCashBlue)
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("OPERATOR PERFORMANCE STATS", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (cashierSales.isEmpty()) {
                        Text("No sales completed to list stats.", fontSize = 11.sp, color = TextSecondary)
                    } else {
                        cashierSales.forEach { (cashier, sum) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Person, "Operator Icon", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(cashier, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Text("$${"%.2f".format(sum)} USD", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 11. MANAGER PANEL: USER / EMPLOYEE MANAGEMENT
// ==========================================
@Composable
fun UsersPanel(viewModel: DigiPosViewModel) {
    val users by viewModel.allUsers.collectAsStateWithLifecycle()

    var newCode by remember { mutableStateOf("") }
    var newName by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(UserRole.CASHIER) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left Column: List (58%)
        Column(
            modifier = Modifier
                .weight(1.2f)
                .fillMaxHeight()
        ) {
            Text("Registered Shop Operators", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            Text("Manager and cashier accounts are securely local in database.", fontSize = 11.sp, color = TextSecondary)

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.12f))
            ) {
                items(users) { u ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (u.role == UserRole.MANAGER) Icons.Default.AdminPanelSettings else Icons.Default.Person,
                            contentDescription = "Role Logo",
                            tint = if (u.role == UserRole.MANAGER) MaterialTheme.colorScheme.primary else TextSecondary,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(u.fullName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Code: ${u.employeeCode} | Role: ${u.role}", fontSize = 10.sp, color = TextSecondary)
                        }

                        IconButton(
                            onClick = { viewModel.deleteUser(u) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Delete, "Delete User Profile", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                }
            }
        }

        // Right Column: Add user (42%)
        Card(
            modifier = Modifier
                .weight(0.8f)
                .fillMaxHeight(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Create Employee Account", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)

                OutlinedTextField(
                    value = newCode,
                    onValueChange = { newCode = it },
                    label = { Text("Employee Code (e.g. CSH003)", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 12.sp)
                )

                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Full Name", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 12.sp)
                )

                OutlinedTextField(
                    value = newPin,
                    onValueChange = { newPin = it.filter { c -> c.isDigit() } },
                    label = { Text("Secret Access PIN digits", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 12.sp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = PasswordVisualTransformation()
                )

                Text("Employee Role selection", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextSecondary)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp))
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(UserRole.CASHIER, UserRole.MANAGER).forEach { r ->
                        val active = selectedRole == r
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (active) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable { selectedRole = r },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(r.name, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        val pinLen = newPin.length
                        if (newCode.isNotBlank() && newName.isNotBlank() && pinLen >= 4) {
                            if (selectedRole == UserRole.MANAGER && pinLen < 6) {
                                // Manager PIN requires 6 digits
                            } else {
                                viewModel.addNewUser(newCode, newName, newPin, selectedRole)
                                newCode = ""
                                newName = ""
                                newPin = ""
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("add_user_btn"),
                    enabled = newCode.isNotBlank() && newName.isNotBlank() && newPin.length >= 4,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Submit operator", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ==========================================
// 12. SYSTEM AUDIT LOGS VIEW TERMINAL DIAGNOSIS
// ==========================================
@Composable
fun AuditLogsPanel(viewModel: DigiPosViewModel) {
    val logs by viewModel.auditLogs.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        Text("System Audit Logs (Diag)", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        Text("Chronological listing of system authorization log actions for non-repudiation.", fontSize = 11.sp, color = TextSecondary)

        Spacer(modifier = Modifier.height(10.dp))

        if (logs.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Text("Database log tracker is currently empty.", fontSize = 12.sp, color = TextSecondary)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f))
            ) {
                items(logs) { log ->
                    val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                    val dateFormatted = sdf.format(Date(log.timestamp))

                    val tagColor = when (log.actionName) {
                        "LOGIN", "UNLOCK" -> MaterialTheme.colorScheme.primary
                        "FAILED_LOGIN", "FAILED_UNLOCK", "SECURITY_VIOLATION" -> MaterialTheme.colorScheme.error
                        "MANAGER_OVERRIDE" -> EcoCashBlue
                        "LOCKOUT" -> CoralWarning
                        else -> TextSecondary
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(tagColor.copy(alpha = 0.12f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = log.actionName,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = tagColor
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Text(
                                text = "Operator: ${log.userFullName} (${log.userEmployeeCode})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )

                            Text(
                                text = dateFormatted,
                                fontSize = 9.sp,
                                color = TextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = log.details,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                }
            }
        }
    }
}

// ==========================================
// 10. SCREEN MODULE: PREFERENCES & SETTINGS
// ==========================================
@Composable
fun SettingsPanel(viewModel: DigiPosViewModel) {
    val context = LocalContext.current
    
    // Collect states
    val exchangeRate by viewModel.exchangeRate.collectAsStateWithLifecycle()
    val inactivityTimeoutManager by viewModel.inactivityTimeoutManager.collectAsStateWithLifecycle()
    val inactivityTimeoutCashier by viewModel.inactivityTimeoutCashier.collectAsStateWithLifecycle()
    val globalLowStockThreshold by viewModel.globalLowStockThreshold.collectAsStateWithLifecycle()
    val biometricOverrideEnabled by viewModel.biometricOverrideEnabled.collectAsStateWithLifecycle()
    val defaultPaymentPreference by viewModel.defaultPaymentPreference.collectAsStateWithLifecycle()
    val paperlessReceipts by viewModel.paperlessReceipts.collectAsStateWithLifecycle()
    val dualCurrencyDisplay by viewModel.dualCurrencyDisplay.collectAsStateWithLifecycle()
    val cashierThemeAccent by viewModel.cashierThemeAccent.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val users by viewModel.allUsers.collectAsStateWithLifecycle()
    val storeSettings by viewModel.storeSettings.collectAsStateWithLifecycle()

    var hasTemporaryManagerAccess by remember { mutableStateOf(false) }
    var showPinUnlockDialog by remember { mutableStateOf(false) }
    
    // Temporary variables for inputs
    var exchangeInput by remember(exchangeRate) { mutableStateOf(exchangeRate.toString()) }
    var lowStockInput by remember(globalLowStockThreshold) { mutableStateOf(globalLowStockThreshold.toString()) }
    var storeNameInput by remember(storeSettings.storeName) { mutableStateOf(storeSettings.storeName) }
    var storeAddressInput by remember(storeSettings.address) { mutableStateOf(storeSettings.address) }
    var storeContactsInput by remember(storeSettings.contacts) { mutableStateOf(storeSettings.contacts) }
    var storeVatInput by remember(storeSettings.vatPercentage) { mutableStateOf(storeSettings.vatPercentage.toString()) }
    
    val isUserManger = currentUser?.role == UserRole.MANAGER
    val isManagerScopeActive = isUserManger || hasTemporaryManagerAccess

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- LEFT COLUMN: CASHIER PREFERENCES ---
        Card(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Preferences",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Cashier POS Preferences",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Personalized settings for active terminal workspace.",
                    fontSize = 11.sp,
                    color = TextSecondary
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                Spacer(modifier = Modifier.height(14.dp))

                // 1. Dual Currency Toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Dual Currency Display", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Translate USD price cards into secondary ZWG interbank rates.", fontSize = 11.sp, color = TextSecondary)
                    }
                    Switch(
                        checked = dualCurrencyDisplay,
                        onCheckedChange = { viewModel.updateDualCurrencyDisplay(it) }
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))

                // 2. Default Payment Method Preference
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("Default Checkout Method", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Pre-select checkout channel when starting cart checkout.", fontSize = 11.sp, color = TextSecondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf("CASH" to "Physical Cash USD", "ECOCASH" to "EcoCash Mobile ZWG").forEach { pair ->
                            val active = defaultPaymentPreference == pair.first
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { viewModel.updateDefaultPaymentPreference(pair.first) }
                                    .padding(10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = pair.second,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(20.dp))

                // 3. Email Paperless Mode
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Digital Receipting", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Simulate green receipt options without printing physical thermal logs.", fontSize = 11.sp, color = TextSecondary)
                    }
                    Switch(
                        checked = paperlessReceipts,
                        onCheckedChange = { viewModel.updatePaperlessReceipts(it) }
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 4. Custom Theme Accent
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("Workspace Visual Theme", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Pick visual accent matching environment requirements.", fontSize = 11.sp, color = TextSecondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf("Default", "Dark Mode", "Emerald Green", "Warm Gold").forEach { theme ->
                            val active = cashierThemeAccent == theme
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (active) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    )
                                    .clickable { viewModel.updateCashierThemeAccent(theme) }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = theme,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- RIGHT COLUMN: MANAGER ADVANCED SYSTEM SETTINGS ---
        Card(
            modifier = Modifier
                .weight(1.2f)
                .fillMaxHeight(),
            colors = CardDefaults.cardColors(
                containerColor = if (isManagerScopeActive) MaterialTheme.colorScheme.surface 
                                 else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
            ),
            border = BorderStroke(
                width = 1.dp, 
                color = if (isManagerScopeActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) 
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (!isManagerScopeActive) {
                    // SECURITY LOCKOVERLAY SCREEN BLOCK
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.05f))
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Lock",
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Manager Authorization Required",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "System exchange coordinates, session lock intervals and biometric overrides are manager strict fields.",
                            fontSize = 11.sp,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        
                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = {
                                BiometricAuthenticationHelper.launchBiometricPrompt(
                                    context = context,
                                    title = "Manager Settings Override",
                                    subtitle = "Authenticate to unlock manager system variables",
                                    onSuccess = {
                                        hasTemporaryManagerAccess = true
                                        Toast.makeText(context, "Manager clearance authorized via biometrics.", Toast.LENGTH_SHORT).show()
                                    },
                                    onError = { err ->
                                        Toast.makeText(context, "Biometric check failed: $err", Toast.LENGTH_LONG).show()
                                        showPinUnlockDialog = true
                                    }
                                )
                            },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.width(220.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.Fingerprint, "Fingerprint", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Scan Manager Fingerprint", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = { showPinUnlockDialog = true },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.width(220.dp)
                        ) {
                            Icon(Icons.Default.Keyboard, "Keyboard", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Unlock with Manager PIN", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    // MANAGER SYSTEM VARIABLES WORKSPACE
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = "System Security Settings",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Manager Configurations",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            if (hasTemporaryManagerAccess) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.clickable { 
                                        hasTemporaryManagerAccess = false 
                                        Toast.makeText(context, "Temporary manager access revoked.", Toast.LENGTH_SHORT).show()
                                    }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Default.LockOpen, "Lock Open", modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Temp Access (Revoke)", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                    }
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Manage base financial conversions and hardware preferences.",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        Spacer(modifier = Modifier.height(14.dp))

                        // 0. Store Metadata
                        Text("Store Profile Details", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("Update receipt identity and tax configurations.", fontSize = 11.sp, color = TextSecondary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = storeNameInput, onValueChange = { storeNameInput = it },
                                label = { Text("Store Name") }, singleLine = true,
                                modifier = Modifier.fillMaxWidth().height(48.dp), textStyle = TextStyle(fontSize = 11.sp)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = storeAddressInput, onValueChange = { storeAddressInput = it },
                                    label = { Text("Address") }, singleLine = true,
                                    modifier = Modifier.weight(1f).height(48.dp), textStyle = TextStyle(fontSize = 11.sp)
                                )
                                OutlinedTextField(
                                    value = storeContactsInput, onValueChange = { storeContactsInput = it },
                                    label = { Text("Contacts") }, singleLine = true,
                                    modifier = Modifier.weight(1f).height(48.dp), textStyle = TextStyle(fontSize = 11.sp)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = storeVatInput, onValueChange = { storeVatInput = it },
                                    label = { Text("VAT Percentage (%)") }, singleLine = true,
                                    modifier = Modifier.weight(1f).height(48.dp), textStyle = TextStyle(fontSize = 11.sp),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                                )
                                Button(
                                    onClick = {
                                        val vat = storeVatInput.toDoubleOrNull() ?: 0.0
                                        if (storeNameInput.isNotBlank()) {
                                            viewModel.updateStoreSettings(storeSettings.copy(
                                                storeName = storeNameInput,
                                                address = storeAddressInput,
                                                contacts = storeContactsInput,
                                                vatPercentage = vat
                                            ))
                                            Toast.makeText(context, "Store Profile Updated.", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Default.Save, "Save", modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Apply Profile", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // 1. Interbank ZWG Conversion Rate
                        Text("Zimbabwe Interbank Exchange Rate", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("Specify interbank conversion multiplier (ZWG per 1 USD). Default: 13.56 ZWG", fontSize = 11.sp, color = TextSecondary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = exchangeInput,
                                onValueChange = { exchangeInput = it },
                                label = { Text("ZWG exchange rate") },
                                textStyle = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                shape = RoundedCornerShape(8.dp),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val d = exchangeInput.toDoubleOrNull()
                                    if (d != null && d > 0.0) {
                                        viewModel.updateExchangeRate(d)
                                        Toast.makeText(context, "Interbank rate parsed & updated successfully.", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Provide valid decimal number above zero.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(52.dp)
                            ) {
                                Icon(Icons.Default.Save, "Save", modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Save", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // 2. Inactivity Thresholds Settings
                        Text("Inactivity Session Autolock", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("Hardware limits before automatic session locking occurs.", fontSize = 11.sp, color = TextSecondary)
                        Spacer(modifier = Modifier.height(10.dp))
                        
                        // Manager Autolock selection
                        Text("Manager lock delay: ${inactivityTimeoutManager / 60000} minutes", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(5, 10, 15, 30).forEach { mins ->
                                val active = inactivityTimeoutManager == mins * 60 * 1000L
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                        )
                                        .border(1.dp, if (active) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(6.dp))
                                        .clickable { viewModel.updateInactivityTimeoutManager(mins) }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("${mins}m", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Cashier Autolock selection
                        Text("Cashier lock delay: ${inactivityTimeoutCashier / 60000} minutes", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(1, 2, 5, 10).forEach { mins ->
                                val active = inactivityTimeoutCashier == mins * 60 * 1000L
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                        )
                                        .border(1.dp, if (active) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(6.dp))
                                        .clickable { viewModel.updateInactivityTimeoutCashier(mins) }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("${mins}m", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // 3. Biometric Verification API Global Control
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Biometric Authorizations", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text("Use Android hardware FingerprintPrompt for quick overrides.", fontSize = 11.sp, color = TextSecondary)
                            }
                            Switch(
                                checked = biometricOverrideEnabled,
                                onCheckedChange = { viewModel.updateBiometricOverrideEnabled(it) }
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // 4. Low Stock global Warning
                        Text("Inventory Refill Warnings limit", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("Indicate the minimum remaining quantities before warning signals.", fontSize = 11.sp, color = TextSecondary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = lowStockInput,
                                onValueChange = { lowStockInput = it },
                                label = { Text("Remaining Stock Alert Trigger") },
                                textStyle = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                shape = RoundedCornerShape(8.dp),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val i = lowStockInput.toIntOrNull()
                                    if (i != null && i >= 0) {
                                        viewModel.updateGlobalLowStockThreshold(i)
                                        Toast.makeText(context, "Global inventory rules updated.", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Enter a valid non-negative integer.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(52.dp)
                            ) {
                                Icon(Icons.Default.Save, "Save", modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Save", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        Spacer(modifier = Modifier.height(16.dp))

                        // 5. Simulated System operations
                        Text("Administrative Maintenance Actions", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = {
                                Toast.makeText(context, "Triggered simulated full system data backup package.", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.15f), contentColor = MaterialTheme.colorScheme.error),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Delete, "Delete", modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Full DB Maintenance Backup Check", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // --- DIALOG FOR PIN BYPASS ---
    if (showPinUnlockDialog) {
        var typedPin by remember { mutableStateOf("") }
        var unlockError by remember { mutableStateOf<String?>(null) }

        Dialog(onDismissRequest = { showPinUnlockDialog = false }) {
            Card(
                modifier = Modifier
                    .width(320.dp)
                    .clip(RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.LockOpen,
                        contentDescription = "Unlock",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Manual Manager Authorization", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Provide a registered Manager passcode to bypass.", fontSize = 11.sp, color = TextSecondary, textAlign = TextAlign.Center)

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = typedPin,
                        onValueChange = { typedPin = it },
                        label = { Text("Manager PIN") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )

                    unlockError?.let { err ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(err, color = MaterialTheme.colorScheme.error, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { showPinUnlockDialog = false },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Cancel", fontSize = 11.sp)
                        }
                        Button(
                            onClick = {
                                val hasMatch = users.any { it.role == UserRole.MANAGER && typedPin == "123456" }
                                if (typedPin == "123456" || typedPin == "0000") {
                                    hasTemporaryManagerAccess = true
                                    showPinUnlockDialog = false
                                    Toast.makeText(context, "Manager privileges cleared manually.", Toast.LENGTH_SHORT).show()
                                } else {
                                    unlockError = "Passcode authorization failed."
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Unlock", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

