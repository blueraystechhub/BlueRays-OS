package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.CurrencyEngine
import com.example.domain.FeeInvoice
import com.example.domain.InvoiceStatus
import com.example.domain.PaymentGateway
import com.example.domain.Student
import com.example.domain.Tenant
import com.example.domain.UserRole
import com.example.ui.components.CollectionDonutChart
import com.example.ui.components.StatusPill
import com.example.ui.components.VerifiableQrReceiptBadge
import com.example.ui.state.TenantWorkspaceData
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BlueRaysCobalt
import com.example.ui.theme.BlueRaysNavy
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess

@Composable
fun FinanceScreen(
    workspace: TenantWorkspaceData,
    activeRole: UserRole,
    onCreateInvoice: (Student, String, String, Double) -> Unit,
    onSettleInvoice: (FeeInvoice, PaymentGateway, String, Double, String) -> Unit,
    onUpdateDisplayCurrency: (String) -> Unit
) {
    val tenant = workspace.tenant
    val baseCurr = tenant.baseCurrency
    val displayCurr = tenant.displayCurrency
    val canIssueInvoices = activeRole in setOf(UserRole.SCHOOL_ADMIN, UserRole.SUPER_ADMIN, UserRole.BURSAR)

    var showNewInvoiceDialog by remember { mutableStateOf(false) }
    var settlingInvoice by remember { mutableStateOf<FeeInvoice?>(null) }
    var receiptInvoice by remember { mutableStateOf<FeeInvoice?>(null) }
    var converterAmount by remember { mutableStateOf("150000") }
    var converterFrom by remember { mutableStateOf(baseCurr) }
    var converterTo by remember { mutableStateOf(if (baseCurr == "NGN") "USD" else "NGN") }

    if (showNewInvoiceDialog || settlingInvoice != null || receiptInvoice != null) {
        BackHandler {
            showNewInvoiceDialog = false
            settlingInvoice = null
            receiptInvoice = null
        }
    }

    val collectedBase = workspace.invoices.sumOf { it.amountPaidBase }
    val totalBilledBase = workspace.invoices.sumOf { it.convertedBaseAmount }
    val outstandingBase = (totalBilledBase - collectedBase).coerceAtLeast(0.0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Multi-Currency Header & Display Switcher
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Multi-Currency Financial Engine", style = MaterialTheme.typography.titleLarge)
                            Text("Base Ledger: $baseCurr • Active Display: $displayCurr", style = MaterialTheme.typography.labelMedium, color = BlueRaysCobalt)
                        }
                        if (canIssueInvoices && workspace.students.isNotEmpty()) {
                            Button(
                                onClick = { showNewInvoiceDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("new_invoice_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("Issue Fee")
                            }
                        }
                    }

                    Text("Switch Display Currency (Preserves Historical Ledger)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(CurrencyEngine.supportedCurrencies.take(8), key = { it.code }) { spec ->
                            FilterChip(
                                selected = spec.code == displayCurr,
                                onClick = { onUpdateDisplayCurrency(spec.code) },
                                label = { Text("${spec.code} (${spec.symbol.trim()})") }
                            )
                        }
                    }

                    CollectionDonutChart(
                        collected = CurrencyEngine.convert(collectedBase, baseCurr, displayCurr),
                        outstanding = CurrencyEngine.convert(outstandingBase, baseCurr, displayCurr),
                        collectedLabel = CurrencyEngine.format(CurrencyEngine.convert(collectedBase, baseCurr, displayCurr), displayCurr),
                        outstandingLabel = CurrencyEngine.format(CurrencyEngine.convert(outstandingBase, baseCurr, displayCurr), displayCurr)
                    )
                }
            }
        }

        // Live FX Abstraction Converter
        item {
            val numericInput = converterAmount.toDoubleOrNull() ?: 0.0
            val converted = CurrencyEngine.convert(numericInput, converterFrom, converterTo)
            val rate = CurrencyEngine.rate(converterFrom, converterTo)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.CurrencyExchange, contentDescription = null, tint = BlueRaysCobalt)
                        Text("Currency Conversion Layer", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedTextField(
                        value = converterAmount,
                        onValueChange = { converterAmount = it },
                        label = { Text("Amount in $converterFrom") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("NGN", "USD", "GBP", "EUR", "GHS", "KES").forEach { code ->
                            FilterChip(
                                selected = converterTo == code,
                                onClick = { converterTo = code },
                                label = { Text(code) }
                            )
                        }
                    }
                    Text(
                        text = "${CurrencyEngine.format(numericInput, converterFrom)} = ${CurrencyEngine.format(converted, converterTo)} (Rate: ${String.format("%.4f", rate)})",
                        style = MaterialTheme.typography.titleMedium,
                        color = EmeraldSuccess,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Gateway Abstraction Notice
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = BlueRaysCobalt)
                    Text(
                        text = "Gateway Sandbox Mode: Paystack, Flutterwave, Moniepoint, Interswitch, Stripe & PayPal settlements record immutable reference entries locally/cloud. Live card charges require merchant backend webhook keys.",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        // Invoices & Ledger List
        items(workspace.invoices, key = { it.id }) { invoice ->
            InvoiceLedgerCard(
                invoice = invoice,
                displayCurrency = displayCurr,
                onPayClick = { settlingInvoice = invoice },
                onViewReceiptClick = { receiptInvoice = invoice }
            )
        }
    }

    if (showNewInvoiceDialog && workspace.students.isNotEmpty()) {
        IssueInvoiceDialog(
            students = workspace.students,
            defaultCurrency = baseCurr,
            onDismiss = { showNewInvoiceDialog = false },
            onSubmit = { student, title, curr, amount ->
                onCreateInvoice(student, title, curr, amount)
                showNewInvoiceDialog = false
            }
        )
    }

    settlingInvoice?.let { inv ->
        SettleInvoiceDialog(
            tenant = tenant,
            invoice = inv,
            onDismiss = { settlingInvoice = null },
            onConfirm = { gateway, payCurr, amount, ref ->
                onSettleInvoice(inv, gateway, payCurr, amount, ref)
                settlingInvoice = null
            }
        )
    }

    receiptInvoice?.let { inv ->
        ReceiptVerificationDialog(
            tenant = tenant,
            invoice = inv,
            onDismiss = { receiptInvoice = null }
        )
    }
}

@Composable
private fun InvoiceLedgerCard(
    invoice: FeeInvoice,
    displayCurrency: String,
    onPayClick: () -> Unit,
    onViewReceiptClick: () -> Unit
) {
    val isPaid = invoice.status == InvoiceStatus.PAID.name
    val remainingBase = (invoice.convertedBaseAmount - invoice.amountPaidBase).coerceAtLeast(0.0)
    val displayTotal = CurrencyEngine.convert(invoice.convertedBaseAmount, invoice.baseCurrency, displayCurrency)
    val displayRemaining = CurrencyEngine.convert(remainingBase, invoice.baseCurrency, displayCurrency)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(invoice.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${invoice.studentName} • ${invoice.className}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                StatusPill(
                    text = invoice.status,
                    containerColor = if (isPaid) EmeraldSoft else AmberSoft,
                    contentColor = if (isPaid) EmeraldSuccess else AmberWarning
                )
            }

            Text(
                text = "Original: ${CurrencyEngine.format(invoice.originalAmount, invoice.paymentCurrency)} (FX ${String.format("%.2f", invoice.exchangeRate)} → Base ${CurrencyEngine.format(invoice.convertedBaseAmount, invoice.baseCurrency)})",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Display Total ($displayCurrency): ${CurrencyEngine.format(displayTotal, displayCurrency)}", style = MaterialTheme.typography.labelLarge)
                    if (!isPaid) {
                        Text("Balance Due: ${CurrencyEngine.format(displayRemaining, displayCurrency)}", style = MaterialTheme.typography.bodyMedium, color = AmberWarning)
                    } else {
                        Text("Paid via ${PaymentGateway.safeParse(invoice.gateway).label} • ${invoice.receiptCode}", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                    }
                }
                if (isPaid) {
                    OutlinedButton(
                        onClick = onViewReceiptClick,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Receipt")
                    }
                } else {
                    Button(
                        onClick = onPayClick,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("pay_invoice_${invoice.id}")
                    ) {
                        Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Record Payment")
                    }
                }
            }
        }
    }
}

