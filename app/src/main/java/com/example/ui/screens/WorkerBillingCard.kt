package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.PaymentMethod
import com.example.data.RepairBooking
import com.example.data.calculateFinalBillTotal
import com.example.data.calculateRemainingBalance
import com.example.ui.components.StatusPill
import com.example.ui.theme.FixivoCharcoal
import com.example.ui.theme.FixivoGold
import com.example.ui.theme.FixivoGoldContainer
import com.example.ui.theme.FixivoGoldDark
import com.example.ui.theme.FixivoGoldSoft
import com.example.ui.theme.FixivoOnGoldContainer
import com.example.ui.theme.FixivoTeal
import com.example.ui.theme.FixivoTealContainer
import com.example.ui.theme.SlateMutedLight

@Composable
fun WorkerWorkCodeAndBillingCard(
    booking: RepairBooking,
    onRequestCustomerOtp: () -> Unit,
    onSubmitBill: (serviceFee: Int, additional: Int, materials: Int, discount: Int, notes: String, method: PaymentMethod) -> Unit,
    onRecordCollection: (method: PaymentMethod, amountInr: Int, ref: String?, proofUri: Uri?, notes: String?) -> Unit
) {
    var showBilling by remember { mutableStateOf(booking.billSubmitted || booking.customerConfirmedCompletion) }
    var serviceFeeText by remember(booking.id) { mutableStateOf(if (booking.serviceFeeInr > 0) booking.serviceFeeInr.toString() else booking.estimatedPriceUsd.toInt().toString()) }
    var additionalText by remember(booking.id) { mutableStateOf(if (booking.additionalChargesInr > 0) booking.additionalChargesInr.toString() else "0") }
    var materialsText by remember(booking.id) { mutableStateOf(if (booking.materialsChargesInr > 0) booking.materialsChargesInr.toString() else "0") }
    var discountText by remember(booking.id) { mutableStateOf(if (booking.discountInr > 0) booking.discountInr.toString() else "0") }
    var billingNotes by remember(booking.id) { mutableStateOf(booking.billingNotes.orEmpty()) }
    var selectedMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var txRef by remember { mutableStateOf("") }
    var proofUri by remember { mutableStateOf<Uri?>(null) }

    val proofPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) proofUri = it }

    val serviceFee = serviceFeeText.toIntOrNull() ?: 0
    val additional = additionalText.toIntOrNull() ?: 0
    val materials = materialsText.toIntOrNull() ?: 0
    val discount = discountText.toIntOrNull() ?: 0
    val autoTotal = calculateFinalBillTotal(serviceFee, additional, materials, discount)
    val remaining = calculateRemainingBalance(autoTotal, booking.confirmedAdvanceInr.toInt())

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Unique Work Code Chip
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = FixivoGoldSoft,
            border = BorderStroke(1.dp, FixivoGold),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("WORK CODE", style = MaterialTheme.typography.labelSmall, color = FixivoGoldDark, fontWeight = FontWeight.Bold)
                Text(booking.displayWorkCode, style = MaterialTheme.typography.titleSmall, color = FixivoCharcoal, fontWeight = FontWeight.Black)
            }
        }

        // OTP Completion Gate
        if (!booking.customerConfirmedCompletion && booking.status in listOf("REPAIRING", "DIAGNOSING", "EN_ROUTE", "ASSIGNED")) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFF3F4F6),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = FixivoCharcoal, modifier = Modifier.size(16.dp))
                        Text("Customer OTP Required to Complete", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "You cannot mark this service completed directly. Ask the customer to enter their private 6-digit completion code.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMutedLight
                    )
                    if (booking.status == "REPAIRING") {
                        OutlinedButton(
                            onClick = onRequestCustomerOtp,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Notify Customer: Ready for OTP")
                        }
                    }
                }
            }
        } else if (booking.customerConfirmedCompletion) {
            StatusPill("Customer OTP Confirmed", FixivoTealContainer, FixivoTeal)
        }

        // Toggle Final Billing Section
        if (booking.status in listOf("REPAIRING", "COMPLETED")) {
            OutlinedButton(
                onClick = { showBilling = !showBilling },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("toggle_worker_billing_${booking.id}")
            ) {
                Icon(Icons.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (showBilling) "Hide Final Billing" else "Open Final Billing & Invoice")
            }

            AnimatedVisibility(visible = showBilling) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFFAFAFA),
                    border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Final Billing & Digital Invoice", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black)

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(serviceFeeText, { serviceFeeText = it.filter(Char::isDigit).take(6) }, label = { Text("Service Fee ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(additionalText, { additionalText = it.filter(Char::isDigit).take(6) }, label = { Text("Extra ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(materialsText, { materialsText = it.filter(Char::isDigit).take(6) }, label = { Text("Materials ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(discountText, { discountText = it.filter(Char::isDigit).take(6) }, label = { Text("Discount ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(billingNotes, { billingNotes = it }, label = { Text("Billing notes / parts used") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                        Surface(shape = RoundedCornerShape(12.dp), color = FixivoGoldContainer) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                                    Text("Final Bill Total", style = MaterialTheme.typography.labelLarge, color = FixivoCharcoal)
                                    Text("₹$autoTotal", style = MaterialTheme.typography.titleMedium, color = FixivoCharcoal, fontWeight = FontWeight.Black)
                                }
                                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                                    Text("Confirmed Advance Paid", style = MaterialTheme.typography.labelSmall, color = FixivoOnGoldContainer)
                                    Text("- ₹${booking.confirmedAdvanceInr}", style = MaterialTheme.typography.labelSmall, color = FixivoOnGoldContainer, fontWeight = FontWeight.Bold)
                                }
                                HorizontalDivider(color = FixivoGold.copy(alpha = 0.6f))
                                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                                    Text("Remaining Balance", style = MaterialTheme.typography.labelLarge, color = FixivoCharcoal, fontWeight = FontWeight.Bold)
                                    Text("₹$remaining", style = MaterialTheme.typography.titleMedium, color = FixivoTeal, fontWeight = FontWeight.Black)
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(PaymentMethod.CASH, PaymentMethod.UPI).forEach { m ->
                                FilterChip(
                                    selected = selectedMethod == m,
                                    onClick = { selectedMethod = m },
                                    label = { Text(m.label) }
                                )
                            }
                        }

                        Button(
                            onClick = { onSubmitBill(serviceFee, additional, materials, discount, billingNotes, selectedMethod) },
                            enabled = autoTotal > 0,
                            colors = ButtonDefaults.buttonColors(containerColor = FixivoCharcoal, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = FixivoGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Generate Digital Invoice (₹$autoTotal)")
                        }

                        HorizontalDivider()

                        Text(
                            "Record ${selectedMethod.label} Collection (Requires Confirmation)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = txRef,
                            onValueChange = { txRef = it },
                            label = { Text(if (selectedMethod == PaymentMethod.UPI) "UPI UTR / Reference #" else "Receipt note (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = { proofPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (proofUri != null) "Proof Screenshot Selected" else "Attach Payment Proof (Optional)")
                        }
                        Button(
                            onClick = {
                                onRecordCollection(selectedMethod, remaining.coerceAtLeast(1), txRef.ifBlank { null }, proofUri, billingNotes.ifBlank { null })
                                txRef = ""
                                proofUri = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = FixivoGold, contentColor = FixivoCharcoal),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Submit ₹$remaining ${selectedMethod.label} Record", fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Payment is marked Awaiting Verification until confirmed by the customer and Fixivo Admin.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMutedLight
                        )
                    }
                }
            }
        }
    }
}
