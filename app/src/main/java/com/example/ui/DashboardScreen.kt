package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ActiveSessionUser
import com.example.data.DashboardMetrics
import com.example.data.WorkspaceSettings
import com.example.ui.components.ChartBarData
import com.example.ui.components.FinancialBarChart
import com.example.ui.components.KpiCard
import com.example.ui.components.SampleDataBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCurrency
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMist
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldOnLight
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.InfoContainer
import com.example.ui.theme.InfoTeal
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@Composable
fun DashboardScreen(
    metrics: DashboardMetrics,
    settings: WorkspaceSettings,
    session: ActiveSessionUser,
    onNavigate: (AppDestination) -> Unit,
    onSeedSample: () -> Unit,
    onDeleteSample: () -> Unit,
    onExportSummaryPdf: () -> Unit
) {
    val cur = settings.currency

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Executive Hero Treasury Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(EmeraldDeep, EmeraldPrimary, Color(0xFF0A6C52))
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = settings.companyName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = "مرحباً، ${session.displayName} (${session.role.arabicLabel})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldSoft
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = GoldSoft.copy(alpha = 0.2f),
                                modifier = Modifier.border(1.dp, GoldSoft.copy(alpha = 0.6f), RoundedCornerShape(99.dp))
                            ) {
                                Text(
                                    text = "محفوظ محلياً",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldLight,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = "رصيد الصندوق والخزينة",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldSoft
                        )
                        Text(
                            text = formatCurrency(metrics.cashboxBalance, cur),
                            style = MaterialTheme.typography.displayLarge,
                            color = Color.White,
                            modifier = Modifier.testTag("dashboard_cashbox_balance")
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MiniHeroStat(
                                label = "رصيد البنك",
                                value = formatCurrency(metrics.bankBalance, cur),
                                modifier = Modifier.weight(1f)
                            )
                            MiniHeroStat(
                                label = "صافي الربح",
                                value = formatCurrency(metrics.netProfit, cur),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Sample data prompt or deletion banner
        item {
            if (metrics.hasSampleData) {
                SampleDataBanner(
                    canDelete = session.role.canDelete,
                    onDeleteSample = onDeleteSample
                )
            } else if (metrics.totalSales == 0.0 && metrics.customerCount == 0 && session.role.canWrite) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = GoldLight,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, GoldBorder, RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ابدأ بسرعة ببيانات تجريبية", style = MaterialTheme.typography.titleSmall, color = GoldOnLight)
                            Text("أضف فواتير وعملاء وأصناف تجريبية قابلة للحذف لاحقاً.", style = MaterialTheme.typography.bodySmall, color = GoldOnLight.copy(alpha = 0.85f))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onSeedSample,
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("seed_sample_data_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تحميل", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Low stock warning
        if (metrics.lowStockCount > 0) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = WarningContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigate(AppDestination.INVENTORY) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = "تنبيه مخزون", tint = WarningAmber)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            "تنبيه: يوجد ${metrics.lowStockCount} أصناف وصلت للحد الأدنى في المخزون",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF78350F)
                        )
                    }
                }
            }
        }

        // Core KPIs (Sales, Purchases, Expenses, Profit, Customers, Suppliers)
        item {
            SectionHeader(title = "المؤشرات المالية", subtitle = "تحديث مباشر من قاعدة البيانات المحلية")
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard(
                    title = "إجمالي المبيعات",
                    value = formatCurrency(metrics.totalSales, cur),
                    icon = Icons.Rounded.TrendingUp,
                    tintColor = EmeraldPrimary,
                    containerColor = EmeraldMist,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "إجمالي المشتريات",
                    value = formatCurrency(metrics.totalPurchases, cur),
                    icon = Icons.Rounded.ShoppingBag,
                    tintColor = InfoTeal,
                    containerColor = InfoContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }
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
                    title = "إجمالي الأرباح",
                    value = formatCurrency(metrics.netProfit, cur),
                    icon = Icons.Rounded.AccountBalanceWallet,
                    tintColor = GoldAccent,
                    containerColor = GoldLight,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard(
                    title = "عدد العملاء",
                    value = "${metrics.customerCount} عميل",
                    icon = Icons.Rounded.Groups,
                    tintColor = EmeraldPrimary,
                    containerColor = EmeraldMist,
                    badge = "لنا ${formatCurrency(metrics.receivables, cur)}",
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "عدد الموردين",
                    value = "${metrics.supplierCount} مورد",
                    icon = Icons.Rounded.LocalShipping,
                    tintColor = WarningAmber,
                    containerColor = WarningContainer,
                    badge = "علينا ${formatCurrency(metrics.payables, cur)}",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Financial Chart Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionHeader(
                        title = "ملخص الأداء المالي",
                        subtitle = "مقارنة المبيعات والمشتريات والمصروفات والربح",
                        action = {
                            OutlinedButton(
                                onClick = onExportSummaryPdf,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = "تصدير PDF", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("PDF", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FinancialBarChart(
                        bars = listOf(
                            ChartBarData("مبيعات", metrics.totalSales, EmeraldPrimary),
                            ChartBarData("مشتريات", metrics.totalPurchases, InfoTeal),
                            ChartBarData("مصروفات", metrics.totalExpenses, ExpenseRed),
                            ChartBarData("صافي ربح", metrics.netProfit.coerceAtLeast(0.0), GoldAccent)
                        ),
                        currency = cur
                    )
                }
            }
        }

        // Quick Modules Grid (All 12 Accounting Sections)
        item {
            SectionHeader(title = "الأقسام المحاسبية", subtitle = "وصول سريع لجميع وحدات النظام")
        }
        item {
            val actions = listOf(
                QuickModule("المبيعات والفواتير", Icons.Rounded.ReceiptLong, EmeraldPrimary, AppDestination.SALES),
                QuickModule("المشتريات", Icons.Rounded.ShoppingBag, InfoTeal, AppDestination.PURCHASES),
                QuickModule("العملاء وكشف الحساب", Icons.Rounded.Groups, EmeraldPrimary, AppDestination.CUSTOMERS),
                QuickModule("الموردون", Icons.Rounded.LocalShipping, WarningAmber, AppDestination.SUPPLIERS),
                QuickModule("المنتجات والمخزون", Icons.Rounded.Inventory2, GoldAccent, AppDestination.INVENTORY),
                QuickModule("المصروفات والإيرادات", Icons.Rounded.Payments, ExpenseRed, AppDestination.TREASURY),
                QuickModule("الصندوق والسندات", Icons.Rounded.AccountBalance, EmeraldDeep, AppDestination.VOUCHERS),
                QuickModule("القيود اليومية", Icons.Rounded.Book, InfoTeal, AppDestination.JOURNAL),
                QuickModule("التقارير والتصدير", Icons.Rounded.Assessment, GoldAccent, AppDestination.REPORTS)
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                actions.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { item ->
                            QuickModuleTile(
                                item = item,
                                onClick = { onNavigate(item.destination) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun MiniHeroStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.13f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = EmeraldSoft)
            Text(
                value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class QuickModule(
    val title: String,
    val icon: ImageVector,
    val color: Color,
    val destination: AppDestination
)

@Composable
private fun QuickModuleTile(
    item: QuickModule,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(item.color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.title,
                    tint = item.color,
                    modifier = Modifier.size(23.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