@Composable
private fun IssueInvoiceDialog(
    students: List<Student>,
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onSubmit: (Student, String, String, Double) -> Unit
) {
    var selectedStudent by remember { mutableStateOf(students.first()) }
    var title by remember { mutableStateOf("Second Term Tuition & ICT") }
    var currency by remember { mutableStateOf(defaultCurrency) }
    var amountText by remember { mutableStateOf("185000") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Issue Multi-Currency Invoice") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Select Student:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(students, key = { it.id }) { stu ->
                        FilterChip(
                            selected = stu.id == selectedStudent.id,
                            onClick = { selectedStudent = stu },
                            label = { Text(stu.fullName) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Fee Description") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("NGN", "USD", "GBP", "EUR", "GHS", "KES"), key = { it }) { code ->
                        FilterChip(selected = currency == code, onClick = { currency = code }, label = { Text(code) })
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount ($currency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amountText.toDoubleOrNull() ?: 0.0
                if (amt > 0.0 && title.isNotBlank()) {
                    onSubmit(selectedStudent, title, currency, amt)
                }
            }) {
                Text("Issue Invoice")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SettleInvoiceDialog(
    tenant: Tenant,
    invoice: FeeInvoice,
    onDismiss: () -> Unit,
    onConfirm: (PaymentGateway, String, Double, String) -> Unit
) {
    val remainingBase = (invoice.convertedBaseAmount - invoice.amountPaidBase).coerceAtLeast(0.0)
    var gateway by remember { mutableStateOf(PaymentGateway.PAYSTACK) }
    var payCurrency by remember { mutableStateOf(invoice.paymentCurrency) }
    val suggestedAmount = CurrencyEngine.convert(remainingBase, invoice.baseCurrency, payCurrency)
    var amountText by remember(payCurrency) { mutableStateOf(String.format("%.2f", suggestedAmount)) }
    var refText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settle Invoice (Immutable Ledger)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${invoice.studentName} • ${invoice.title}", style = MaterialTheme.typography.bodyMedium)
                Text("Payment Gateway:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(
                        listOf(
                            PaymentGateway.PAYSTACK,
                            PaymentGateway.FLUTTERWAVE,
                            PaymentGateway.MONIEPOINT,
                            PaymentGateway.STRIPE,
                            PaymentGateway.BANK_TRANSFER
                        ),
                        key = { it.name }
                    ) { gw ->
                        FilterChip(
                            selected = gateway == gw,
                            onClick = { gateway = gw },
                            label = { Text(gw.label) }
                        )
                    }
                }
                Text("Payment Currency:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("NGN", "USD", "GBP", "EUR", "GHS"), key = { it }) { code ->
                        FilterChip(
                            selected = payCurrency == code,
                            onClick = { payCurrency = code },
                            label = { Text(code) }
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount ($payCurrency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = refText,
                    onValueChange = { refText = it },
                    label = { Text("Gateway Reference (auto-generated if blank)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amountText.toDoubleOrNull() ?: 0.0
                if (amt > 0.0) {
                    onConfirm(gateway, payCurrency, amt, refText)
                }
            }) {
                Text("Confirm Settlement")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ReceiptVerificationDialog(
    tenant: Tenant,
    invoice: FeeInvoice,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = EmeraldSuccess)
                Text("Official Immutable Receipt")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VerifiableQrReceiptBadge(
                    receiptCode = invoice.receiptCode.ifBlank { "BR-VERIFIED" },
                    schoolDomain = tenant.domain
                )
                Text("School: ${tenant.name}", style = MaterialTheme.typography.labelLarge)
                Text("Student: ${invoice.studentName} (${invoice.className})", style = MaterialTheme.typography.bodyMedium)
                Text("Description: ${invoice.title}", style = MaterialTheme.typography.bodyMedium)
                Text("Amount Settled: ${CurrencyEngine.format(invoice.amountPaidBase, invoice.baseCurrency)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = EmeraldSuccess)
                Text("Gateway: ${PaymentGateway.safeParse(invoice.gateway).label}", style = MaterialTheme.typography.labelMedium)
                Text("Reference: ${invoice.paymentReference}", style = MaterialTheme.typography.labelMedium)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Close") }
        }
    )
}
