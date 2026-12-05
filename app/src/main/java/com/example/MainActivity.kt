package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.IconBoxStyle
import com.example.data.model.UpiPayee
import com.example.ui.SwiftPayViewModel
import com.example.ui.components.BoxedIcon
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MyQrScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PayAmountScreen
import com.example.ui.screens.ReceiptScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.UpiPinScreen
import com.example.ui.theme.SwiftPayTheme
import com.example.util.UpiQrParser

object Routes {
    const val LOGIN = "login"
    const val HOME = "home"
    const val HISTORY = "history"
    const val SCANNER = "scanner"
    const val MY_QR = "my_qr"
    const val PAY_AMOUNT = "pay_amount"
    const val UPI_PIN = "upi_pin"
    const val RECEIPT_FRESH = "receipt_fresh"
    const val RECEIPT_VIEW = "receipt_view"
    const val NOTIFICATIONS = "notifications"
    const val SETTINGS = "settings"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SwiftPayApp()
        }
    }
}

@Composable
fun SwiftPayApp(
    viewModel: SwiftPayViewModel = viewModel()
) {
    val userAccount by viewModel.userAccount.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val unreadNotificationCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()
    val incomingPaymentReceived by viewModel.incomingPaymentReceived.collectAsStateWithLifecycle()
    val activePayee by viewModel.activePayee.collectAsStateWithLifecycle()
    val amountText by viewModel.activeAmountRupees.collectAsStateWithLifecycle()
    val noteText by viewModel.activeNote.collectAsStateWithLifecycle()
    val pinPurpose by viewModel.pinPurpose.collectAsStateWithLifecycle()
    val isProcessing by viewModel.isProcessing.collectAsStateWithLifecycle()
    val activeReceipt by viewModel.activeReceipt.collectAsStateWithLifecycle()
    val balanceRevealed by viewModel.balanceRevealed.collectAsStateWithLifecycle()
    val snackMessage by viewModel.snackMessage.collectAsStateWithLifecycle()
    val isDecodingGallery by viewModel.isDecodingGallery.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackMessage) {
        val msg = snackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackMessage()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    LaunchedEffect(userAccount.isLoggedIn) {
        if (!userAccount.isLoggedIn && currentRoute != null && currentRoute != Routes.LOGIN) {
            navController.navigate(Routes.LOGIN) {
                popUpTo(0) { inclusive = true }
            }
        } else if (userAccount.isLoggedIn && currentRoute == Routes.LOGIN) {
            navController.navigate(Routes.HOME) {
                popUpTo(Routes.LOGIN) { inclusive = true }
            }
        }
    }

    SwiftPayTheme(darkTheme = userAccount.isDarkTheme) {
        val showMainNav = currentRoute == Routes.HOME || currentRoute == Routes.HISTORY

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 720.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (showMainNav && !isWideScreen) {
                        SwiftPayBottomBar(
                            currentRoute = currentRoute,
                            iconBoxStyle = userAccount.iconBoxStyle,
                            onSelectHome = {
                                navController.navigate(Routes.HOME) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onScanClick = { navController.navigate(Routes.SCANNER) },
                            onSelectHistory = {
                                navController.navigate(Routes.HISTORY) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (showMainNav && isWideScreen) {
                        NavigationRail(
                            modifier = Modifier
                                .fillMaxHeight()
                                .statusBarsPadding()
                                .navigationBarsPadding(),
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            Spacer(modifier = Modifier.height(16.dp))
                            NavigationRailItem(
                                selected = currentRoute == Routes.HOME,
                                onClick = {
                                    navController.navigate(Routes.HOME) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    BoxedIcon(
                                        icon = if (currentRoute == Routes.HOME) Icons.Filled.Home else Icons.Outlined.Home,
                                        contentDescription = "Home",
                                        style = userAccount.iconBoxStyle,
                                        boxSize = 34.dp,
                                        iconSize = 18.dp
                                    )
                                },
                                label = { Text("Home") }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            NavigationRailItem(
                                selected = false,
                                onClick = { navController.navigate(Routes.SCANNER) },
                                icon = {
                                    BoxedIcon(
                                        icon = Icons.Filled.QrCodeScanner,
                                        contentDescription = "Scan & Pay",
                                        style = userAccount.iconBoxStyle,
                                        boxSize = 34.dp,
                                        iconSize = 18.dp
                                    )
                                },
                                label = { Text("Scan") }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            NavigationRailItem(
                                selected = currentRoute == Routes.HISTORY,
                                onClick = {
                                    navController.navigate(Routes.HISTORY) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    BoxedIcon(
                                        icon = if (currentRoute == Routes.HISTORY) Icons.Filled.History else Icons.Outlined.History,
                                        contentDescription = "History",
                                        style = userAccount.iconBoxStyle,
                                        boxSize = 34.dp,
                                        iconSize = 18.dp
                                    )
                                },
                                label = { Text("History") }
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = if (userAccount.isLoggedIn) Routes.HOME else Routes.LOGIN,
                            enterTransition = { fadeIn(animationSpec = tween(90)) },
                            exitTransition = { fadeOut(animationSpec = tween(90)) },
                            popEnterTransition = { fadeIn(animationSpec = tween(90)) },
                            popExitTransition = { fadeOut(animationSpec = tween(90)) }
                        ) {
                            composable(Routes.LOGIN) {
                                LoginScreen(
                                    onLoginSuccess = { mobile, name ->
                                        viewModel.loginWithMobile(mobile, name)
                                    },
                                    onQuickDemoLogin = {
                                        viewModel.loginQuickDemo()
                                    }
                                )
                            }

                            composable(Routes.HOME) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .statusBarsPadding()
                                ) {
                                    HomeScreen(
                                        userAccount = userAccount,
                                        recentTransactions = transactions,
                                        contacts = contacts,
                                        selfAccounts = viewModel.selfAccounts,
                                        unreadNotificationCount = unreadNotificationCount,
                                        incomingPaymentReceived = incomingPaymentReceived,
                                        balanceRevealed = balanceRevealed,
                                        onHideBalance = { viewModel.hideBalance() },
                                        onCheckBalanceClick = {
                                            viewModel.preparePinForBalanceCheck()
                                            navController.navigate(Routes.UPI_PIN)
                                        },
                                        onScanQrClick = { navController.navigate(Routes.SCANNER) },
                                        onMyQrClick = { navController.navigate(Routes.MY_QR) },
                                        onHistoryClick = {
                                            navController.navigate(Routes.HISTORY) {
                                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        onNotificationsClick = { navController.navigate(Routes.NOTIFICATIONS) },
                                        onSettingsClick = { navController.navigate(Routes.SETTINGS) },
                                        onToggleTheme = { viewModel.toggleDarkTheme() },
                                        onToggleIconBoxStyle = { viewModel.toggleIconBoxStyle() },
                                        onUpdateUserName = { viewModel.updateUserName(it) },
                                        onAddContact = { name, upi, note, onDone, onError ->
                                            viewModel.addContact(
                                                name = name,
                                                upiId = upi,
                                                note = note,
                                                onSuccess = { onDone() },
                                                onError = onError
                                            )
                                        },
                                        onDeleteContact = { viewModel.deleteContact(it) },
                                        onSelectSavedContact = { contact ->
                                            viewModel.startPaymentFromSavedContact(contact)
                                            navController.navigate(Routes.PAY_AMOUNT)
                                        },
                                        onSelectSelfAccount = { acc ->
                                            viewModel.startSelfTransfer(acc)
                                            navController.navigate(Routes.PAY_AMOUNT)
                                        },
                                        onManualPayeeEntered = { payee ->
                                            viewModel.startPaymentToPayee(payee)
                                            navController.navigate(Routes.PAY_AMOUNT)
                                        },
                                        onOpenReceipt = { txn ->
                                            viewModel.openReceiptForTransaction(txn)
                                            navController.navigate(Routes.RECEIPT_VIEW)
                                        },
                                        onShowMessage = { viewModel.showMessage(it) }
                                    )
                                }
                            }

                            composable(Routes.HISTORY) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .statusBarsPadding()
                                ) {
                                    HistoryScreen(
                                        transactions = transactions,
                                        onOpenReceipt = { txn ->
                                            viewModel.openReceiptForTransaction(txn)
                                            navController.navigate(Routes.RECEIPT_VIEW)
                                        }
                                    )
                                }
                            }

                            composable(Routes.SCANNER) {
                                ScannerScreen(
                                    sampleQrPayloads = viewModel.sampleQrPayloads,
                                    isDecodingGallery = isDecodingGallery,
                                    onBack = { navController.popBackStack() },
                                    onPayeeResolved = { payee ->
                                        viewModel.startPaymentToPayee(payee)
                                        navController.navigate(Routes.PAY_AMOUNT) {
                                            popUpTo(Routes.SCANNER) { inclusive = true }
                                        }
                                    },
                                    onScannerPaymentReceived = { raw ->
                                        viewModel.onScannerPaymentReceived(raw, context) {
                                            navController.navigate(Routes.RECEIPT_FRESH) {
                                                popUpTo(Routes.SCANNER) { inclusive = true }
                                            }
                                        }
                                    },
                                    onGalleryImageSelected = { uri ->
                                        viewModel.decodeGalleryQr(
                                            context = context,
                                            uri = uri,
                                            onIncomingReceived = { raw ->
                                                viewModel.onScannerPaymentReceived(raw, context) {
                                                    navController.navigate(Routes.RECEIPT_FRESH) {
                                                        popUpTo(Routes.SCANNER) { inclusive = true }
                                                    }
                                                }
                                            },
                                            onDecoded = { payee ->
                                                viewModel.startPaymentToPayee(payee)
                                                navController.navigate(Routes.PAY_AMOUNT) {
                                                    popUpTo(Routes.SCANNER) { inclusive = true }
                                                }
                                            }
                                        )
                                    },
                                    onInvalidQrMessage = { msg -> viewModel.showMessage(msg) }
                                )
                            }

                            composable(Routes.MY_QR) {
                                if (incomingPaymentReceived) {
                                    MyQrScreen(
                                        userAccount = userAccount,
                                        onBack = { navController.popBackStack() },
                                        onToggleDetails = { viewModel.toggleReceiveDetails() },
                                        onShowMessage = { viewModel.showMessage(it) }
                                    )
                                }
                            }

                            composable(Routes.PAY_AMOUNT) {
                                val payee = activePayee
                                if (payee != null) {
                                    PayAmountScreen(
                                        payee = payee,
                                        userAccount = userAccount,
                                        amountText = amountText,
                                        noteText = noteText,
                                        onAmountChange = viewModel::updateAmountInput,
                                        onQuickAddAmount = viewModel::addQuickAmount,
                                        onNoteChange = viewModel::updateNoteInput,
                                        onBack = { navController.popBackStack() },
                                        onProceedToPin = {
                                            viewModel.preparePinForPayment()
                                            navController.navigate(Routes.UPI_PIN)
                                        }
                                    )
                                }
                            }

                            composable(Routes.UPI_PIN) {
                                UpiPinScreen(
                                    userAccount = userAccount,
                                    pinPurpose = pinPurpose,
                                    payee = activePayee,
                                    amountPaise = viewModel.activeAmountPaise(),
                                    isProcessing = isProcessing,
                                    onBack = { navController.popBackStack() },
                                    onCancelProcessing = { viewModel.cancelProcessing() },
                                    onSubmitPin = { pin, onPinError ->
                                        viewModel.verifyPinAndProceed(
                                            enteredPin = pin,
                                            context = context,
                                            onBalanceVerified = {
                                                navController.popBackStack()
                                            },
                                            onPaymentSuccess = {
                                                navController.navigate(Routes.RECEIPT_FRESH) {
                                                    popUpTo(Routes.HOME) { inclusive = false }
                                                }
                                            },
                                            onPinError = onPinError
                                        )
                                    }
                                )
                            }

                            composable(Routes.RECEIPT_FRESH) {
                                val txn = activeReceipt
                                if (txn != null) {
                                    ReceiptScreen(
                                        transaction = txn,
                                        userAccount = userAccount,
                                        isFreshConfirmation = true,
                                        onDone = {
                                            navController.navigate(Routes.HOME) {
                                                popUpTo(Routes.HOME) { inclusive = true }
                                            }
                                        },
                                        onPayAgain = { oldTxn ->
                                            val bank = UpiQrParser.detectBankFromUpiId(oldTxn.counterpartyUpiId)
                                            viewModel.startPaymentToPayee(
                                                UpiPayee(
                                                    name = oldTxn.counterpartyName,
                                                    bankingName = oldTxn.counterpartyBankingName,
                                                    upiId = oldTxn.counterpartyUpiId,
                                                    bankName = bank.bankName,
                                                    bankShortCode = bank.shortCode,
                                                    isVerified = true
                                                )
                                            )
                                            navController.navigate(Routes.PAY_AMOUNT) {
                                                popUpTo(Routes.HOME) { inclusive = false }
                                            }
                                        },
                                        onShowMessage = { viewModel.showMessage(it) }
                                    )
                                }
                            }

                            composable(Routes.RECEIPT_VIEW) {
                                val txn = activeReceipt
                                if (txn != null) {
                                    ReceiptScreen(
                                        transaction = txn,
                                        userAccount = userAccount,
                                        isFreshConfirmation = false,
                                        onDone = { navController.popBackStack() },
                                        onPayAgain = { oldTxn ->
                                            val bank = UpiQrParser.detectBankFromUpiId(oldTxn.counterpartyUpiId)
                                            viewModel.startPaymentToPayee(
                                                UpiPayee(
                                                    name = oldTxn.counterpartyName,
                                                    bankingName = oldTxn.counterpartyBankingName,
                                                    upiId = oldTxn.counterpartyUpiId,
                                                    bankName = bank.bankName,
                                                    bankShortCode = bank.shortCode,
                                                    isVerified = true
                                                )
                                            )
                                            navController.navigate(Routes.PAY_AMOUNT)
                                        },
                                        onShowMessage = { viewModel.showMessage(it) }
                                    )
                                }
                            }

                            composable(Routes.NOTIFICATIONS) {
                                NotificationsScreen(
                                    userAccount = userAccount,
                                    notifications = notifications,
                                    onBack = { navController.popBackStack() },
                                    onToggleSound = { viewModel.setSoundEnabled(it) },
                                    onMarkAllRead = { viewModel.markAllNotificationsRead() },
                                    onClearAll = { viewModel.clearAllNotifications() },
                                    onNotificationClick = { alert ->
                                        viewModel.openNotificationReceipt(alert) {
                                            navController.navigate(Routes.RECEIPT_VIEW)
                                        }
                                    }
                                )
                            }

                            composable(Routes.SETTINGS) {
                                SettingsScreen(
                                    userAccount = userAccount,
                                    onBack = { navController.popBackStack() },
                                    onUpdateUserName = { viewModel.updateUserName(it) },
                                    onToggleTheme = { viewModel.toggleDarkTheme() },
                                    onToggleIconBoxStyle = { viewModel.toggleIconBoxStyle() },
                                    onToggleSound = { viewModel.setSoundEnabled(it) },
                                    onToggleHaptics = { viewModel.setHapticsEnabled(it) },
                                    onUpdatePin = { viewModel.updatePin(it) },
                                    onLogout = { viewModel.logout() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwiftPayBottomBar(
    currentRoute: String?,
    iconBoxStyle: IconBoxStyle,
    onSelectHome: () -> Unit,
    onScanClick: () -> Unit,
    onSelectHistory: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavigationBarItem(
                    selected = currentRoute == Routes.HOME,
                    onClick = onSelectHome,
                    icon = {
                        BoxedIcon(
                            icon = if (currentRoute == Routes.HOME) Icons.Filled.Home else Icons.Outlined.Home,
                            contentDescription = "Home",
                            style = if (currentRoute == Routes.HOME) IconBoxStyle.SOLID else iconBoxStyle,
                            boxSize = 32.dp,
                            iconSize = 18.dp,
                            cornerRadius = 9.dp
                        )
                    },
                    label = { Text("Home") },
                    modifier = Modifier.testTag("nav_home")
                )

                // Prominent Central Boxed Scan & Pay QR Button
                Surface(
                    onClick = onScanClick,
                    shape = RoundedCornerShape(16.dp),
                    color = if (iconBoxStyle == IconBoxStyle.SOLID) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    contentColor = if (iconBoxStyle == IconBoxStyle.SOLID) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("nav_scan_qr")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.QrCodeScanner,
                            contentDescription = "Scan & Pay",
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                NavigationBarItem(
                    selected = currentRoute == Routes.HISTORY,
                    onClick = onSelectHistory,
                    icon = {
                        BoxedIcon(
                            icon = if (currentRoute == Routes.HISTORY) Icons.Filled.History else Icons.Outlined.History,
                            contentDescription = "History",
                            style = if (currentRoute == Routes.HISTORY) IconBoxStyle.SOLID else iconBoxStyle,
                            boxSize = 32.dp,
                            iconSize = 18.dp,
                            cornerRadius = 9.dp
                        )
                    },
                    label = { Text("History") },
                    modifier = Modifier.testTag("nav_history")
                )
            }
        }
    }
}
