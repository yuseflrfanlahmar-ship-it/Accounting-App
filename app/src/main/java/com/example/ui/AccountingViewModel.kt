package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountingRepository
import com.example.data.ActiveSessionUser
import com.example.data.CashTransaction
import com.example.data.DashboardMetrics
import com.example.data.Invoice
import com.example.data.InvoiceLineItem
import com.example.data.InvoiceType
import com.example.data.JournalEntry
import com.example.data.Party
import com.example.data.PartyType
import com.example.data.PaymentMethod
import com.example.data.Product
import com.example.data.StaffMember
import com.example.data.StatementRow
import com.example.data.TransactionType
import com.example.data.UserRole
import com.example.data.Voucher
import com.example.data.VoucherType
import com.example.data.WorkspaceSettings
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AccountingViewModel(
    private val repository: AccountingRepository
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _activeSession = MutableStateFlow(ActiveSessionUser())
    val activeSession: StateFlow<ActiveSessionUser> = _activeSession.asStateFlow()

    val settings: StateFlow<WorkspaceSettings> = repository.observeSettings()
        .map { it ?: WorkspaceSettings() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), WorkspaceSettings())

    val staff: StateFlow<List<StaffMember>> = repository.observeStaff()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val customers: StateFlow<List<Party>> = repository.observeCustomers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val suppliers: StateFlow<List<Party>> = repository.observeSuppliers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val products: StateFlow<List<Product>> = repository.observeProducts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val invoices: StateFlow<List<Invoice>> = repository.observeInvoices()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val transactions: StateFlow<List<CashTransaction>> = repository.observeTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val vouchers: StateFlow<List<Voucher>> = repository.observeVouchers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val journalEntries: StateFlow<List<JournalEntry>> = repository.observeJournalEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        invoices,
        transactions,
        vouchers,
        combine(customers, suppliers, products) { c, s, p -> Triple(c, s, p) }
    ) { invs, txs, vcs, triple ->
        val (custs, sups, prods) = triple
        val sales = invs.filter { it.parsedType == InvoiceType.SALE }.sumOf { it.totalAmount }
        val purchases = invs.filter { it.parsedType == InvoiceType.PURCHASE }.sumOf { it.totalAmount }
        val expenses = txs.filter { it.parsedType == TransactionType.EXPENSE }.sumOf { it.amount }
        val otherRev = txs.filter { it.parsedType == TransactionType.REVENUE }.sumOf { it.amount }
        val receipts = vcs.filter { it.parsedType == VoucherType.RECEIPT }.sumOf { it.amount }
        val payments = vcs.filter { it.parsedType == VoucherType.PAYMENT }.sumOf { it.amount }

        val cashInInvoices = invs.filter { it.parsedType == InvoiceType.SALE && it.parsedPayment == PaymentMethod.CASH }.sumOf { it.paidAmount }
        val bankInInvoices = invs.filter { it.parsedType == InvoiceType.SALE && it.parsedPayment == PaymentMethod.BANK }.sumOf { it.paidAmount }
        val cashOutInvoices = invs.filter { it.parsedType == InvoiceType.PURCHASE && it.parsedPayment == PaymentMethod.CASH }.sumOf { it.paidAmount }
        val bankOutInvoices = invs.filter { it.parsedType == InvoiceType.PURCHASE && it.parsedPayment == PaymentMethod.BANK }.sumOf { it.paidAmount }

        val cashInTx = txs.filter { it.parsedType == TransactionType.REVENUE && it.parsedPayment != PaymentMethod.BANK }.sumOf { it.amount }
        val bankInTx = txs.filter { it.parsedType == TransactionType.REVENUE && it.parsedPayment == PaymentMethod.BANK }.sumOf { it.amount }
        val cashOutTx = txs.filter { it.parsedType == TransactionType.EXPENSE && it.parsedPayment != PaymentMethod.BANK }.sumOf { it.amount }
        val bankOutTx = txs.filter { it.parsedType == TransactionType.EXPENSE && it.parsedPayment == PaymentMethod.BANK }.sumOf { it.amount }

        val cashInVc = vcs.filter { it.parsedType == VoucherType.RECEIPT && it.parsedPayment != PaymentMethod.BANK }.sumOf { it.amount }
        val bankInVc = vcs.filter { it.parsedType == VoucherType.RECEIPT && it.parsedPayment == PaymentMethod.BANK }.sumOf { it.amount }
        val cashOutVc = vcs.filter { it.parsedType == VoucherType.PAYMENT && it.parsedPayment != PaymentMethod.BANK }.sumOf { it.amount }
        val bankOutVc = vcs.filter { it.parsedType == VoucherType.PAYMENT && it.parsedPayment == PaymentMethod.BANK }.sumOf { it.amount }

        val receivables = custs.sumOf { it.openingBalance } +
            invs.filter { it.parsedType == InvoiceType.SALE }.sumOf { it.remainingAmount } -
            vcs.filter { it.parsedType == VoucherType.RECEIPT && it.parsedPartyType == PartyType.CUSTOMER }.sumOf { it.amount }
        val payables = sups.sumOf { it.openingBalance } +
            invs.filter { it.parsedType == InvoiceType.PURCHASE }.sumOf { it.remainingAmount } -
            vcs.filter { it.parsedType == VoucherType.PAYMENT && it.parsedPartyType == PartyType.SUPPLIER }.sumOf { it.amount }

        val hasSample = invs.any { it.sampleData } || custs.any { it.sampleData } || prods.any { it.sampleData }

        DashboardMetrics(
            totalSales = sales,
            totalPurchases = purchases,
            totalExpenses = expenses,
            otherRevenues = otherRev,
            netProfit = (sales + otherRev) - (purchases + expenses),
            cashboxBalance = (cashInInvoices + cashInTx + cashInVc) - (cashOutInvoices + cashOutTx + cashOutVc),
            bankBalance = (bankInInvoices + bankInTx + bankInVc) - (bankOutInvoices + bankOutTx + bankOutVc),
            receivables = receivables.coerceAtLeast(0.0),
            payables = payables.coerceAtLeast(0.0),
            inventoryValue = prods.sumOf { (it.stockQty.coerceAtLeast(0.0)) * it.buyPrice },
            customerCount = custs.size,
            supplierCount = sups.size,
            lowStockCount = prods.count { it.lowStock },
            totalReceiptVouchers = receipts,
            totalPaymentVouchers = payments,
            hasSampleData = hasSample
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DashboardMetrics())

    init {
        viewModelScope.launch {
            repository.ensureDefaultSettings()
        }
    }

    fun switchRolePreview(role: UserRole) {
        _activeSession.value = when (role) {
            UserRole.ADMIN -> ActiveSessionUser("المدير العام", settings.value.adminUsername, UserRole.ADMIN)
            UserRole.ACCOUNTANT -> ActiveSessionUser("حساب محاسب", "محاسب", UserRole.ACCOUNTANT)
            UserRole.VIEWER -> ActiveSessionUser("حساب مشاهد", "مشاهد", UserRole.VIEWER)
        }
        _events.tryEmit("تم التبديل إلى صلاحية: ${role.arabicLabel}")
    }

    fun buildStatementForParty(party: Party, isCustomer: Boolean): List<StatementRow> {
        var balance = party.openingBalance
        val rows = mutableListOf(
            StatementRow(
                dateMillis = 0L,
                reference = "افتتاحي",
                description = "رصيد افتتاحي",
                debit = if (balance > 0) balance else 0.0,
                credit = if (balance < 0) -balance else 0.0,
                runningBalance = balance
            )
        )
        val invType = if (isCustomer) InvoiceType.SALE else InvoiceType.PURCHASE
        val vcType = if (isCustomer) VoucherType.RECEIPT else VoucherType.PAYMENT
        val pType = if (isCustomer) PartyType.CUSTOMER else PartyType.SUPPLIER

        val eventsList = mutableListOf<Triple<Long, String, Pair<String, Pair<Double, Double>>>>()
        invoices.value.filter { it.parsedType == invType && (it.partyId == party.id || it.partyName == party.name) }
            .forEach { inv ->
                eventsList.add(Triple(inv.dateMillis, inv.invoiceNumber, "فاتورة ${inv.parsedType.arabicLabel}" to (inv.totalAmount to inv.paidAmount)))
            }
        vouchers.value.filter { it.parsedType == vcType && it.parsedPartyType == pType && (it.partyId == party.id || it.partyName == party.name) }
            .forEach { vc ->
                eventsList.add(Triple(vc.dateMillis, vc.voucherNumber, vc.parsedType.arabicLabel to (0.0 to vc.amount)))
            }

        eventsList.sortedBy { it.first }.forEach { (date, ref, pair) ->
            val (desc, amounts) = pair
            val (debit, credit) = amounts
            balance += (debit - credit)
            rows.add(StatementRow(date, ref, desc, debit, credit, balance))
        }
        return rows
    }

    fun saveParty(isCustomer: Boolean, party: Party, onSuccess: () -> Unit = {}) {
        if (!_activeSession.value.role.canWrite) {
            _events.tryEmit("ليس لديك صلاحية الإضافة أو التعديل")
            return
        }
        launchAction("تم حفظ البيانات بنجاح", onSuccess) {
            repository.saveParty(isCustomer, party)
        }
    }

    fun saveProduct(product: Product, onSuccess: () -> Unit = {}) {
        if (!_activeSession.value.role.canWrite) {
            _events.tryEmit("ليس لديك صلاحية الإضافة أو التعديل")
            return
        }
        launchAction("تم حفظ الصنف في المخزون", onSuccess) {
            repository.saveProduct(product)
        }
    }

    fun adjustStock(productId: String, newQty: Double) {
        if (!_activeSession.value.role.canWrite) {
            _events.tryEmit("ليس لديك صلاحية تعديل المخزون")
            return
        }
        launchAction("تم تحديث كمية المخزون") {
            repository.adjustProductStock(productId, newQty)
        }
    }

    fun createInvoice(invoice: Invoice, lines: List<InvoiceLineItem>, onSuccess: () -> Unit = {}) {
        if (!_activeSession.value.role.canWrite) {
            _events.tryEmit("ليس لديك صلاحية إصدار الفواتير")
            return
        }
        launchAction("تم إصدار الفاتورة وتحديث المخزون والقيود", onSuccess) {
            repository.createInvoice(invoice, lines)
        }
    }

    fun recordInvoicePayment(invoice: Invoice, amount: Double, onSuccess: () -> Unit = {}) {
        if (!_activeSession.value.role.canWrite) {
            _events.tryEmit("ليس لديك صلاحية تحصيل الفواتير")
            return
        }
        launchAction("تم تسجيل الدفعة وتحديث حالة الفاتورة", onSuccess) {
            repository.recordInvoicePayment(invoice, amount)
        }
    }

    fun saveTransaction(tx: CashTransaction, onSuccess: () -> Unit = {}) {
        if (!_activeSession.value.role.canWrite) {
            _events.tryEmit("ليس لديك صلاحية تسجيل العمليات المالية")
            return
        }
        launchAction("تم حفظ العملية والقيد المحاسبي", onSuccess) {
            repository.saveTransaction(tx)
        }
    }

    fun createVoucher(voucher: Voucher, onSuccess: () -> Unit = {}) {
        if (!_activeSession.value.role.canWrite) {
            _events.tryEmit("ليس لديك صلاحية إصدار السندات")
            return
        }
        launchAction("تم إصدار السند وتحديث الخزينة", onSuccess) {
            repository.createVoucher(voucher)
        }
    }

    fun saveJournalEntry(entry: JournalEntry, onSuccess: () -> Unit = {}) {
        if (!_activeSession.value.role.canWrite) {
            _events.tryEmit("ليس لديك صلاحية تسجيل القيود اليومية")
            return
        }
        launchAction("تم حفظ القيد اليومي", onSuccess) {
            repository.saveJournalEntry(entry)
        }
    }

    fun saveStaff(member: StaffMember, rawPassword: String?, onSuccess: () -> Unit = {}) {
        if (_activeSession.value.role != UserRole.ADMIN) {
            _events.tryEmit("إدارة المستخدمين متاحة لصلاحية المدير فقط")
            return
        }
        launchAction("تم حفظ بيانات المستخدم", onSuccess) {
            repository.saveStaff(member, rawPassword)
        }
    }

    fun updateSettings(
        companyName: String,
        currency: String,
        taxRate: Double,
        phone: String,
        address: String,
        requireAppPin: Boolean,
        adminUsername: String,
        newPasswordPlain: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        if (_activeSession.value.role != UserRole.ADMIN) {
            _events.tryEmit("تعديل الإعدادات متاح للمدير فقط")
            return
        }
        launchAction("تم تحديث إعدادات المنشأة بنجاح", onSuccess) {
            repository.updateSettings(
                companyName, currency, taxRate, phone, address, requireAppPin, adminUsername, newPasswordPlain
            )
        }
    }

    fun deleteRecord(collection: String, docId: String) {
        if (!_activeSession.value.role.canDelete) {
            _events.tryEmit("عذراً، الحذف متاح بصلاحية المدير فقط")
            return
        }
        launchAction("تم حذف السجل بنجاح") {
            repository.deleteDocument(collection, docId)
        }
    }

    fun seedSampleData() {
        if (!_activeSession.value.role.canWrite) {
            _events.tryEmit("ليس لديك صلاحية تحميل البيانات التجريبية")
            return
        }
        launchAction("تم تحميل البيانات التجريبية بنجاح") {
            repository.seedSampleData()
        }
    }

    fun deleteAllSampleData() {
        if (!_activeSession.value.role.canDelete) {
            _events.tryEmit("حذف البيانات التجريبية متاح بصلاحية المدير فقط")
            return
        }
        launchAction("تم حذف جميع البيانات التجريبية بنجاح") {
            repository.deleteAllSampleData()
        }
    }

    private fun launchAction(
        successMsg: String,
        onSuccess: () -> Unit = {},
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(successMsg)
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "حدث خطأ أثناء تنفيذ العملية")
            }
        }
    }
}
