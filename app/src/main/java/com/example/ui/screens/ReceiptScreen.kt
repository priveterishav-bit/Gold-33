package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.model.UserAccount
import com.example.ui.components.CopyableMonoField
import com.example.ui.components.MonoCard
import com.example.ui.components.PrototypeBadge
import com.example.util.IndianCurrencyFormatter
import kotlinx.coroutines.delay

@Composable
fun ReceiptScreen(
    transaction: TransactionEntity,
    userAccount: UserAccount,
    isFreshConfirmation: Boolean,
    onDone: () -> Unit,
    onPayAgain: (TransactionEntity) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val isCredit = transaction.type == TransactionType.CREDIT.name

    val checkScale = remember { Animatable(0.55f) }
    LaunchedEffect(transaction.id) {
        checkScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessHigh
            )
        )
    }

    var remainingSeconds by remember(transaction.id, isFreshConfirmation) {
        mutableIntStateOf(if (isFreshConfirmation) 10 else 0)
    }
    var timerPaused by remember { mutableStateOf(false) }
    var showShareOptions by remember { mutableStateOf(false) }

    LaunchedEffect(transaction.id, isFreshConfirmation, timerPaused) {
        if (isFreshConfirmation && !timerPaused && remainingSeconds > 0) {
            while (remainingSeconds > 0) {
                delay(1000L)
                remainingSeconds--
            }
            onDone()
        }
    }

    val receiptShareText = remember(transaction, userAccount) {
        buildString {
            appendLine("[SIMULATED / PROTOTYPE RECEIPT]")
            appendLine(if (isCredit) "Swift Pay — Payment Received" else "Swift Pay — Payment Successful")
            appendLine("Amount: ${IndianCurrencyFormatter.formatPaise(transaction.amountPaise, true)}")
            appendLine("Amount in Words: ${IndianCurrencyFormatter.amountInWords(transaction.amountPaise)}")
            appendLine("${if (isCredit) "From" else "To"}: ${transaction.counterpartyName} (${transaction.counterpartyUpiId})")
            appendLine("${transaction.accountLabel}: ${transaction.accountBankName} ${transaction.maskedAccountNumber}")
            appendLine("UPI Ref No. (UTR): ${transaction.utrNumber}")
            appendLine("Transaction ID: ${transaction.id}")
            appendLine("Date: ${IndianCurrencyFormatter.formatTimestamp(transaction.timestampMillis)}")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PrototypeBadge(
                text = stringResource(R.string.prototype_receipt_banner),
                inverted = true,
                modifier = Modifier.testTag("receipt_prototype_banner")
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (isFreshConfirmation) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (timerPaused) {
                                    "Confirmation held open"
                                } else {
                                    "Confirmation screen • ${remainingSeconds}s remaining"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = { timerPaused = !timerPaused },
                                modifier = Modifier.testTag("receipt_hold_toggle")
                            ) {
                                Text(if (timerPaused) "Resume Timer" else "Keep Open")
                            }
                        }
                        if (!timerPaused) {
                            LinearProgressIndicator(
                                progress = { remainingSeconds / 10f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }

            Box(
                modifier = Modifier
                    .size(72.dp)
                    .scale(checkScale.value)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Success",
                    tint = MaterialTheme.colorScheme.onTertiary,
                    modifier = Modifier.size(38.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = if (isCredit) "Payment Received" else "Payment Successful",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("receipt_status_title")
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = IndianCurrencyFormatter.formatTimestamp(transaction.timestampMillis),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = IndianCurrencyFormatter.formatPaise(transaction.amountPaise, includeDecimalsIfWhole = true),
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 42.sp),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.testTag("receipt_amount_text")
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = IndianCurrencyFormatter.amountInWords(transaction.amountPaise),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            MonoCard(
                elevated = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isCredit) "FROM" else "TO",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = transaction.counterpartyName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${transaction.counterpartyUpiId} • ${transaction.counterpartyBankName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 14.dp),
                    color = MaterialTheme.colorScheme.outline
                )

                Text(
                    text = transaction.accountLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${userAccount.userName} (${transaction.accountBankName} ${transaction.maskedAccountNumber})",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "UPI ID: ${userAccount.upiId}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Account Balance: ${IndianCurrencyFormatter.formatPaise(transaction.balanceAfterPaise, true)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 14.dp),
                    color = MaterialTheme.colorScheme.outline
                )

                CopyableMonoField(
                    label = "UPI Ref No. (UTR)",
                    value = transaction.utrNumber,
                    onCopy = {
                        clipboard.setText(AnnotatedString(it))
                        onShowMessage("Copied UTR $it")
                    },
                    testTag = "copy_utr_button"
                )

                Spacer(modifier = Modifier.height(8.dp))

                CopyableMonoField(
                    label = "Transaction ID",
                    value = transaction.id,
                    onCopy = {
                        clipboard.setText(AnnotatedString(it))
                        onShowMessage("Copied ${transaction.id}")
                    },
                    testTag = "copy_txn_id_button"
                )

                if (transaction.note.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Note",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = transaction.note,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        timerPaused = true
                        showShareOptions = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("share_receipt_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share")
                }

                if (!isCredit) {
                    OutlinedButton(
                        onClick = {
                            timerPaused = true
                            onPayAgain(transaction)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("pay_again_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pay Again")
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onDone,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("receipt_done_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Done", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.prototype_footer_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }

    if (showShareOptions) {
        AlertDialog(
            onDismissRequest = { showShareOptions = false },
            title = { Text("Share Prototype Receipt") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            showShareOptions = false
                            val launched = runCatching {
                                val waIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    `package` = "com.whatsapp"
                                    putExtra(Intent.EXTRA_TEXT, receiptShareText)
                                }
                                context.startActivity(waIntent)
                            }.isSuccess
                            if (!launched) {
                                runCatching {
                                    val fallback = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, receiptShareText)
                                    }
                                    context.startActivity(Intent.createChooser(fallback, "Share Receipt"))
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("share_whatsapp_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Share via WhatsApp")
                    }

                    OutlinedButton(
                        onClick = {
                            showShareOptions = false
                            runCatching {
                                val smsIntent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("smsto:")
                                    putExtra("sms_body", receiptShareText)
                                }
                                context.startActivity(smsIntent)
                            }.onFailure {
                                onShowMessage("No SMS app available on device")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("share_sms_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Share via SMS")
                    }

                    Button(
                        onClick = {
                            showShareOptions = false
                            runCatching {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Swift Pay Simulated Prototype Receipt")
                                    putExtra(Intent.EXTRA_TEXT, receiptShareText)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Prototype Receipt"))
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("share_system_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Share Receipt Card")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showShareOptions = false }) { Text("Close") }
            }
        )
    }
}
