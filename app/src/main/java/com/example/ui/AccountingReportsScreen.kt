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
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ActiveSessionUser
import com.example.data.DashboardMetrics
import com.example.data.ExportHelper
import com.example.data.JournalEntry
import com.example.data.WorkspaceSettings
import com.example.ui.components.ChartBarData
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DonutSummaryChart
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.FinancialBarChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatCurrency
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.InfoTeal

@Composable
fun AccountingReportsScreen(
    initialTab: Int,
    metrics: DashboardMetrics,
    entries: List<JournalEntry>,
    settings: WorkspaceSettings,
    session: ActiveSessionUser,
    onSaveEntry: (JournalEntry, () -> Unit) -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    val context = LocalContext.current
    val cur = settings.currency
    var tabIndex by remember(initialTab) { mutableIntStateOf(initialTab) }
    var showAddEntry by remember { mutableStateOf(false) }
    var deletingEntry by remember { mutableStateOf<JournalEntry?>(null) }

    Scaffold(
        floatingActionButton = {
            if (tabIndex == 0 && session.role.canWrite) {
                FloatingActionButton(
                    onClick = { showAddEntry = true },
                    containerColor = EmeraldPrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "قيد يومي جديد")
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
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("القيود اليومية") })
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("التقارير المالية") })
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (tabIndex == 0) {
                    if (entries.isEmpty()) {
                        item {
                            EmptyStateBox(
                                title = "لا توجد قيود يومية بعد",
                                subtitle = "تُنشأ القيود تلقائياً عند إصدار الفواتير والسندات أو يمكنك إضافتها يدوياً.",
                                icon = Icons.Rounded.Book,
                                actionLabel = if (session.role.canWrite) "إضافة قيد يومي" else null,
                                onAction = if (session.role.canWrite) ({ showAddEntry = true }) else null
                            )
                        }
                    } else {
                        items(entries, key = { it.id }) { je ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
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
                                            Text(je.description, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "${je.entryNumber}  •  ${ExportHelper.formatDate(je.dateMillis)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                formatCurrency(je.amount, cur),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = EmeraldDeep
                                            )
                                            if (session.role.canDelete) {
                                                IconButton(onClick = { deletingEntry = je }) {
                                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = ExpenseRed)
                                                }
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("مدين: ${je.debitAccount}", style = MaterialTheme.typography.bodySmall, color = EmeraldPrimary)
                                        Text("دائن: ${je.creditAccount}", style = MaterialTheme.typography.bodySmall, color = GoldAccent)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Export Actions
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val pdf = ExportHelper.generateFinancialReportPdf(context, settings, metrics)
                                    ExportHelper.shareFile(context, pdf, "application/pdf", "مشاركة التقرير المالي PDF")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تصدير PDF")
                            }
                            OutlinedButton(
                                onClick = {
                                    val pdf = ExportHelper.generateFinancialReportPdf(context, settings, metrics)
                                    ExportHelper.printPdfFile(context, pdf, "تقرير_مالي")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("طباعة")
                            }
                            OutlinedButton(
                                onClick = {
                                    val csv = ExportHelper.generateCsvFile(
                                        context,
                                        "financial_report",
                                        listOf("البند", "القيمة ($cur)"),
                                        listOf(
                                            listOf("إجمالي المبيعات", metrics.totalSales.toString()),
                                            listOf("إجمالي المشتريات", metrics.totalPurchases.toString()),
                                            listOf("الإيرادات الأخرى", metrics.otherRevenues.toString()),
                                            listOf("إجمالي المصروفات", metrics.totalExpenses.toString()),
                                            listOf("صافي الأرباح", metrics.netProfit.toString()),
                                            listOf("رصيد الصندوق", metrics.cashboxBalance.toString()),
                                            listOf("رصيد البنك", metrics.bankBalance.toString()),
                                            listOf("قيمة المخزون", metrics.inventoryValue.toString())
                                        )
                                    )
                                    ExportHelper.shareFile(context, csv, "text/csv", "تصدير Excel CSV")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Excel")
                            }
                        }
                    }

                    // Donut chart
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                SectionHeader(title = "توزيع المركز المالي", subtitle = "النقد والبنك والمخزون والذمم")
                                Spacer(modifier = Modifier.height(10.dp))
                                DonutSummaryChart(
                                    segments = listOf(
                                        ChartBarData("الصندوق", metrics.cashboxBalance.coerceAtLeast(0.0), EmeraldPrimary),
                                        ChartBarData("البنك", metrics.bankBalance.coerceAtLeast(0.0), InfoTeal),
                                        ChartBarData("المخزون", metrics.inventoryValue, GoldAccent),
                                        ChartBarData("ذمم العملاء", metrics.receivables, ExpenseRed)
                                    ),
                                    centerLabel = "صافي الربح",
                                    centerValue = formatCurrency(metrics.netProfit, cur)
                                )
                            }
                        }
                    }

                    // Income statement
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SectionHeader(title = "قائمة الدخل المختصرة")
                                ReportLine("إجمالي المبيعات", formatCurrency(metrics.totalSales, cur), EmeraldPrimary)
                                ReportLine("إيرادات أخرى", formatCurrency(metrics.otherRevenues, cur), EmeraldPrimary)
                                ReportLine("إجمالي المشتريات", formatCurrency(metrics.totalPurchases, cur), InfoTeal)
                                ReportLine("إجمالي المصروفات", formatCurrency(metrics.totalExpenses, cur), ExpenseRed)
                                HorizontalDivider()
                                ReportLine("صافي الأرباح", formatCurrency(metrics.netProfit, cur), GoldAccent, bold = true)
                            }
                        }
                    }

                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                SectionHeader(title = "مقارنة مالية بالأعمدة")
                                FinancialBarChart(
                                    bars = listOf(
                                        ChartBarData("مبيعات", metrics.totalSales, EmeraldPrimary),
                                        ChartBarData("مشتريات", metrics.totalPurchases, InfoTeal),
                                        ChartBarData("مصروفات", metrics.totalExpenses, ExpenseRed),
                                        ChartBarData("أرباح", metrics.netProfit.coerceAtLeast(0.0), GoldAccent)
                                    ),
                                    currency = cur
                                )
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    if (showAddEntry) {
        AddJournalDialog(
            nextNumber = "JE-${5001 + entries.size}",
            onDismiss = { showAddEntry = false },
            onSave = { je -> onSaveEntry(je) { showAddEntry = false } }
        )
    }

    deletingEntry?.let { je ->
        ConfirmDeleteDialog(
            title = "حذف القيد اليومي",
            message = "هل تريد حذف القيد رقم ${je.entryNumber}؟",
            onConfirm = { onDeleteEntry(je.id) },
            onDismiss = { deletingEntry = null }
        )
    }
}

