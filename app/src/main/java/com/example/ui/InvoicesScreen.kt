package com.example.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ActiveSessionUser
import com.example.data.ExportHelper
import com.example.data.Invoice
import com.example.data.InvoiceLineItem
import com.example.data.InvoiceStatus
import com.example.data.InvoiceType
import com.example.data.Party
import com.example.data.PaymentMethod
import com.example.data.Product
import com.example.data.WorkspaceSettings
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCurrency
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMist
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@Composable
fun InvoicesScreen(
    invoiceType: InvoiceType,
    invoices: List<Invoice>,
    parties: List<Party>,
    products: List<Product>,
    settings: WorkspaceSettings,
    session: ActiveSessionUser,
    onCreateInvoice: (Invoice, List<InvoiceLineItem>, () -> Unit) -> Unit,
    onRecordPayment: (Invoice, Double) -> Unit,
    onDeleteInvoice: (String) -> Unit
) {
    val context = LocalContext.current
    val cur = settings.currency
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<InvoiceStatus?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var payingInvoice by remember { mutableStateOf<Invoice?>(null) }
    var deletingInvoice by remember { mutableStateOf<Invoice?>(null) }

    val filtered = remember(invoices, invoiceType, search, statusFilter) {
        invoices.filter { inv ->
            inv.parsedType == invoiceType &&
                (statusFilter == null || inv.parsedStatus == statusFilter) &&
                (search.isBlank() || inv.partyName.contains(search, true) || inv.invoiceNumber.contains(search, true))
        }
    }

    Scaffold(
        floatingActionButton = {
            if (session.role.canWrite) {
                FloatingActionButton(
                    onClick = { showCreateDialog = true },
                    containerColor = EmeraldPrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_invoice_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "فاتورة جديدة")
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("بحث برقم الفاتورة أو الاسم") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val csv = ExportHelper.generateCsvFile(
                                context,
                                "${invoiceType.name.lowercase()}_invoices",
                                listOf("رقم الفاتورة", "النوع", "الطرف", "التاريخ", "الإجمالي", "المدفوع", "الحالة"),
                                filtered.map {
                                    listOf(
                                        it.invoiceNumber,
                                        it.parsedType.arabicLabel,
                                        it.partyName,
                                        ExportHelper.formatDate(it.dateMillis),
                                        it.totalAmount.toString(),
                                        it.paidAmount.toString(),
                                        it.parsedStatus.arabicLabel
                                    )
                                }
                            )
                            ExportHelper.shareFile(context, csv, "text/csv", "تصدير Excel CSV")
                        }
                    ) {
                        Icon(Icons.Rounded.TableChart, contentDescription = "تصدير Excel", tint = EmeraldPrimary)
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("الكل (${invoices.count { it.parsedType == invoiceType }})") }
                    )
                    InvoiceStatus.entries.forEach { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = if (statusFilter == st) null else st },
                            label = { Text(st.arabicLabel) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateBox(
                        title = "لا توجد فواتير ${invoiceType.arabicLabel} بعد",
                        subtitle = "اضغط على زر (+) لإنشاء أول فاتورة وتحديث المخزون والقيود تلقائياً.",
                        icon = Icons.Rounded.ReceiptLong,
                        actionLabel = if (session.role.canWrite) "إصدار فاتورة جديدة" else null,
                        onAction = if (session.role.canWrite) ({ showCreateDialog = true }) else null
                    )
                }
            } else {
                items(filtered, key = { it.id }) { inv ->
                    InvoiceCard(
                        invoice = inv,
                        currency = cur,
                        canWrite = session.role.canWrite,
                        canDelete = session.role.canDelete,
                        onPay = { payingInvoice = inv },
                        onExportPdf = {
                            val file = ExportHelper.generateInvoicePdf(context, settings, inv)
                            ExportHelper.shareFile(context, file, "application/pdf", "مشاركة فاتورة PDF")
                        },
                        onPrint = {
                            val file = ExportHelper.generateInvoicePdf(context, settings, inv)
                            ExportHelper.printPdfFile(context, file, "فاتورة_${inv.invoiceNumber}")
                        },
                        onDelete = { deletingInvoice = inv }
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showCreateDialog) {
        CreateInvoiceDialog(
            invoiceType = invoiceType,
            parties = parties,
            products = products,
            settings = settings,
            nextNumber = "${if (invoiceType == InvoiceType.SALE) "SAL" else "PUR"}-${1001 + invoices.size}",
            onDismiss = { showCreateDialog = false },
            onSave = { invoice, lines ->
                onCreateInvoice(invoice, lines) { showCreateDialog = false }
            }
        )
    }

    payingInvoice?.let { inv ->
        RecordPaymentDialog(
            invoice = inv,
            currency = cur,
            onDismiss = { payingInvoice = null },
            onConfirm = { amount ->
                onRecordPayment(inv, amount)
                payingInvoice = null
            }
        )
    }

    deletingInvoice?.let { inv ->
        ConfirmDeleteDialog(
            title = "حذف الفاتورة",
            message = "هل تريد حذف الفاتورة رقم ${inv.invoiceNumber} نهائياً؟ (صلاحية المدير فقط)",
            onConfirm = { onDeleteInvoice(inv.id) },
            onDismiss = { deletingInvoice = null }
        )
    }
}

@Composable
private fun InvoiceCard(
    invoice: Invoice,
    currency: String,
    canWrite: Boolean,
    canDelete: Boolean,
    onPay: () -> Unit,
    onExportPdf: () -> Unit,
    onPrint: () -> Unit,
    onDelete: () -> Unit
) {
    val (statusColor, statusBg) = when (invoice.parsedStatus) {
        InvoiceStatus.PAID -> EmeraldPrimary to EmeraldMist
        InvoiceStatus.PARTIAL -> WarningAmber to WarningContainer
        InvoiceStatus.UNPAID -> ExpenseRed to ExpenseContainer
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = invoice.partyName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${invoice.invoiceNumber}  •  ${ExportHelper.formatDate(invoice.dateMillis)}  •  ${invoice.parsedPayment.arabicLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(text = invoice.parsedStatus.arabicLabel, textColor = statusColor, bgColor = statusBg)
            }
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("الإجمالي", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        formatCurrency(invoice.totalAmount, currency),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = EmeraldDeep
                    )
                    if (invoice.remainingAmount > 0.01) {
                        Text(
                            "المتبقي: ${formatCurrency(invoice.remainingAmount, currency)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ExpenseRed
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (canWrite && invoice.remainingAmount > 0.01) {
                        IconButton(onClick = onPay) {
                            Icon(Icons.Rounded.Payments, contentDescription = "تسجيل دفعة", tint = GoldAccent)
                        }
                    }
                    IconButton(onClick = onPrint) {
                        Icon(Icons.Rounded.Print, contentDescription = "طباعة", tint = EmeraldPrimary)
                    }
                    IconButton(onClick = onExportPdf) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = "مشاركة PDF", tint = EmeraldPrimary)
                    }
                    if (canDelete) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = ExpenseRed)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateInvoiceDialog(
    invoiceType: InvoiceType,
    parties: List<Party>,
    products: List<Product>,
    settings: WorkspaceSettings,
    nextNumber: String,
    onDismiss: () -> Unit,
    onSave: (Invoice, List<InvoiceLineItem>) -> Unit
) {
    var invoiceNumber by remember { mutableStateOf(nextNumber) }
    var partyName by remember { mutableStateOf(parties.firstOrNull()?.name ?: "") }
    var partyId by remember { mutableStateOf(parties.firstOrNull()?.id ?: "") }
    var partyExpanded by remember { mutableStateOf(false) }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var discountStr by remember { mutableStateOf("0") }
    var applyTax by remember { mutableStateOf(true) }
    var notes by remember { mutableStateOf("") }

    var selectedProduct by remember { mutableStateOf(products.firstOrNull()) }
    var productExpanded by remember { mutableStateOf(false) }
    var customItemName by remember { mutableStateOf("") }
    var itemQtyStr by remember { mutableStateOf("1") }
    var itemPriceStr by remember {
        mutableStateOf(
            selectedProduct?.let {
                (if (invoiceType == InvoiceType.SALE) it.sellPrice else it.buyPrice).toString()
            } ?: ""
        )
    }

    val lines = remember { mutableStateListOf<InvoiceLineItem>() }

    val subtotal = lines.sumOf { it.total }
    val discount = discountStr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val taxable = (subtotal - discount).coerceAtLeast(0.0)
    val taxAmount = if (applyTax) taxable * (settings.taxRate / 100.0) else 0.0
    val total = taxable + taxAmount
    var paidStr by remember { mutableStateOf("") }
    val paidAmount = if (paymentMethod == PaymentMethod.CREDIT) {
        paidStr.toDoubleOrNull()?.coerceIn(0.0, total) ?: 0.0
    } else {
        total
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("فاتورة ${invoiceType.arabicLabel} جديدة", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = invoiceNumber,
                    onValueChange = { invoiceNumber = it },
                    label = { Text("رقم الفاتورة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Party picker / editable name
                if (parties.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = partyExpanded,
                        onExpandedChange = { partyExpanded = !partyExpanded }
                    ) {
                        OutlinedTextField(
                            value = partyName,
                            onValueChange = { partyName = it; partyId = "" },
                            label = { Text(if (invoiceType == InvoiceType.SALE) "العميل" else "المورد") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = partyExpanded) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = partyExpanded,
                            onDismissRequest = { partyExpanded = false }
                        ) {
                            parties.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text(p.name) },
                                    onClick = {
                                        partyName = p.name
                                        partyId = p.id
                                        partyExpanded = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = partyName,
                        onValueChange = { partyName = it },
                        label = { Text(if (invoiceType == InvoiceType.SALE) "اسم العميل" else "اسم المورد") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Payment method chips
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMethod.entries.forEach { pm ->
                        FilterChip(
                            selected = paymentMethod == pm,
                            onClick = { paymentMethod = pm },
                            label = { Text(pm.arabicLabel) }
                        )
                    }
                }

                HorizontalDivider()
                Text("إضافة بند للفاتورة", style = MaterialTheme.typography.titleSmall, color = EmeraldDeep)

                if (products.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = productExpanded,
                        onExpandedChange = { productExpanded = !productExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedProduct?.name ?: customItemName,
                            onValueChange = { customItemName = it; selectedProduct = null },
                            label = { Text("الصنف") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = productExpanded) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = productExpanded,
                            onDismissRequest = { productExpanded = false }
                        ) {
                            products.forEach { prod ->
                                val price = if (invoiceType == InvoiceType.SALE) prod.sellPrice else prod.buyPrice
                                DropdownMenuItem(
                                    text = { Text("${prod.name} (${formatCurrency(price, settings.currency)})") },
                                    onClick = {
                                        selectedProduct = prod
                                        customItemName = prod.name
                                        itemPriceStr = price.toString()
                                        productExpanded = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = customItemName,
                        onValueChange = { customItemName = it },
                        label = { Text("اسم الصنف / الخدمة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = itemQtyStr,
                        onValueChange = { itemQtyStr = it },
                        label = { Text("الكمية") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = itemPriceStr,
                        onValueChange = { itemPriceStr = it },
                        label = { Text("السعر") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Button(
                    onClick = {
                        val name = selectedProduct?.name ?: customItemName.trim()
                        val qty = itemQtyStr.toDoubleOrNull() ?: 0.0
                        val price = itemPriceStr.toDoubleOrNull() ?: 0.0
                        if (name.isNotBlank() && qty > 0 && price >= 0) {
                            lines.add(
                                InvoiceLineItem(
                                    productId = selectedProduct?.id ?: "",
                                    productName = name,
                                    qty = qty,
                                    unitPrice = price,
                                    total = qty * price
                                )
                            )
                            itemQtyStr = "1"
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إضافة الصنف للقائمة")
                }

                if (lines.isNotEmpty()) {
                    lines.forEachIndexed { idx, line ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${line.productName} × ${line.qty}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                formatCurrency(line.total, settings.currency),
                                style = MaterialTheme.typography.labelMedium
                            )
                            IconButton(onClick = { lines.removeAt(idx) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "إزالة", tint = ExpenseRed, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = discountStr,
                        onValueChange = { discountStr = it },
                        label = { Text("الخصم") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = applyTax,
                        onClick = { applyTax = !applyTax },
                        label = { Text("ضريبة ${settings.taxRate}%") },
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }

                if (paymentMethod == PaymentMethod.CREDIT) {
                    OutlinedTextField(
                        value = paidStr,
                        onValueChange = { paidStr = it },
                        label = { Text("الدفعة المقدمة (اختياري)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    "الإجمالي النهائي: ${formatCurrency(total, settings.currency)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = EmeraldDeep
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val inv = Invoice(
                        invoiceNumber = invoiceNumber.ifBlank { nextNumber },
                        invoiceType = invoiceType.name,
                        partyId = partyId,
                        partyName = partyName.trim(),
                        paymentMethod = paymentMethod.name,
                        subtotal = subtotal,
                        discount = discount,
                        taxAmount = taxAmount,
                        totalAmount = total,
                        paidAmount = paidAmount,
                        notes = notes.trim(),
                        dateMillis = System.currentTimeMillis()
                    )
                    onSave(inv, lines.toList())
                },
                enabled = partyName.isNotBlank() && lines.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text("حفظ الفاتورة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
private fun RecordPaymentDialog(
    invoice: Invoice,
    currency: String,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var amountStr by remember { mutableStateOf(invoice.remainingAmount.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تسجيل دفعة - ${invoice.invoiceNumber}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("المتبقي على الفاتورة: ${formatCurrency(invoice.remainingAmount, currency)}")
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("المبلغ المدفوع") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountStr.toDoubleOrNull() ?: 0.0
                    if (amt > 0.0) onConfirm(amt)
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) { Text("تأكيد الدفع") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
