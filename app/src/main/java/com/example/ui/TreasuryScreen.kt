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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ActiveSessionUser
import com.example.data.CashTransaction
import com.example.data.DashboardMetrics
import com.example.data.ExportHelper
import com.example.data.Party
import com.example.data.PartyType
import com.example.data.PaymentMethod
import com.example.data.TransactionType
import com.example.data.Voucher
import com.example.data.VoucherType
import com.example.data.WorkspaceSettings
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.KpiCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCurrency
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMist
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.InfoContainer
import com.example.ui.theme.InfoTeal

@Composable
fun TreasuryScreen(
    initialTab: Int,
    metrics: DashboardMetrics,
    transactions: List<CashTransaction>,
    vouchers: List<Voucher>,
    customers: List<Party>,
    suppliers: List<Party>,
    settings: WorkspaceSettings,
    session: ActiveSessionUser,
    onSaveTransaction: (CashTransaction, () -> Unit) -> Unit,
    onCreateVoucher: (Voucher, () -> Unit) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onDeleteVoucher: (String) -> Unit
) {
    val cur = settings.currency
    var tabIndex by remember(initialTab) { mutableIntStateOf(initialTab) }
    var showAddTx by remember { mutableStateOf(false) }
    var showAddVoucher by remember { mutableStateOf(false) }
    var deleteTx by remember { mutableStateOf<CashTransaction?>(null) }
    var deleteVc by remember { mutableStateOf<Voucher?>(null) }

    Scaffold(
        floatingActionButton = {
            if (session.role.canWrite) {
                FloatingActionButton(
                    onClick = { if (tabIndex == 0) showAddTx = true else showAddVoucher = true },
                    containerColor = EmeraldPrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "إضافة")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = tabIndex) {
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("المصروفات والإيرادات") })
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("سندات القبض والصرف") })
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Cashbox & Bank summary
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiCard(
                            title = "رصيد الصندوق (نقدي)",
                            value = formatCurrency(metrics.cashboxBalance, cur),
                            icon = Icons.Rounded.AccountBalanceWallet,
                            tintColor = EmeraldPrimary,
                            containerColor = EmeraldMist,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            title = "رصيد البنك",
                            value = formatCurrency(metrics.bankBalance, cur),
                            icon = Icons.Rounded.AccountBalance,
                            tintColor = InfoTeal,
                            containerColor = InfoContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (tabIndex == 0) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiCard(
                                title = "إجمالي المصروفات",
                                value = formatCurrency(metrics.totalExpenses, cur),
                                icon = Icons.Rounded.TrendingDown,
                                tintColor = ExpenseRed,
                                containerColor = ExpenseContainer,
                                modifier = Modifier.weight(1f)
                            )
                            KpiCard(
                                title = "إيرادات أخرى",
                                value = formatCurrency(metrics.otherRevenues, cur),
                                icon = Icons.Rounded.TrendingUp,
                                tintColor = GoldAccent,
                                containerColor = GoldLight,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (transactions.isEmpty()) {
                        item {
                            EmptyStateBox(
                                title = "لا توجد مصروفات أو إيرادات",
                                subtitle = "سجّل الإيجار والرواتب والمرافق والإيرادات الإضافية.",
                                icon = Icons.Rounded.Payments,
                                actionLabel = if (session.role.canWrite) "تسجيل عملية" else null,
                                onAction = if (session.role.canWrite) ({ showAddTx = true }) else null
                            )
                        }
                    } else {
                        items(transactions, key = { it.id }) { tx ->
                            val isExp = tx.parsedType == TransactionType.EXPENSE
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tx.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${tx.category}  •  ${ExportHelper.formatDate(tx.dateMillis)}  •  ${tx.parsedPayment.arabicLabel}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(horizontalAlignment = Alignment.End) {
                                            StatusPill(
                                                text = tx.parsedType.arabicLabel,
                                                textColor = if (isExp) ExpenseRed else EmeraldPrimary,
                                                bgColor = if (isExp) ExpenseContainer else EmeraldMist
                                            )
                                            Text(
                                                formatCurrency(tx.amount, cur),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isExp) ExpenseRed else EmeraldDeep
                                            )
                                        }
                                        if (session.role.canDelete) {
                                            IconButton(onClick = { deleteTx = tx }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = ExpenseRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiCard(
                                title = "إجمالي سندات القبض",
                                value = formatCurrency(metrics.totalReceiptVouchers, cur),
                                icon = Icons.Rounded.TrendingUp,
                                tintColor = EmeraldPrimary,
                                containerColor = EmeraldMist,
                                modifier = Modifier.weight(1f)
                            )
                            KpiCard(
                                title = "إجمالي سندات الصرف",
                                value = formatCurrency(metrics.totalPaymentVouchers, cur),
                                icon = Icons.Rounded.TrendingDown,
                                tintColor = ExpenseRed,
                                containerColor = ExpenseContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (vouchers.isEmpty()) {
                        item {
                            EmptyStateBox(
                                title = "لا توجد سندات قبض أو صرف",
                                subtitle = "أصدر سند قبض من عميل أو سند صرف لمورد مع تحديث القيود والخزينة.",
                                icon = Icons.Rounded.AccountBalance,
                                actionLabel = if (session.role.canWrite) "إصدار سند جديد" else null,
                                onAction = if (session.role.canWrite) ({ showAddVoucher = true }) else null
                            )
                        }
                    } else {
                        items(vouchers, key = { it.id }) { vc ->
                            val isRec = vc.parsedType == VoucherType.RECEIPT
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(vc.partyName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${vc.voucherNumber}  •  ${vc.parsedPartyType.arabicLabel}  •  ${ExportHelper.formatDate(vc.dateMillis)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (vc.notes.isNotBlank()) {
                                            Text(vc.notes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(horizontalAlignment = Alignment.End) {
                                            StatusPill(
                                                text = vc.parsedType.arabicLabel,
                                                textColor = if (isRec) EmeraldPrimary else ExpenseRed,
                                                bgColor = if (isRec) EmeraldMist else ExpenseContainer
                                            )
                                            Text(
                                                formatCurrency(vc.amount, cur),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isRec) EmeraldDeep else ExpenseRed
                                            )
                                        }
                                        if (session.role.canDelete) {
                                            IconButton(onClick = { deleteVc = vc }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = ExpenseRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    if (showAddTx) {
        AddTransactionDialog(
            onDismiss = { showAddTx = false },
            onSave = { tx -> onSaveTransaction(tx) { showAddTx = false } }
        )
    }

    if (showAddVoucher) {
        AddVoucherDialog(
            nextNumber = "VCH-${3001 + vouchers.size}",
            customers = customers,
            suppliers = suppliers,
            onDismiss = { showAddVoucher = false },
            onSave = { vc -> onCreateVoucher(vc) { showAddVoucher = false } }
        )
    }

    deleteTx?.let { tx ->
        ConfirmDeleteDialog(
            title = "حذف العملية",
            message = "هل تريد حذف «${tx.title}» نهائياً؟",
            onConfirm = { onDeleteTransaction(tx.id) },
            onDismiss = { deleteTx = null }
        )
    }

    deleteVc?.let { vc ->
        ConfirmDeleteDialog(
            title = "حذف السند",
            message = "هل تريد حذف السند رقم ${vc.voucherNumber}؟",
            onConfirm = { onDeleteVoucher(vc.id) },
            onDismiss = { deleteVc = null }
        )
    }
}

@Composable
private fun AddTransactionDialog(
    onDismiss: () -> Unit,
    onSave: (CashTransaction) -> Unit
) {
    var txType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("تشغيلية") }
    var amountStr by remember { mutableStateOf("") }
    var payMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تسجيل عملية مالية") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TransactionType.entries.forEach { t ->
                        FilterChip(selected = txType == t, onClick = { txType = t }, label = { Text(t.arabicLabel) })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("البيان / الوصف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("التصنيف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amountStr, onValueChange = { amountStr = it }, label = { Text("المبلغ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = payMethod == PaymentMethod.CASH, onClick = { payMethod = PaymentMethod.CASH }, label = { Text("الصندوق") })
                    FilterChip(selected = payMethod == PaymentMethod.BANK, onClick = { payMethod = PaymentMethod.BANK }, label = { Text("البنك") })
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountStr.toDoubleOrNull() ?: 0.0
                    if (amt > 0 && title.isNotBlank()) {
                        onSave(
                            CashTransaction(
                                txType = txType.name,
                                category = category.trim().ifEmpty { "عام" },
                                title = title.trim(),
                                amount = amt,
                                paymentMethod = payMethod.name,
                                notes = notes.trim(),
                                dateMillis = System.currentTimeMillis()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun AddVoucherDialog(
    nextNumber: String,
    customers: List<Party>,
    suppliers: List<Party>,
    onDismiss: () -> Unit,
    onSave: (Voucher) -> Unit
) {
    var vcType by remember { mutableStateOf(VoucherType.RECEIPT) }
    var partyType by remember { mutableStateOf(PartyType.CUSTOMER) }
    var partyName by remember { mutableStateOf(customers.firstOrNull()?.name ?: "") }
    var partyId by remember { mutableStateOf(customers.firstOrNull()?.id ?: "") }
    var amountStr by remember { mutableStateOf("") }
    var payMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إصدار سند ${vcType.arabicLabel}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VoucherType.entries.forEach { t ->
                        FilterChip(selected = vcType == t, onClick = { vcType = t }, label = { Text(t.arabicLabel) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PartyType.entries.forEach { pt ->
                        FilterChip(
                            selected = partyType == pt,
                            onClick = {
                                partyType = pt
                                val first = if (pt == PartyType.CUSTOMER) customers.firstOrNull() else if (pt == PartyType.SUPPLIER) suppliers.firstOrNull() else null
                                partyName = first?.name ?: ""
                                partyId = first?.id ?: ""
                            },
                            label = { Text(pt.arabicLabel) }
                        )
                    }
                }
                OutlinedTextField(value = partyName, onValueChange = { partyName = it; partyId = "" }, label = { Text("اسم الجهة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amountStr, onValueChange = { amountStr = it }, label = { Text("المبلغ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = payMethod == PaymentMethod.CASH, onClick = { payMethod = PaymentMethod.CASH }, label = { Text("نقدي") })
                    FilterChip(selected = payMethod == PaymentMethod.BANK, onClick = { payMethod = PaymentMethod.BANK }, label = { Text("بنكي") })
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("البيان / ملاحظات") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountStr.toDoubleOrNull() ?: 0.0
                    if (amt > 0 && partyName.isNotBlank()) {
                        onSave(
                            Voucher(
                                voucherNumber = nextNumber,
                                voucherType = vcType.name,
                                partyType = partyType.name,
                                partyId = partyId,
                                partyName = partyName.trim(),
                                amount = amt,
                                paymentMethod = payMethod.name,
                                notes = notes.trim(),
                                dateMillis = System.currentTimeMillis()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) { Text("حفظ السند") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
