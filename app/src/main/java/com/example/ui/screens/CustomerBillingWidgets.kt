package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import com.example.core.UiState
import com.example.data.BookingSecret
import com.example.data.BookingStatus
import com.example.data.FIXIVO_ADVANCE_FEE_INR
import com.example.data.PaymentMethod
import com.example.data.PaymentRecord
import com.example.data.PaymentStatus
import com.example.data.PaymentType
import com.example.data.RepairBooking
import com.example.ui.components.ErrorBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.FixivoAmber
import com.example.ui.theme.FixivoAmberContainer
import com.example.ui.theme.FixivoCharcoal
import com.example.ui.theme.FixivoCrimson
import com.example.ui.theme.FixivoCrimsonContainer
import com.example.ui.theme.FixivoGold
import com.example.ui.theme.FixivoGoldContainer
import com.example.ui.theme.FixivoGoldDark
import com.example.ui.theme.FixivoGoldRich
import com.example.ui.theme.FixivoGoldSoft
import com.example.ui.theme.FixivoIndigo
import com.example.ui.theme.FixivoIndigoContainer
import com.example.ui.theme.FixivoOnGoldContainer
import com.example.ui.theme.FixivoTeal
import com.example.ui.theme.FixivoTealContainer
import com.example.ui.theme.SlateMutedLight

@Composable
fun PaymentStatusPill(status: PaymentStatus, modifier: Modifier = Modifier) {
    val (bg, fg, pulse) = when (status) {
        PaymentStatus.PENDING -> Triple(FixivoAmberContainer, FixivoAmber, false)
        PaymentStatus.AWAITING_VERIFICATION -> Triple(FixivoIndigoContainer, FixivoIndigo, true)
        PaymentStatus.SUCCESS -> Triple(FixivoTealContainer, FixivoTeal, false)
        PaymentStatus.FAILED -> Triple(FixivoCrimsonContainer, FixivoCrimson, false)
        PaymentStatus.DISPUTED -> Triple(FixivoCrimsonContainer, FixivoCrimson, true)
        PaymentStatus.REFUND_PENDING -> Triple(FixivoAmberContainer, FixivoAmber, true)
        PaymentStatus.REFUNDED -> Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, false)
    }
    StatusPill(label = status.label, containerColor = bg, contentColor = fg, pulsing = pulse, modifier = modifier)
}