@Composable
private fun ReportLine(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium)
        Text(
            value,
            style = if (bold) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor
        )
    }
}

@Composable
private fun AddJournalDialog(
    nextNumber: String,
    onDismiss: () -> Unit,
    onSave: (JournalEntry) -> Unit
) {
    var desc by remember { mutableStateOf("") }
    var debit by remember { mutableStateOf("الصندوق") }
    var credit by remember { mutableStateOf("رأس المال") }
    var amountStr by remember { mutableStateOf("") }
    var ref by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة قيد يومي مزدوج") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("شرح القيد") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = debit, onValueChange = { debit = it }, label = { Text("الحساب المدين") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = credit, onValueChange = { credit = it }, label = { Text("الحساب الدائن") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amountStr, onValueChange = { amountStr = it }, label = { Text("المبلغ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = ref, onValueChange = { ref = it }, label = { Text("المرجع (اختياري)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountStr.toDoubleOrNull() ?: 0.0
                    if (amt > 0 && desc.isNotBlank() && debit.isNotBlank() && credit.isNotBlank()) {
                        onSave(
                            JournalEntry(
                                entryNumber = nextNumber,
                                description = desc.trim(),
                                debitAccount = debit.trim(),
                                creditAccount = credit.trim(),
                                amount = amt,
                                reference = ref.trim(),
                                dateMillis = System.currentTimeMillis()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) { Text("حفظ القيد") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
