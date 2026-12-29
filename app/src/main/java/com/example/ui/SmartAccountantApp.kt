package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AccountingRepository
import com.example.data.ExportHelper
import com.example.data.InvoiceType
import com.example.data.local.SmartAccountantDatabase
import com.example.ui.theme.EmeraldDeep

enum class AppDestination(val title: String, val icon: ImageVector, val showInBottomBar: Boolean = false) {
    DASHBOARD("الرئيسية", Icons.Rounded.Dashboard, true),
    SALES("المبيعات", Icons.Rounded.ReceiptLong, true),
    PURCHASES("المشتريات", Icons.Rounded.ReceiptLong, false),
    CUSTOMERS("العملاء", Icons.Rounded.Dashboard, false),
    SUPPLIERS("الموردون", Icons.Rounded.Dashboard, false),
    INVENTORY("المخزون", Icons.Rounded.Inventory2, true),
    TREASURY("الخزينة", Icons.Rounded.AccountBalance, true),
    VOUCHERS("السندات", Icons.Rounded.AccountBalance, false),
    JOURNAL("القيود", Icons.Rounded.Assessment, false),
    REPORTS("التقارير", Icons.Rounded.Assessment, true),
    SETTINGS("الإعدادات", Icons.Rounded.Settings, false)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartAccountantWorkspace() {
    val context = LocalContext.current

    val vm: AccountingViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val db = SmartAccountantDatabase.getInstance(app)
                AccountingViewModel(AccountingRepository(db.accountingDao()))
            }
        }
    )

    val settings by vm.settings.collectAsStateWithLifecycle()
    val metrics by vm.dashboardMetrics.collectAsStateWithLifecycle()
    val staff by vm.staff.collectAsStateWithLifecycle()
    val customers by vm.customers.collectAsStateWithLifecycle()
    val suppliers by vm.suppliers.collectAsStateWithLifecycle()
    val products by vm.products.collectAsStateWithLifecycle()
    val invoices by vm.invoices.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val vouchers by vm.vouchers.collectAsStateWithLifecycle()
    val entries by vm.journalEntries.collectAsStateWithLifecycle()
    val session by vm.activeSession.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(vm) {
        vm.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var currentDest by remember { mutableStateOf(AppDestination.DASHBOARD) }
    val bottomItems = remember { AppDestination.entries.filter { it.showInBottomBar } }

    if (currentDest != AppDestination.DASHBOARD) {
        BackHandler { currentDest = AppDestination.DASHBOARD }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = if (currentDest == AppDestination.DASHBOARD) "نظام المحاسب الذكي" else currentDest.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                    },
                    navigationIcon = {
                        if (currentDest != AppDestination.DASHBOARD) {
                            IconButton(onClick = { currentDest = AppDestination.DASHBOARD }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "العودة",
                                    tint = Color.White
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { currentDest = AppDestination.SETTINGS }) {
                            Icon(Icons.Rounded.Settings, contentDescription = "الإعدادات", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = EmeraldDeep)
                )
            },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        bottomItems.forEach { dest ->
                            NavigationBarItem(
                                selected = currentDest == dest,
                                onClick = { currentDest = dest },
                                icon = { Icon(dest.icon, contentDescription = dest.title) },
                                label = { Text(dest.title, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        bottomItems.forEach { dest ->
                            NavigationRailItem(
                                selected = currentDest == dest,
                                onClick = { currentDest = dest },
                                icon = { Icon(dest.icon, contentDescription = dest.title) },
                                label = { Text(dest.title, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        NavigationRailItem(
                            selected = currentDest == AppDestination.SETTINGS,
                            onClick = { currentDest = AppDestination.SETTINGS },
                            icon = { Icon(Icons.Rounded.Settings, contentDescription = "الإعدادات") },
                            label = { Text("الإعدادات", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentDest) {
                        AppDestination.DASHBOARD -> DashboardScreen(
                            metrics = metrics,
                            settings = settings,
                            session = session,
                            onNavigate = { currentDest = it },
                            onSeedSample = { vm.seedSampleData() },
                            onDeleteSample = { vm.deleteAllSampleData() },
                            onExportSummaryPdf = {
                                val file = ExportHelper.generateFinancialReportPdf(context, settings, metrics)
                                ExportHelper.shareFile(context, file, "application/pdf", "مشاركة التقرير المالي PDF")
                            }
                        )
                        AppDestination.SALES -> InvoicesScreen(
                            invoiceType = InvoiceType.SALE,
                            invoices = invoices,
                            parties = customers,
                            products = products,
                            settings = settings,
                            session = session,
                            onCreateInvoice = { inv, lines, done -> vm.createInvoice(inv, lines, done) },
                            onRecordPayment = { inv, amt -> vm.recordInvoicePayment(inv, amt) },
                            onDeleteInvoice = { id -> vm.deleteRecord("invoices", id) }
                        )
                        AppDestination.PURCHASES -> InvoicesScreen(
                            invoiceType = InvoiceType.PURCHASE,
                            invoices = invoices,
                            parties = suppliers,
                            products = products,
                            settings = settings,
                            session = session,
                            onCreateInvoice = { inv, lines, done -> vm.createInvoice(inv, lines, done) },
                            onRecordPayment = { inv, amt -> vm.recordInvoicePayment(inv, amt) },
                            onDeleteInvoice = { id -> vm.deleteRecord("invoices", id) }
                        )
                        AppDestination.CUSTOMERS -> PartiesScreen(
                            isCustomer = true,
                            parties = customers,
                            settings = settings,
                            metrics = metrics,
                            session = session,
                            buildStatement = { p, c -> vm.buildStatementForParty(p, c) },
                            onSaveParty = { p, done -> vm.saveParty(true, p, done) },
                            onDeleteParty = { id -> vm.deleteRecord("customers", id) }
                        )
                        AppDestination.SUPPLIERS -> PartiesScreen(
                            isCustomer = false,
                            parties = suppliers,
                            settings = settings,
                            metrics = metrics,
                            session = session,
                            buildStatement = { p, c -> vm.buildStatementForParty(p, c) },
                            onSaveParty = { p, done -> vm.saveParty(false, p, done) },
                            onDeleteParty = { id -> vm.deleteRecord("suppliers", id) }
                        )
                        AppDestination.INVENTORY -> InventoryScreen(
                            products = products,
                            settings = settings,
                            session = session,
                            onSaveProduct = { p, done -> vm.saveProduct(p, done) },
                            onAdjustStock = { id, qty -> vm.adjustStock(id, qty) },
                            onDeleteProduct = { id -> vm.deleteRecord("products", id) }
                        )
                        AppDestination.TREASURY, AppDestination.VOUCHERS -> TreasuryScreen(
                            initialTab = if (currentDest == AppDestination.VOUCHERS) 1 else 0,
                            metrics = metrics,
                            transactions = transactions,
                            vouchers = vouchers,
                            customers = customers,
                            suppliers = suppliers,
                            settings = settings,
                            session = session,
                            onSaveTransaction = { tx, done -> vm.saveTransaction(tx, done) },
                            onCreateVoucher = { vc, done -> vm.createVoucher(vc, done) },
                            onDeleteTransaction = { id -> vm.deleteRecord("transactions", id) },
                            onDeleteVoucher = { id -> vm.deleteRecord("vouchers", id) }
                        )
                        AppDestination.JOURNAL, AppDestination.REPORTS -> AccountingReportsScreen(
                            initialTab = if (currentDest == AppDestination.REPORTS) 1 else 0,
                            metrics = metrics,
                            entries = entries,
                            settings = settings,
                            session = session,
                            onSaveEntry = { je, done -> vm.saveJournalEntry(je, done) },
                            onDeleteEntry = { id -> vm.deleteRecord("journalEntries", id) }
                        )
                        AppDestination.SETTINGS -> SettingsAndUsersScreen(
                            settings = settings,
                            metrics = metrics,
                            staff = staff,
                            session = session,
                            onSaveSettings = { name, cur, tax, ph, addr, usr, pwd ->
                                vm.updateSettings(name, cur, tax, ph, addr, false, usr, pwd)
                            },
                            onSaveStaff = { m, pwd, done -> vm.saveStaff(m, pwd, done) },
                            onDeleteStaff = { id -> vm.deleteRecord("staff", id) },
                            onSwitchRolePreview = { r -> vm.switchRolePreview(r) },
                            onSeedSample = { vm.seedSampleData() },
                            onDeleteSample = { vm.deleteAllSampleData() }
                        )
                    }
                }
            }
        }
    }
}