@Composable
fun CustomerWorkCodeAndOtpCard(
    booking: RepairBooking,
    secret: BookingSecret?,
    onConfirmOtp: (enteredOtp: String, expectedOtp: String) -> Unit
) {
    var enteredOtp by remember(booking.id) { mutableStateOf("") }
    var otpError by remember(booking.id) { mutableStateOf<String?>(null) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(
            width = 1.5.dp,
            color = if (booking.customerConfirmedCompletion) FixivoTeal else FixivoGold
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (booking.customerConfirmedCompletion) Icons.Filled.VerifiedUser else Icons.Filled.Lock,
                        contentDescription = null,
                        tint = if (booking.customerConfirmedCompletion) FixivoTeal else FixivoGoldDark,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Work Code & OTP",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = FixivoCharcoal
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FixivoGoldSoft,
                    border = BorderStroke(1.dp, FixivoGold)
                ) {
                    Text(
                        text = booking.displayWorkCode,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = FixivoOnGoldContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (booking.customerConfirmedCompletion || booking.parsedStatus == BookingStatus.COMPLETED) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = FixivoTealContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = FixivoTeal, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Completion confirmed securely with OTP. Your final invoice below is ready for settlement.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FixivoTeal,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = FixivoGoldSoft,
                    border = BorderStroke(1.dp, FixivoGold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Private Completion OTP (Only visible to you)",
                            style = MaterialTheme.typography.labelSmall,
                            color = FixivoOnGoldContainer,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = secret?.completionOtp?.ifBlank { "••••••" } ?: "Loading...",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Black,
                                color = FixivoCharcoal,
                                modifier = Modifier.testTag("customer_private_otp_text")
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Shield, contentDescription = null, tint = FixivoTeal, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Protected",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FixivoTeal,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = "Technicians cannot view this code or mark the job completed until you confirm satisfactory work here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMutedLight
                        )
                    }
                }

                if (booking.parsedStatus != BookingStatus.CANCELLED && secret != null && secret.completionOtp.isNotBlank()) {
                    OutlinedTextField(
                        value = enteredOtp,
                        onValueChange = { raw ->
                            enteredOtp = raw.filter { it.isDigit() }.take(6)
                            otpError = null
                        },
                        label = { Text("Enter 6-digit OTP to confirm completion") },
                        singleLine = true,
                        isError = otpError != null,
                        supportingText = otpError?.let { msg -> { Text(msg) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_otp_input")
                    )

                    Button(
                        onClick = {
                            if (enteredOtp.trim() != secret.completionOtp.trim()) {
                                otpError = "OTP does not match your private completion code."
                            } else {
                                onConfirmOtp(enteredOtp.trim(), secret.completionOtp.trim())
                            }
                        },
                        enabled = enteredOtp.length == 6 && booking.parsedStatus != BookingStatus.REQUESTED,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FixivoCharcoal,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("confirm_otp_completion_button")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (booking.parsedStatus == BookingStatus.REQUESTED) {
                                "Waiting for Expert Assignment"
                            } else {
                                "Confirm Service Completed"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerAdvancePaymentCard(
    booking: RepairBooking,
    existingAdvancePayment: PaymentRecord?,
    onLogAdvanceIntent: () -> Unit
) {
    val advancePaid = booking.confirmedAdvanceInr > 0 || existingAdvancePayment?.parsedStatus == PaymentStatus.SUCCESS
    val advanceStatus = when {
        advancePaid -> PaymentStatus.SUCCESS
        existingAdvancePayment != null -> existingAdvancePayment.parsedStatus
        else -> PaymentStatus.PENDING
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE5E7EB))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = FixivoGoldDark, modifier = Modifier.size(20.dp))
                    Text(
                        text = "₹$FIXIVO_ADVANCE_FEE_INR Advance Booking Fee",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Black,
                        color = FixivoCharcoal
                    )
                }
                PaymentStatusPill(advanceStatus)
            }

            Text(
                text = when {
                    advancePaid -> "₹${booking.confirmedAdvanceInr.coerceAtLeast(FIXIVO_ADVANCE_FEE_INR.toLong())} verified advance deducted from your final invoice."
                    existingAdvancePayment != null -> "Advance order intent recorded (${existingAdvancePayment.parsedStatus.label}). Payment stays pending until verified by the backend webhook or admin."
                    else -> "Reserve your slot with a ₹$FIXIVO_ADVANCE_FEE_INR advance intent via Razorpay. Live card/UPI gateway checkout and webhook signature verification run on the Express backend server."
                },
                style = MaterialTheme.typography.bodySmall,
                color = SlateMutedLight
            )

            if (!advancePaid && existingAdvancePayment == null && booking.parsedStatus != BookingStatus.CANCELLED) {
                Button(
                    onClick = onLogAdvanceIntent,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FixivoGold,
                        contentColor = FixivoCharcoal
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("log_advance_intent_button")
                ) {
                    Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Request ₹$FIXIVO_ADVANCE_FEE_INR Razorpay Advance", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
fun CustomerFinalInvoiceAndSettlementCard(
    booking: RepairBooking,
    bookingPayments: List<PaymentRecord>,
    onConfirmCash: (PaymentRecord) -> Unit,
    onSubmitUpiProof: (existingPayment: PaymentRecord?, amountInr: Int, utrRef: String, proofUri: Uri?) -> Unit
) {
    val finalTotal = if (booking.billSubmitted) booking.finalBillTotalInr.toInt() else booking.estimatedPriceUsd.toInt()
    val remaining = booking.remainingBalanceInr
    val cashClaim = bookingPayments.firstOrNull {
        it.parsedMethod == PaymentMethod.CASH && it.parsedType == PaymentType.FINAL_CASH
    }
    val upiClaim = bookingPayments.firstOrNull {
        it.parsedMethod == PaymentMethod.UPI && it.parsedType == PaymentType.FINAL_UPI
    }

    var utrInput by remember(booking.id, upiClaim?.id) {
        mutableStateOf(upiClaim?.transactionRef.orEmpty())
    }
    var proofUri by remember(booking.id) { mutableStateOf<Uri?>(null) }
    val proofPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) proofUri = uri }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.5.dp, if (booking.billSubmitted) FixivoGold else Color(0xFFE5E7EB))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = FixivoGoldDark, modifier = Modifier.size(20.dp))
                    Text(
                        text = if (booking.billSubmitted) "Final Digital Invoice" else "Estimate & Settlement",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = FixivoCharcoal
                    )
                }
                PaymentStatusPill(booking.parsedPaymentStatus)
            }

            InvoiceLineRow("Work Code", booking.displayWorkCode)
            if (booking.billSubmitted) {
                InvoiceLineRow("Service Fee", "₹${booking.serviceFeeInr}")
                if (booking.additionalChargesInr > 0) InvoiceLineRow("Additional Charges", "₹${booking.additionalChargesInr}")
                if (booking.materialsChargesInr > 0) InvoiceLineRow("Materials & Spare Parts", "₹${booking.materialsChargesInr}")
                if (booking.discountInr > 0) InvoiceLineRow("Discount", "−₹${booking.discountInr}", valueColor = FixivoTeal)
            } else {
                InvoiceLineRow("Estimated Service Total", "₹$finalTotal")
            }
            InvoiceLineRow(
                "Confirmed Advance Paid",
                if (booking.confirmedAdvanceInr > 0) "−₹${booking.confirmedAdvanceInr}" else "₹0",
                valueColor = if (booking.confirmedAdvanceInr > 0) FixivoTeal else SlateMutedLight
            )

            HorizontalDivider(color = Color(0xFFE5E7EB))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Final Bill Total", style = MaterialTheme.typography.labelLarge, color = SlateMutedLight)
                Text("₹$finalTotal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FixivoCharcoal)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Remaining Balance", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black, color = FixivoCharcoal)
                Text(
                    "₹$remaining",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = FixivoGoldDark
                )
            }

            booking.billingNotes?.takeIf { it.isNotBlank() }?.let { note ->
                Surface(shape = RoundedCornerShape(10.dp), color = FixivoGoldSoft, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Expert billing note: $note",
                        style = MaterialTheme.typography.bodySmall,
                        color = FixivoOnGoldContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Cash Collection Confirmation
            if (cashClaim != null && cashClaim.parsedStatus != PaymentStatus.SUCCESS) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = FixivoGoldSoft,
                    border = BorderStroke(1.dp, FixivoGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Cash Collection Reported", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            PaymentStatusPill(cashClaim.parsedStatus)
                        }
                        Text(
                            text = "Amount: ₹${cashClaim.amountInr}. Confirm only after paying cash directly to the technician.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMutedLight
                        )
                        if (!cashClaim.customerConfirmed) {
                            Button(
                                onClick = { onConfirmCash(cashClaim) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FixivoTeal, contentColor = Color.White),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("confirm_cash_paid_button")
                            ) {
                                Text("Confirm Cash Paid (₹${cashClaim.amountInr})", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Text(
                                "You confirmed cash payment. Awaiting admin verification.",
                                style = MaterialTheme.typography.labelSmall,
                                color = FixivoTeal,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // UPI Proof Submission
            if (booking.parsedPaymentStatus != PaymentStatus.SUCCESS && booking.parsedStatus != BookingStatus.CANCELLED && remaining > 0) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Submit UPI Proof (Optional)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            if (upiClaim != null) PaymentStatusPill(upiClaim.parsedStatus)
                        }
                        OutlinedTextField(
                            value = utrInput,
                            onValueChange = { utrInput = it.take(40) },
                            label = { Text("UPI UTR / Transaction Ref") },
                            placeholder = { Text("e.g., 432198765432") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = {
                                proofPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (proofUri != null) "Screenshot Attached ✓" else "Attach UPI Payment Screenshot")
                        }
                        Button(
                            onClick = { onSubmitUpiProof(upiClaim, remaining, utrInput.trim(), proofUri) },
                            enabled = utrInput.trim().length >= 6 || proofUri != null,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FixivoCharcoal, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("submit_upi_proof_button")
                        ) {
                            Text("Submit for Admin Verification", fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "Screenshots are never auto-verified. Payments stay Awaiting Verification until confirmed by Fixivo admin.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMutedLight
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InvoiceLineRow(
    label: String,
    value: String,
    valueColor: Color = FixivoCharcoal
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = SlateMutedLight)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

@Composable
fun CustomerPaymentHistorySection(
    paymentsState: UiState<List<PaymentRecord>>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Payment History",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black,
            color = FixivoCharcoal
        )
        when (paymentsState) {
            is UiState.Loading -> CircularProgressIndicator(color = FixivoGoldRich, modifier = Modifier.size(24.dp))
            is UiState.Error -> ErrorBanner(paymentsState.message)
            is UiState.Success -> {
                val payments = paymentsState.data
                if (payments.isEmpty()) {
                    Text(
                        text = "Your advance fees, cash confirmations, and UPI verification records will appear here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMutedLight
                    )
                } else {
                    payments.take(6).forEach { pay ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = "${pay.parsedType.label} • ₹${pay.amountInr}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = FixivoCharcoal
                                    )
                                    Text(
                                        text = "${pay.workCode.ifBlank { pay.bookingId.take(6) }} • ${pay.parsedMethod.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateMutedLight
                                    )
                                    pay.transactionRef?.takeIf { it.isNotBlank() }?.let { ref ->
                                        Text("Ref: $ref", style = MaterialTheme.typography.labelSmall, color = FixivoGoldDark)
                                    }
                                }
                                PaymentStatusPill(pay.parsedStatus)
                            }
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}
