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
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ActiveSessionUser
import com.example.data.DashboardMetrics
import com.example.data.ExportHelper
import com.example.data.Party
import com.example.data.StatementRow
import com.example.data.WorkspaceSettings
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.formatCurrency
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.GoldAccent

@Composable
fun PartiesScreen(
    isCustomer: Boolean,
    parties: List<Party>,
    settings: WorkspaceSettings,
    metrics: DashboardMetrics,
    session: ActiveSessionUser,
    buildStatement: (Party, Boolean) -> List<StatementRow>,
    onSaveParty: (Party, () -> Unit) -> Unit,
    onDeleteParty: (String) -> Unit
) {
    val context = LocalContext.current
    val cur = settings.currency
    val label = if (isCustomer) "عميل" else "مورد"
    val pluralLabel = if (isCustomer) "العملاء" else "الموردين"

    var search by remember { mutableStateOf("") }
    var editingParty by remember { mutableStateOf<Party?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var statementParty by remember { mutableStateOf<Party?>(null) }
    var deletingParty by remember { mutableStateOf<Party?>(null) }

    val filtered = remember(parties, search) {
        parties.filter {
            search.isBlank() || it.name.contains(search, true) || it.phone.contains(search, true)
        }
    }

    Scaffold(
        floatingActionButton = {
            if (session.role.canWrite) {
                FloatingActionButton(
                    onClick = { editingParty = null; showForm = true },
                    containerColor = EmeraldPrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "إضافة $label")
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
                        placeholder = { Text("بحث في $pluralLabel بالاسم أو الهاتف") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val csv = ExportHelper.generateCsvFile(
                                context,
                                if (isCustomer) "customers" else "suppliers",
                                listOf("الاسم", "الهاتف", "البريد", "العنوان", "الرصيد الافتتاحي", "ملاحظات"),
                                filtered.map { listOf(it.name, it.phone, it.email, it.address, it.openingBalance.toString(), it.notes) }
                            )
                            ExportHelper.shareFile(context, csv, "text/csv", "تصدير $pluralLabel Excel")
                        }
                    ) {
                        Icon(Icons.Rounded.TableChart, contentDescription = "تصدير Excel", tint = EmeraldPrimary)
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateBox(
                        title = "لا يوجد $pluralLabel مسجلون",
                        subtitle = "أضف أول $label لمتابعة الفواتير وكشف الحساب والأرصدة.",
                        icon = if (isCustomer) Icons.Rounded.Groups else Icons.Rounded.LocalShipping,
                        actionLabel = if (session.role.canWrite) "إضافة $label" else null,
                        onAction = if (session.role.canWrite) ({ editingParty = null; showForm = true }) else null
                    )
                }
            } else {
                items(filtered, key = { it.id }) { party ->
                    val statement = remember(party, isCustomer) { buildStatement(party, isCustomer) }
                    val currentBalance = statement.lastOrNull()?.runningBalance ?: party.openingBalance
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
                                    Text(party.name, style = MaterialTheme.typography.titleMedium)
                                    if (party.phone.isNotBlank()) {
                                        Text(party.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (party.address.isNotBlank()) {
                                        Text(party.address, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("الرصيد الحالي", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        formatCurrency(currentBalance, cur),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (currentBalance > 0) EmeraldDeep else GoldAccent
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { statementParty = party },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("كشف الحساب", style = MaterialTheme.typography.labelMedium)
                                }
                                Row {
                                    if (session.role.canWrite) {
                                        IconButton(onClick = { editingParty = party; showForm = true }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "تعديل", tint = EmeraldPrimary)
                                        }
                                    }
                                    if (session.role.canDelete) {
                                        IconButton(onClick = { deletingParty = party }) {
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

    if (showForm) {
        PartyFormDialog(
            label = label,
            initial = editingParty,
            onDismiss = { showForm = false },
            onSave = { p -> onSaveParty(p) { showForm = false } }
        )
    }

    statementParty?.let { party ->
        val rows = buildStatement(party, isCustomer)
        AlertDialog(
            onDismissRequest = { statementParty = null },
            title = { Text("كشف حساب: ${party.name}", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(row.description, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                                Text(
                                    "${if (row.dateMillis > 0) ExportHelper.formatDate(row.dateMillis) else "—"}  •  ${row.reference}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                if (row.debit > 0) Text("مدين: ${formatCurrency(row.debit, cur)}", style = MaterialTheme.typography.labelSmall, color = ExpenseRed)
                                if (row.credit > 0) Text("دائن: ${formatCurrency(row.credit, cur)}", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                                Text("الرصيد: ${formatCurrency(row.runningBalance, cur)}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val file = ExportHelper.generateFinancialReportPdf(
                                    context, settings, metrics,
                                    statementTitle = "كشف حساب ${party.name}",
                                    statementRows = rows
                                )
                                ExportHelper.shareFile(context, file, "application/pdf", "مشاركة كشف حساب PDF")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("PDF")
                        }
                        OutlinedButton(
                            onClick = {
                                val csv = ExportHelper.generateCsvFile(
                                    context,
                                    "statement_${party.name}",
                                    listOf("التاريخ", "المرجع", "البيان", "مدين", "دائن", "الرصيد"),
                                    rows.map {
                                        listOf(
                                            if (it.dateMillis > 0) ExportHelper.formatDate(it.dateMillis) else "",
                                            it.reference, it.description,
                                            it.debit.toString(), it.credit.toString(), it.runningBalance.toString()
                                        )
                                    }
                                )
                                ExportHelper.shareFile(context, csv, "text/csv", "تصدير كشف حساب Excel")
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Excel")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { statementParty = null }) { Text("إغلاق") }
            }
        )
    }

    deletingParty?.let { party ->
        ConfirmDeleteDialog(
            title = "حذف $label",
            message = "هل تريد حذف «${party.name}» نهائياً؟",
            onConfirm = { onDeleteParty(party.id) },
            onDismiss = { deletingParty = null }
        )
    }
}

@Composable
private fun PartyFormDialog(
    label: String,
    initial: Party?,
    onDismiss: () -> Unit,
    onSave: (Party) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var email by remember { mutableStateOf(initial?.email ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var balanceStr by remember { mutableStateOf((initial?.openingBalance ?: 0.0).toString()) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "إضافة $label جديد" else "تعديل بيانات $label") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("الاسم") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("رقم الهاتف") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("البريد الإلكتروني") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("العنوان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = balanceStr, onValueChange = { balanceStr = it }, label = { Text("الرصيد الافتتاحي") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = (initial ?: Party()).copy(
                        name = name.trim(),
                        phone = phone.trim(),
                        email = email.trim(),
                        address = address.trim(),
                        openingBalance = balanceStr.toDoubleOrNull() ?: 0.0,
                        notes = notes.trim()
                    )
                    onSave(p)
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
