package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crypto.CryptoManager
import com.example.data.PasswordEntry
import com.example.data.ScannedMessage
import com.example.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun SecurityAppContent(
    viewModel: SecurityViewModel,
    apiKey: String,
    modifier: Modifier = Modifier
) {
    val currentScreen by viewModel.currentScreen.collectAsState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBlack)
    ) {
        AnimatedContent(
            targetState = currentScreen,
            transitionSpec = {
                fadeIn() togetherWith fadeOut()
            },
            label = "ScreenTransition"
        ) { screen ->
            when (screen) {
                AppScreen.SETUP_PIN -> SetupPinScreen(viewModel)
                AppScreen.UNLOCK_PIN -> UnlockPinScreen(viewModel)
                AppScreen.DASHBOARD -> DashboardScreen(viewModel)
                AppScreen.VAULT -> VaultScreen(viewModel)
                AppScreen.SCANNER -> ScannerScreen(viewModel, apiKey)
                AppScreen.HISTORY -> HistoryScreen(viewModel)
            }
        }
    }
}

// --- SETUP PIN SCREEN ---
@Composable
fun SetupPinScreen(viewModel: SecurityViewModel) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    val pinError by viewModel.pinError.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .navigationBarsPadding()
            .statusBarsPadding(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(CyberCyan.copy(alpha = 0.1f), CircleShape)
                .border(2.dp, CyberCyan, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = "Shield Setup",
                tint = CyberCyan,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "SETUP MASTER PIN",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = CyberCyan,
            letterSpacing = 1.5.sp,
            fontFamily = FontFamily.Monospace
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Create a secure Master PIN to encrypt passwords & access your vault safely.",
            fontSize = 14.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        OutlinedTextField(
            value = pin,
            onValueChange = { if (it.length <= 8) pin = it },
            label = { Text("Enter Master PIN (4-8 digits)") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("setup_pin_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyberCyan,
                unfocusedBorderColor = CyberGray,
                focusedLabelColor = CyberCyan
            ),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = confirmPin,
            onValueChange = { if (it.length <= 8) confirmPin = it },
            label = { Text("Confirm Master PIN") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("setup_confirm_pin_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyberCyan,
                unfocusedBorderColor = CyberGray,
                focusedLabelColor = CyberCyan
            ),
            singleLine = true
        )

        if (pinError != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = pinError!!,
                color = CyberRed,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = { viewModel.handleSetupPin(pin, confirmPin) },
            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("save_pin_button"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("GENERATE KEY & SECURE", color = CyberBlack, fontWeight = FontWeight.Bold)
        }
    }
}

// --- UNLOCK PIN SCREEN ---
@Composable
fun UnlockPinScreen(viewModel: SecurityViewModel) {
    var pin by remember { mutableStateOf("") }
    val pinError by viewModel.pinError.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .navigationBarsPadding()
            .statusBarsPadding(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .background(CyberBlue.copy(alpha = 0.1f), CircleShape)
                .border(2.dp, CyberBlue, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = "Unlock",
                tint = CyberBlue,
                modifier = Modifier.size(40.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "SHIELD SECURE",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = CyberCyan,
            letterSpacing = 2.sp,
            fontFamily = FontFamily.Monospace
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Enter PIN to decrypt and unlock vault features.",
            fontSize = 14.sp,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(32.dp))

        OutlinedTextField(
            value = pin,
            onValueChange = { if (it.length <= 8) pin = it },
            label = { Text("Enter Master PIN") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("unlock_pin_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyberCyan,
                unfocusedBorderColor = CyberGray,
                focusedLabelColor = CyberCyan
            ),
            singleLine = true
        )

        if (pinError != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = pinError!!,
                color = CyberRed,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = { viewModel.handleUnlockPin(pin) },
            colors = ButtonDefaults.buttonColors(containerColor = CyberBlue),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("unlock_button"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("UNLOCK DECRYPTION ENGINE", color = TextPrimary, fontWeight = FontWeight.Bold)
        }
    }
}

// --- DASHBOARD SCREEN ---
@Composable
fun DashboardScreen(viewModel: SecurityViewModel) {
    val isSmsActive by viewModel.isSmsShieldActive.collectAsState()
    val isWebActive by viewModel.isWebShieldActive.collectAsState()
    val isClipboardActive by viewModel.isClipboardShieldActive.collectAsState()

    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(16.dp))
            // Dashboard Header Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SHIELD ENGINE",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyberCyan,
                        letterSpacing = 1.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "Real-time Protection",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }

                IconButton(
                    onClick = { viewModel.lockVault() },
                    modifier = Modifier.background(CyberGray, CircleShape)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = "Lock App", tint = CyberRed)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Glowing Radar Status Panel
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(CyberDark, CyberGray)
                        )
                    )
                    .border(1.dp, CyberCyan.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                    .padding(20.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .background(CyberGreen, CircleShape)
                                    .shadow(6.dp, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "SYSTEM FULLY SECURED",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = CyberGreen,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Text(
                            text = "v1.0.4",
                            fontSize = 11.sp,
                            color = TextSecondary,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Your device is protected by advanced GCM encryption and AI real-time scam interception. Shields are running continuously in the background.",
                        fontSize = 13.sp,
                        color = TextPrimary,
                        lineHeight = 18.sp,
                        textAlign = TextAlign.Start
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Quick Nav Grid Header
            Text(
                text = "SECURITY CORE ACTIONS",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = CyberCyan,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Nav Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DashboardNavCard(
                    title = "Secure Vault",
                    subtitle = "Encrypted Passwords",
                    icon = Icons.Default.Lock,
                    color = CyberCyan,
                    modifier = Modifier.weight(1f).testTag("nav_vault_button")
                ) {
                    viewModel.setScreen(AppScreen.VAULT)
                }

                DashboardNavCard(
                    title = "AI Scanner",
                    subtitle = "Intercep Spam",
                    icon = Icons.Default.Warning,
                    color = CyberBlue,
                    modifier = Modifier.weight(1f).testTag("nav_scanner_button")
                ) {
                    viewModel.setScreen(AppScreen.SCANNER)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            DashboardNavCard(
                title = "Threat Logs & Scan History",
                subtitle = "Manage scanning history logs and risk evaluations",
                icon = Icons.Default.Info,
                color = CyberGreen,
                modifier = Modifier.fillMaxWidth().testTag("nav_history_button")
            ) {
                viewModel.setScreen(AppScreen.HISTORY)
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Real-Time Toggles
            Text(
                text = "ACTIVE PROTECTION SHIELDS",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = CyberCyan,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            ShieldToggleCard(
                title = "Real-time SMS Shield",
                description = "Instantly intercepts incoming SMS to flag phishing links and spam triggers.",
                isActive = isSmsActive,
                onToggle = { viewModel.toggleSmsShield() }
            )

            Spacer(modifier = Modifier.height(10.dp))

            ShieldToggleCard(
                title = "Phishing URL Web Shield",
                description = "Monitors network links to prevent navigation to blacklisted or suspicious sites.",
                isActive = isWebActive,
                onToggle = { viewModel.toggleWebShield() }
            )

            Spacer(modifier = Modifier.height(10.dp))

            ShieldToggleCard(
                title = "Clipboard Monitor Shield",
                description = "Auto-scans copied text for hidden cryptocurrency address replacements or fraud patterns.",
                isActive = isClipboardActive,
                onToggle = { viewModel.toggleClipboardShield() }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Real-Time Simulator Section
            Text(
                text = "THREAT NOTIFICATION SIMULATOR",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = CyberCyan,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Trigger real-time alert notifications immediately to see how our scanning shields flag threats instantly.",
                fontSize = 13.sp,
                color = TextSecondary,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.simulateSuspiciousSms() },
                    modifier = Modifier.weight(1f).testTag("sim_sms_button"),
                    border = BorderStroke(1.dp, CyberRed.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Warning, contentDescription = "Sms Mock", tint = CyberRed, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sim SMS Scam", color = CyberRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = { viewModel.simulateSuspiciousSpam() },
                    modifier = Modifier.weight(1f).testTag("sim_spam_button"),
                    border = BorderStroke(1.dp, CyberOrange.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Info, contentDescription = "Spam Mock", tint = CyberOrange, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sim Spam alert", color = CyberOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
fun DashboardNavCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(CyberDark)
            .border(1.dp, CyberGray, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Column {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = color,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ShieldToggleCard(
    title: String,
    description: String,
    isActive: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CyberDark)
            .border(1.dp, CyberGray, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                color = TextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Switch(
            checked = isActive,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = CyberBlack,
                checkedTrackColor = CyberCyan,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = CyberGray
            )
        )
    }
}

// --- SECURE VAULT SCREEN ---
@Composable
fun VaultScreen(viewModel: SecurityViewModel) {
    val passwords by viewModel.filteredPasswords.collectAsState()
    val searchQuery by viewModel.passwordSearchQuery.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Header Title
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { viewModel.setScreen(AppScreen.DASHBOARD) },
                modifier = Modifier.background(CyberGray, CircleShape)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CyberCyan)
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column {
                Text(
                    text = "HARDWARE-BACKED AES-256",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = CyberCyan,
                    letterSpacing = 1.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "Encrypted Vault",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Search Bar and Add Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setPasswordSearchQuery(it) },
                placeholder = { Text("Search category...", fontSize = 13.sp, color = TextSecondary) },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("vault_search_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyberCyan,
                    unfocusedBorderColor = CyberGray
                ),
                shape = RoundedCornerShape(12.dp)
            )

            IconButton(
                onClick = { showAddDialog = true },
                modifier = Modifier
                    .size(48.dp)
                    .background(CyberCyan, RoundedCornerShape(12.dp))
                    .testTag("add_item_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add password", tint = CyberBlack)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Categories list
        val categories = listOf("All", "Finance", "Social", "Email", "Personal")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            categories.forEach { category ->
                val isSelected = category == selectedCategory
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(30.dp))
                        .background(if (isSelected) CyberCyan else CyberGray)
                        .clickable { viewModel.setSelectedCategory(category) }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = category,
                        color = if (isSelected) CyberBlack else TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (passwords.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = "No credentials",
                        tint = CyberGray,
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Your encrypted vault is empty",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(passwords) { entry ->
                    PasswordVaultItem(entry) { viewModel.deletePassword(entry) }
                }
            }
        }
    }

    if (showAddDialog) {
        AddPasswordDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, user, pass, notes, cat ->
                viewModel.addPassword(title, user, pass, notes, cat)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun PasswordVaultItem(
    entry: PasswordEntry,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    val clipboardManager = LocalClipboardManager.current

    val decryptedTitle = remember(entry.title) { CryptoManager.decryptString(entry.title) }
    val decryptedUsername = remember(entry.username) { CryptoManager.decryptString(entry.username) }
    val decryptedPassword = remember(entry.password) { CryptoManager.decryptString(entry.password) }
    val decryptedNotes = remember(entry.notes) { CryptoManager.decryptString(entry.notes) }

    var passwordVisible by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CyberDark)
            .border(1.dp, CyberGray, RoundedCornerShape(14.dp))
            .clickable { expanded = !expanded }
            .padding(14.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(CyberCyan.copy(alpha = 0.1f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Lock",
                            tint = CyberCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = decryptedTitle,
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = decryptedUsername,
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(CyberCyan.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = entry.category,
                            color = CyberCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = CyberRed.copy(alpha = 0.8f))
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp)
                        .border(1.dp, CyberGray, RoundedCornerShape(8.dp))
                        .background(CyberGray.copy(alpha = 0.4f))
                        .padding(12.dp)
                ) {
                    Text(
                        text = "SECURED CREDENTIAL",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyberCyan,
                        fontFamily = FontFamily.Monospace
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Password Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("PASSWORD", fontSize = 9.sp, color = TextSecondary)
                            Text(
                                text = if (passwordVisible) decryptedPassword else "••••••••",
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Row {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.Info else Icons.Default.Lock,
                                    contentDescription = "Toggle password visibility",
                                    tint = TextSecondary
                                )
                            }
                            IconButton(onClick = {
                                clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(decryptedPassword))
                            }) {
                                Icon(Icons.Default.Share, contentDescription = "Copy password", tint = CyberCyan)
                            }
                        }
                    }

                    if (decryptedNotes.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Divider(color = CyberGray, thickness = 1.dp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("SECURE NOTES", fontSize = 9.sp, color = TextSecondary)
                        Text(
                            text = decryptedNotes,
                            color = TextPrimary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddPasswordDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Finance") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "ENCRYPT SECURE DATA",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = CyberCyan,
                fontFamily = FontFamily.Monospace
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Account Name (e.g. Chase Bank)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Username / Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        Text(
                            text = "GENERATE",
                            color = CyberCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable {
                                    password = generateSecurePassword()
                                }
                                .padding(8.dp)
                        )
                    }
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Encrypted Notes / Security Qs") },
                    modifier = Modifier.fillMaxWidth()
                )

                // Category Selector
                Text("CATEGORY", fontSize = 10.sp, color = TextSecondary)
                val categories = listOf("Finance", "Social", "Email", "Personal")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        val selected = cat == category
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) CyberCyan else CyberGray)
                                .clickable { category = cat }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = cat,
                                color = if (selected) CyberBlack else TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, username, password, notes, category) },
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan)
            ) {
                Text("ENCRYPT & SAVE", color = CyberBlack, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = TextSecondary)
            }
        },
        containerColor = CyberDark,
        shape = RoundedCornerShape(16.dp)
    )
}

fun generateSecurePassword(): String {
    val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%^&*"
    return (1..16)
        .map { chars.random() }
        .joinToString("")
}

// --- REAL-TIME SPAM SCANNER SCREEN ---
@Composable
fun ScannerScreen(viewModel: SecurityViewModel, apiKey: String) {
    var textToScan by remember { mutableStateOf("") }
    val isScanning by viewModel.isScanning.collectAsState()
    val result by viewModel.scanResult.collectAsState()

    val clipboardManager = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { viewModel.setScreen(AppScreen.DASHBOARD) },
                modifier = Modifier.background(CyberGray, CircleShape)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CyberCyan)
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column {
                Text(
                    text = "REAL-TIME SCAM MONITOR",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = CyberCyan,
                    letterSpacing = 1.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "AI Threat Interceptor",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Large Clipboard/Manual scanning block
        OutlinedTextField(
            value = textToScan,
            onValueChange = { textToScan = it },
            placeholder = {
                Text(
                    "Paste suspicious text, SMS copy, email excerpt, or URL link here for immediate AI scan evaluation...",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .testTag("scan_text_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyberCyan,
                unfocusedBorderColor = CyberGray
            ),
            shape = RoundedCornerShape(14.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Paste clipboard helper
            OutlinedButton(
                onClick = {
                    val clipboardText = clipboardManager.getText()?.text
                    if (clipboardText != null) {
                        textToScan = clipboardText
                    }
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CyberGray)
            ) {
                Icon(Icons.Default.Share, contentDescription = "Paste", tint = CyberCyan, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("PASTE CLIPBOARD", color = TextPrimary, fontSize = 12.sp)
            }

            Button(
                onClick = { viewModel.scanContent(textToScan, apiKey) },
                modifier = Modifier
                    .weight(1.2f)
                    .testTag("submit_scan_button"),
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Send, contentDescription = "Scan", tint = CyberBlack, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("RUN SCAN", color = CyberBlack, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (isScanning) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = CyberCyan, modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "DECODING CONTENT TRIGGERS...",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyberCyan,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                }
            }
        } else if (result != null) {
            ScanResultCard(result!!)
        } else {
            // Empty info card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(CyberDark)
                    .border(1.dp, CyberGray, RoundedCornerShape(16.dp))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = "Ready",
                        tint = CyberGray,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Ready to analyze threats.",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Enter any text or run simulator on the dashboard.",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun ScanResultCard(message: ScannedMessage) {
    val riskColor = when (message.riskLevel) {
        "HIGH" -> CyberRed
        "MEDIUM" -> CyberOrange
        else -> CyberGreen
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CyberDark)
            .border(2.dp, riskColor.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .padding(18.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "DETECTION THREAT LEVEL",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = riskColor,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${message.riskLevel} RISK",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = riskColor
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(riskColor.copy(alpha = 0.15f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = message.category.uppercase(),
                        color = riskColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Divider(color = CyberGray, thickness = 1.dp)
            Spacer(modifier = Modifier.height(14.dp))

            // Text Analysis Summary
            Text(
                text = "SCENARIO SUMMARY",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = CyberCyan,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = message.summary,
                color = TextPrimary,
                fontSize = 14.sp,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Action Advice
            Text(
                text = "ACTIONABLE MITIGATION",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = CyberCyan,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = message.actionAdvice,
                color = TextPrimary,
                fontSize = 14.sp,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(16.dp))
            Divider(color = CyberGray, thickness = 1.dp)
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Original Scan Source:",
                color = TextSecondary,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(CyberGray.copy(alpha = 0.5f))
                    .padding(8.dp)
            ) {
                Text(
                    text = message.originalText,
                    color = TextPrimary,
                    fontSize = 12.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// --- HISTORY / LOGS SCREEN ---
@Composable
fun HistoryScreen(viewModel: SecurityViewModel) {
    val history by viewModel.scanHistory.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { viewModel.setScreen(AppScreen.DASHBOARD) },
                modifier = Modifier.background(CyberGray, CircleShape)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CyberCyan)
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column {
                Text(
                    text = "SECURITY INTERCEPTIONS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = CyberCyan,
                    letterSpacing = 1.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "Threat History Logs",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (history.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = "Safe logs",
                        tint = CyberGreen.copy(alpha = 0.5f),
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No threats detected yet",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(history) { log ->
                    HistoryLogItem(log) { viewModel.deleteHistoryMessage(log.id) }
                }
            }
        }
    }
}

@Composable
fun HistoryLogItem(
    log: ScannedMessage,
    onDelete: () -> Unit
) {
    val riskColor = when (log.riskLevel) {
        "HIGH" -> CyberRed
        "MEDIUM" -> CyberOrange
        else -> CyberGreen
    }

    var showDetails by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CyberDark)
            .border(1.dp, CyberGray, RoundedCornerShape(14.dp))
            .clickable { showDetails = !showDetails }
            .padding(14.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(riskColor, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = log.originalText,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${log.category.uppercase()} • ${log.riskLevel} RISK",
                            color = riskColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete Log", tint = CyberRed.copy(alpha = 0.8f))
                }
            }

            AnimatedVisibility(visible = showDetails) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .border(1.dp, CyberGray, RoundedCornerShape(8.dp))
                        .background(CyberGray.copy(alpha = 0.3f))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "AI ANALYSIS SUMMARY",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyberCyan,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = log.summary,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "SAFETY MITIGATION ADVICE",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyberCyan,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = log.actionAdvice,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}
