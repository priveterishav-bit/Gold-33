package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.UserPreferencesDataStore
import com.example.data.model.UpiPayee
import com.example.data.model.UserAccount
import com.example.ui.components.MonoCard
import com.example.ui.components.PrototypeBadge
import com.example.ui.components.VerifiedPayeeRow
import com.example.util.IndianCurrencyFormatter
import kotlin.math.roundToLong

@Composable
fun PayAmountScreen(
    payee: UpiPayee,
    userAccount: UserAccount,
    amountText: String,
    noteText: String,
    onAmountChange: (String) -> Unit,
    onQuickAddAmount: (Long) -> Unit,
    onNoteChange: (String) -> Unit,
    onBack: () -> Unit,
    onProceedToPin: () -> Unit
) {
    val enteredPaise = ((amountText.toDoubleOrNull() ?: 0.0) * 100.0).roundToLong().coerceAtLeast(0L)
    val maxCapPaise = UserPreferencesDataStore.DEFAULT_BALANCE_PAISE
    val lowThresholdPaise = UserPreferencesDataStore.LOW_BALANCE_THRESHOLD_PAISE
    val exceedsCap = enteredPaise > maxCapPaise
    val willAutoTopUpBefore = enteredPaise > 0L && !exceedsCap &&
        (userAccount.balancePaise < lowThresholdPaise || enteredPaise > userAccount.balancePaise)
    val effectiveStartingBalance = if (willAutoTopUpBefore) maxCapPaise else userAccount.balancePaise
    val rawRemainingPaise = (effectiveStartingBalance - enteredPaise).coerceAtLeast(0L)
    val willAutoTopUpAfter = enteredPaise > 0L && !exceedsCap && rawRemainingPaise < lowThresholdPaise
    val previewBalanceAfterPaise = if (willAutoTopUpAfter) maxCapPaise else rawRemainingPaise
    val canProceed = enteredPaise > 0L && !exceedsCap

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("pay_amount_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pay Recipient", style = MaterialTheme.typography.titleLarge)
                    }
                    PrototypeBadge()
                }

                Spacer(modifier = Modifier.height(14.dp))

                MonoCard(elevated = true) {
                    VerifiedPayeeRow(
                        name = payee.name,
                        bankingName = payee.bankingName,
                        upiId = payee.upiId,
                        bankName = payee.bankName,
                        bankShortCode = payee.bankShortCode
                    )
                }

                Spacer(modifier = Modifier.height(26.dp))

                // Centered large rupee input
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "ENTER AMOUNT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "₹",
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 38.sp),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(contentAlignment = Alignment.Center) {
                            if (amountText.isEmpty()) {
                                Text(
                                    text = "0",
                                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 46.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                )
                            }
                            BasicTextField(
                                value = amountText,
                                onValueChange = onAmountChange,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                textStyle = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 46.sp,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Center
                                ),
                                modifier = Modifier
                                    .widthIn(min = 60.dp, max = 260.dp)
                                    .testTag("pay_amount_input")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Quick add chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        listOf(100L, 500L, 1000L, 5000L).forEach { chipAmount ->
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                onClick = { onQuickAddAmount(chipAmount) },
                                modifier = Modifier.testTag("quick_chip_$chipAmount")
                            ) {
                                Text(
                                    text = "+₹${IndianCurrencyFormatter.formatIndianNumber(chipAmount)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    AnimatedVisibility(visible = exceedsCap) {
                        Text(
                            text = "Max single payment is ₹1,00,000.00",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (!exceedsCap) {
                        val statusText = when {
                            enteredPaise <= 0L ->
                                "Available Account Balance: ${IndianCurrencyFormatter.formatPaise(userAccount.balancePaise, true)}"
                            willAutoTopUpBefore ->
                                "Balance auto-tops up to ₹1,00,000.00 • After payment: ${IndianCurrencyFormatter.formatPaise(previewBalanceAfterPaise, true)}"
                            willAutoTopUpAfter ->
                                "Remaining drops below ₹100 — auto-restores to ₹1,00,000.00"
                            else ->
                                "Remaining balance after payment: ${IndianCurrencyFormatter.formatPaise(previewBalanceAfterPaise, true)}"
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                OutlinedTextField(
                    value = noteText,
                    onValueChange = onNoteChange,
                    label = { Text("Add a note (optional)") },
                    placeholder = { Text("e.g., Dinner, Groceries, Rent") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pay_note_input")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Account debit preview + Proceed button
            Column(modifier = Modifier.fillMaxWidth()) {
                MonoCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "DEBIT ACCOUNT",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${userAccount.bankName} • ${userAccount.maskedAccountNumber}",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = IndianCurrencyFormatter.formatPaise(userAccount.balancePaise),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onProceedToPin,
                    enabled = canProceed,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("proceed_to_pay_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    val label = if (enteredPaise > 0L) {
                        "Proceed to Pay ${IndianCurrencyFormatter.formatPaise(enteredPaise)}"
                    } else {
                        "Enter Amount to Proceed"
                    }
                    Text(label, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
