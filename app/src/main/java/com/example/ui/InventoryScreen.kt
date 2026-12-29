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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.data.ExportHelper
import com.example.data.Product
import com.example.data.WorkspaceSettings
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCurrency
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMist
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@Composable
fun InventoryScreen(
    products: List<Product>,
    settings: WorkspaceSettings,
    session: ActiveSessionUser,
    onSaveProduct: (Product, () -> Unit) -> Unit,
    onAdjustStock: (String, Double) -> Unit,
    onDeleteProduct: (String) -> Unit
) {
    val context = LocalContext.current
    val cur = settings.currency
    var search by remember { mutableStateOf("") }
    var lowOnly by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Product?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Product?>(null) }

    val filtered = remember(products, search, lowOnly) {
        products.filter { p ->
            (!lowOnly || p.lowStock) &&
                (search.isBlank() || p.name.contains(search, true) || p.sku.contains(search, true) || p.category.contains(search, true))
        }
    }

    Scaffold(
        floatingActionButton = {
            if (session.role.canWrite) {
                FloatingActionButton(
                    onClick = { editing = null; showForm = true },
                    containerColor = EmeraldPrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "إضافة صنف")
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
                        placeholder = { Text("بحث بالاسم أو الرمز أو التصنيف") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val csv = ExportHelper.generateCsvFile(
                                context,
                                "inventory_products",
                                listOf("الصنف", "SKU", "التصنيف", "الوحدة", "سعر الشراء", "سعر البيع", "الكمية", "حد التنبيه"),
                                filtered.map {
                                    listOf(
                                        it.name, it.sku, it.category, it.unit,
                                        it.buyPrice.toString(), it.sellPrice.toString(),
                                        it.stockQty.toString(), it.minStock.toString()
                                    )
                                }
                            )
                            ExportHelper.shareFile(context, csv, "text/csv", "تصدير المخزون Excel")
                        }
                    ) {
                        Icon(Icons.Rounded.TableChart, contentDescription = "تصدير Excel", tint = EmeraldPrimary)
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !lowOnly,
                        onClick = { lowOnly = false },
                        label = { Text("كل الأصناف (${products.size})") }
                    )
                    FilterChip(
                        selected = lowOnly,
                        onClick = { lowOnly = !lowOnly },
                        label = { Text("مخزون منخفض (${products.count { it.lowStock }})") }
                    )
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateBox(
                        title = "لا توجد أصناف مطابقة",
                        subtitle = "أضف منتجاتك لتتبع الكميات والأسعار وهامش الربح وتحديثها تلقائياً مع الفواتير.",
                        icon = Icons.Rounded.Inventory2,
                        actionLabel = if (session.role.canWrite) "إضافة صنف جديد" else null,
                        onAction = if (session.role.canWrite) ({ editing = null; showForm = true }) else null
                    )
                }
            } else {
                items(filtered, key = { it.id }) { prod ->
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
                                    Text(prod.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${prod.category}  •  ${if (prod.sku.isNotBlank()) prod.sku else prod.unit}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    text = if (prod.lowStock) "منخفض: ${prod.stockQty}" else "متوفر: ${prod.stockQty} ${prod.unit}",
                                    textColor = if (prod.lowStock) WarningAmber else EmeraldPrimary,
                                    bgColor = if (prod.lowStock) WarningContainer else EmeraldMist
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("شراء: ${formatCurrency(prod.buyPrice, cur)}", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "بيع: ${formatCurrency(prod.sellPrice, cur)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = EmeraldDeep
                                )
                                Text(
                                    "الربح: ${"%.0f".format(prod.profitMarginPercent)}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GoldAccent
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (session.role.canWrite) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { onAdjustStock(prod.id, (prod.stockQty - 1.0).coerceAtLeast(0.0)) }) {
                                            Icon(Icons.Rounded.Remove, contentDescription = "إنقاص الكمية", tint = ExpenseRed)
                                        }
                                        Text("${prod.stockQty}", style = MaterialTheme.typography.titleSmall)
                                        IconButton(onClick = { onAdjustStock(prod.id, prod.stockQty + 1.0) }) {
                                            Icon(Icons.Rounded.Add, contentDescription = "زيادة الكمية", tint = EmeraldPrimary)
                                        }
                                    }
                                } else {
                                    Spacer(modifier = Modifier.height(1.dp))
                                }
                                Row {
                                    if (session.role.canWrite) {
                                        IconButton(onClick = { editing = prod; showForm = true }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "تعديل", tint = EmeraldPrimary)
                                        }
                                    }
                                    if (session.role.canDelete) {
                                        IconButton(onClick = { deleting = prod }) {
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
        ProductFormDialog(
            initial = editing,
            onDismiss = { showForm = false },
            onSave = { p -> onSaveProduct(p) { showForm = false } }
        )
    }

    deleting?.let { p ->
        ConfirmDeleteDialog(
            title = "حذف الصنف",
            message = "هل تريد حذف «${p.name}» من المخزون نهائياً؟",
            onConfirm = { onDeleteProduct(p.id) },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
private fun ProductFormDialog(
    initial: Product?,
    onDismiss: () -> Unit,
    onSave: (Product) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var sku by remember { mutableStateOf(initial?.sku ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "عام") }
    var unit by remember { mutableStateOf(initial?.unit ?: "قطعة") }
    var buyStr by remember { mutableStateOf((initial?.buyPrice ?: 0.0).toString()) }
    var sellStr by remember { mutableStateOf((initial?.sellPrice ?: 0.0).toString()) }
    var qtyStr by remember { mutableStateOf((initial?.stockQty ?: 0.0).toString()) }
    var minStr by remember { mutableStateOf((initial?.minStock ?: 5.0).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "إضافة صنف جديد" else "تعديل الصنف") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم الصنف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sku, onValueChange = { sku = it }, label = { Text("رمز SKU") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("الوحدة") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("التصنيف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = buyStr, onValueChange = { buyStr = it }, label = { Text("سعر الشراء") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = sellStr, onValueChange = { sellStr = it }, label = { Text("سعر البيع") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = qtyStr, onValueChange = { qtyStr = it }, label = { Text("الكمية") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = minStr, onValueChange = { minStr = it }, label = { Text("حد التنبيه") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = (initial ?: Product()).copy(
                        name = name.trim(),
                        sku = sku.trim(),
                        category = category.trim().ifEmpty { "عام" },
                        unit = unit.trim().ifEmpty { "قطعة" },
                        buyPrice = buyStr.toDoubleOrNull() ?: 0.0,
                        sellPrice = sellStr.toDoubleOrNull() ?: 0.0,
                        stockQty = qtyStr.toDoubleOrNull() ?: 0.0,
                        minStock = minStr.toDoubleOrNull() ?: 5.0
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
