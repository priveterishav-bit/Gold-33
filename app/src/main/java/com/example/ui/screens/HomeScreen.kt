package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.IndeterminateCheckBox
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.ContactEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.IconBoxStyle
import com.example.data.model.SelfAccount
import com.example.data.model.TransactionType
import com.example.data.model.UpiPayee
import com.example.data.model.UserAccount
import com.example.ui.components.AvatarMonogram
import com.example.ui.components.BoxedIcon
import com.example.ui.components.MonoCard
import com.example.ui.components.PrototypeBadge
import com.example.ui.components.SwiftPayLogoMark
import com.example.ui.theme.MonoFontFamily
import com.example.util.IndianCurrencyFormatter
import com.example.util.UpiQrParser

@Composable
fun HomeScreen(
    userAccount: UserAccount,
    recentTransactions: List<TransactionEntity>,
    contacts: List<ContactEntity>,
    selfAccounts: List<SelfAccount>,
    unreadNotificationCount: Int,
    incomingPaymentReceived: Boolean,
    balanceRevealed: Boolean,
    onHideBalance: () -> Unit,
    onCheckBalanceClick: () -> Unit,
    onScanQrClick: () -> Unit,
    onMyQrClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleIconBoxStyle: () -> Unit,
    onUpdateUserName: (String) -> Unit,
    onAddContact: (name: String, upiId: String, note: String, onDone: () -> Unit, onError: (String) -> Unit) -> Unit,
    onDeleteContact: (String) -> Unit,
    onSelectSavedContact: (ContactEntity) -> Unit,
    onSelectSelfAccount: (SelfAccount) -> Unit,
    onManualPayeeEntered: (UpiPayee) -> Unit,
    onOpenReceipt: (TransactionEntity) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var showEditNameDialog by remember { mutableStateOf(false) }
    var showBankOrUpiDialog by remember { mutableStateOf(false) }
    var showSelfTransferDialog by remember { mutableStateOf(false) }
    var showAddContactForm by remember { mutableStateOf(false) }
    var contactSearchQuery by remember { mutableStateOf("") }

    val filteredContacts = remember(contacts, contactSearchQuery) {
        val q = contactSearchQuery.trim().lowercase()
        if (q.isEmpty()) contacts
        else contacts.filter {
            it.name.lowercase().contains(q) ||
                it.upiId.lowercase().contains(q) ||
                it.note.lowercase().contains(q)
        }
    }

    val directSearchPayee = remember(contactSearchQuery) {
        val trimmed = contactSearchQuery.trim()
        if (trimmed.contains("@") || trimmed.filter { it.isDigit() }.length == 10) {
            UpiQrParser.parseRawPayload(trimmed)
        } else null
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Header with one-tap Edit Name and Icon Box Style Toggle
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onSettingsClick)
                                .testTag("home_profile_button")
                        ) {
                            AvatarMonogram(name = userAccount.userName, size = 40.dp, inverted = true)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showEditNameDialog = true }
                                    .testTag("home_edit_name_button")
                            ) {
                                Text(
                                    text = userAccount.userName,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit account holder name",
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                PrototypeBadge()
                            }
                            Text(
                                text = "${userAccount.bankName} • ${userAccount.maskedAccountNumber}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Top-level Icon Box Style Toggle (Solid Box vs Outline Box)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            onClick = onToggleIconBoxStyle,
                            modifier = Modifier.testTag("home_icon_style_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (userAccount.iconBoxStyle == IconBoxStyle.SOLID) {
                                        Icons.Filled.IndeterminateCheckBox
                                    } else {
                                        Icons.Filled.CheckBoxOutlineBlank
                                    },
                                    contentDescription = "Toggle boxed icon style",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (userAccount.iconBoxStyle == IconBoxStyle.SOLID) "Solid" else "Outline",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        IconButton(
                            onClick = onNotificationsClick,
                            modifier = Modifier.testTag("home_notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadNotificationCount > 0) {
                                        Badge {
                                            Text(
                                                text = if (unreadNotificationCount > 9) "9+" else unreadNotificationCount.toString()
                                            )
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsNone,
                                    contentDescription = stringResource(R.string.cd_notifications)
                                )
                            }
                        }

                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier.testTag("home_theme_toggle")
                        ) {
                            Icon(
                                imageVector = if (userAccount.isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = stringResource(R.string.cd_theme_toggle)
                            )
                        }
                    }
                }
            }

            // Primary Account & UPI ID Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SwiftPayLogoMark(
                                    size = 34.dp,
                                    containerColor = MaterialTheme.colorScheme.onPrimary,
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Linked Bank Account",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f)
                                    )
                                    Text(
                                        text = "${userAccount.bankName} (${userAccount.maskedAccountNumber})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                            if (incomingPaymentReceived) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                                    onClick = onMyQrClick,
                                    modifier = Modifier.testTag("home_my_qr_chip")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.QrCode2,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "My QR",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = "ACCOUNT BALANCE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.65f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))

                        AnimatedVisibility(
                            visible = balanceRevealed,
                            enter = fadeIn(tween(90)),
                            exit = fadeOut(tween(90))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = IndianCurrencyFormatter.formatPaise(
                                        userAccount.balancePaise,
                                        includeDecimalsIfWhole = true
                                    ),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.testTag("revealed_balance_text")
                                )
                                IconButton(onClick = onHideBalance) {
                                    Icon(
                                        imageVector = Icons.Filled.VisibilityOff,
                                        contentDescription = "Hide balance",
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }

                        if (!balanceRevealed) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "₹ •••••••",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    contentColor = MaterialTheme.colorScheme.primary,
                                    onClick = onCheckBalanceClick,
                                    modifier = Modifier.testTag("card_check_balance_button")
                                ) {
                                    Text(
                                        text = "Check Balance",
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.1f),
                            onClick = {
                                clipboard.setText(AnnotatedString(userAccount.upiId))
                                onShowMessage("Copied ${userAccount.upiId}")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("copy_upi_id_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "UPI ID: ${userAccount.upiId}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy),
                                    modifier = Modifier.size(15.dp),
                                    tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }

            // Boxed Icon Quick Action Grid
            item {
                Text(
                    text = "Transfer & Pay",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionTile(
                            icon = Icons.Filled.QrCodeScanner,
                            label = "Scan Any QR",
                            iconBoxStyle = userAccount.iconBoxStyle,
                            onClick = onScanQrClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("action_scan_qr")
                        )
                        QuickActionTile(
                            icon = Icons.Filled.Person,
                            label = "Add Contact",
                            iconBoxStyle = userAccount.iconBoxStyle,
                            onClick = { showAddContactForm = !showAddContactForm },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("action_pay_contact")
                        )
                        QuickActionTile(
                            icon = Icons.Filled.AlternateEmail,
                            label = "To Bank / UPI",
                            iconBoxStyle = userAccount.iconBoxStyle,
                            onClick = { showBankOrUpiDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("action_pay_upi")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionTile(
                            icon = Icons.Filled.SwapHoriz,
                            label = "Self Transfer",
                            iconBoxStyle = userAccount.iconBoxStyle,
                            onClick = { showSelfTransferDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("action_self_transfer")
                        )
                        QuickActionTile(
                            icon = Icons.Filled.AccountBalanceWallet,
                            label = "Check Balance",
                            iconBoxStyle = userAccount.iconBoxStyle,
                            onClick = onCheckBalanceClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("action_check_balance")
                        )
                        if (incomingPaymentReceived) {
                            QuickActionTile(
                                icon = Icons.Filled.QrCode2,
                                label = "Receive / My QR",
                                iconBoxStyle = userAccount.iconBoxStyle,
                                onClick = onMyQrClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("action_my_qr")
                            )
                        } else {
                            QuickActionTile(
                                icon = Icons.Filled.ReceiptLong,
                                label = "History",
                                iconBoxStyle = userAccount.iconBoxStyle,
                                onClick = onHistoryClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("action_history")
                            )
                        }
                    }
                }
            }

            // Contacts & Live UPI ID Search (starts empty by default)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Contacts & UPI Search",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    OutlinedButton(
                        onClick = { showAddContactForm = !showAddContactForm },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("home_add_contact_toggle")
                    ) {
                        Icon(
                            imageVector = if (showAddContactForm) Icons.Filled.Close else Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (showAddContactForm) "Close" else "+ Add Contact",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = contactSearchQuery,
                    onValueChange = { contactSearchQuery = it },
                    placeholder = { Text("Search saved contacts or enter name@bank") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (contactSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { contactSearchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_contact_search_input")
                )

                // Direct pay action when typing a valid UPI ID or 10-digit number
                if (directSearchPayee != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        onClick = { onManualPayeeEntered(directSearchPayee) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("direct_search_pay_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pay ${directSearchPayee.upiId}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Text(
                                    text = "${directSearchPayee.bankName} • Direct UPI Transfer",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Pay directly",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }

                // Inline '+ Add Contact' form
                AnimatedVisibility(
                    visible = showAddContactForm,
                    enter = fadeIn(tween(100)),
                    exit = fadeOut(tween(100))
                ) {
                    var cName by remember { mutableStateOf("") }
                    var cUpi by remember { mutableStateOf("") }
                    var cNote by remember { mutableStateOf("") }
                    var cError by remember { mutableStateOf<String?>(null) }

                    MonoCard(
                        elevated = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                    ) {
                        Text("New Contact", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = cName,
                            onValueChange = { cName = it; cError = null },
                            label = { Text("Name") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_contact_name_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = cUpi,
                            onValueChange = { cUpi = it; cError = null },
                            label = { Text("UPI ID (e.g. alex@okicici)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_contact_upi_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = cNote,
                            onValueChange = { cNote = it },
                            label = { Text("Default Note (optional)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_contact_note_input")
                        )
                        if (cError != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = cError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                onAddContact(
                                    cName,
                                    cUpi,
                                    cNote,
                                    {
                                        cName = ""
                                        cUpi = ""
                                        cNote = ""
                                        showAddContactForm = false
                                    },
                                    { err -> cError = err }
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("save_contact_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Save Contact", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (filteredContacts.isEmpty()) {
                    MonoCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (contacts.isEmpty()) "No saved contacts yet" else "No matching contacts",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (contacts.isEmpty()) {
                                "Tap '+ Add Contact' to save frequent payees, or type any name@bank UPI ID above."
                            } else {
                                "Try another name or type a full UPI ID to pay directly."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (filteredContacts.isNotEmpty()) {
                items(filteredContacts, key = { it.id }) { contact ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        onClick = { onSelectSavedContact(contact) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("saved_contact_${contact.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AvatarMonogram(name = contact.name, size = 40.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(contact.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${contact.upiId} • ${contact.bankName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onDeleteContact(contact.id) },
                                modifier = Modifier.testTag("delete_contact_${contact.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Remove contact",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Recent Transactions Preview
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Activity",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(
                        onClick = onHistoryClick,
                        modifier = Modifier.testTag("home_see_all_history")
                    ) {
                        Text("History")
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))

                if (recentTransactions.isEmpty()) {
                    MonoCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No simulated transactions yet",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Scan any UPI QR code, add a contact, or enter a UPI ID to get started.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            items(recentTransactions.take(4), key = { it.id }) { txn ->
                TransactionRowCard(
                    txn = txn,
                    onClick = { onOpenReceipt(txn) }
                )
            }

            item {
                Text(
                    text = stringResource(R.string.prototype_footer_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )
            }
        }
    }

    if (showEditNameDialog) {
        var editedName by remember(userAccount.userName) { mutableStateOf(userAccount.userName) }
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = { Text("Edit Account Holder Name") },
            text = {
                OutlinedTextField(
                    value = editedName,
                    onValueChange = { editedName = it.take(28) },
                    label = { Text("Holder Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_holder_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateUserName(editedName)
                        showEditNameDialog = false
                    },
                    modifier = Modifier.testTag("save_holder_name_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showBankOrUpiDialog) {
        var manualInput by remember { mutableStateOf("") }
        var manualError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showBankOrUpiDialog = false },
            title = { Text("Pay UPI ID or Mobile Number") },
            text = {
                Column {
                    Text(
                        text = "Enter a UPI ID (e.g. merchant@okicici) or 10-digit mobile number.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = manualInput,
                        onValueChange = {
                            manualInput = it
                            manualError = null
                        },
                        label = { Text("UPI ID / Mobile") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_upi_dialog_input")
                    )
                    if (manualError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = manualError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = UpiQrParser.parseRawPayload(manualInput)
                        if (parsed == null) {
                            manualError = "Enter a valid UPI ID (name@bank) or 10-digit number."
                        } else {
                            showBankOrUpiDialog = false
                            onManualPayeeEntered(parsed)
                        }
                    },
                    modifier = Modifier.testTag("manual_upi_dialog_continue")
                ) {
                    Text("Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBankOrUpiDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showSelfTransferDialog) {
        AlertDialog(
            onDismissRequest = { showSelfTransferDialog = false },
            title = { Text("Self Account Transfer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    selfAccounts.forEach { acc ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            onClick = {
                                showSelfTransferDialog = false
                                onSelectSelfAccount(acc)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BoxedIcon(
                                    icon = Icons.Filled.AccountBalance,
                                    contentDescription = null,
                                    style = userAccount.iconBoxStyle,
                                    boxSize = 36.dp,
                                    iconSize = 18.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(acc.bankName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${acc.maskedAccountNumber} • ${acc.upiId}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSelfTransferDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    iconBoxStyle: IconBoxStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(94.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            BoxedIcon(
                icon = icon,
                contentDescription = label,
                style = iconBoxStyle,
                boxSize = 38.dp,
                iconSize = 19.dp,
                cornerRadius = 10.dp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun TransactionRowCard(
    txn: TransactionEntity,
    onClick: () -> Unit
) {
    val isCredit = txn.type == TransactionType.CREDIT.name
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("txn_row_${txn.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvatarMonogram(name = txn.counterpartyName, size = 44.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = txn.counterpartyName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${txn.accountLabel} • ${txn.accountBankName} • ${IndianCurrencyFormatter.formatShortTime(txn.timestampMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${if (isCredit) "+" else "-"}${IndianCurrencyFormatter.formatPaise(txn.amountPaise)}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    ),
                    color = if (isCredit) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isCredit) "Received" else "Paid",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
