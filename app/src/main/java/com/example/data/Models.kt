package com.example.data

enum class UserRole(val arabicLabel: String) {
    ADMIN("مدير"),
    ACCOUNTANT("محاسب"),
    VIEWER("مشاهد");

    val canWrite: Boolean get() = this == ADMIN || this == ACCOUNTANT
    val canDelete: Boolean get() = this == ADMIN

    companion object {
        fun safeParse(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: ACCOUNTANT
    }
}

enum class InvoiceType(val arabicLabel: String) {
    SALE("مبيعات"),
    PURCHASE("مشتريات");

    companion object {
        fun safeParse(raw: String?): InvoiceType =
            entries.firstOrNull { it.name == raw } ?: SALE
    }
}

enum class PaymentMethod(val arabicLabel: String) {
    CASH("نقدي"),
    BANK("تحويل بنكي"),
    CREDIT("آجل");

    companion object {
        fun safeParse(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: CASH
    }
}

enum class InvoiceStatus(val arabicLabel: String) {
    PAID("مدفوعة"),
    PARTIAL("جزئية"),
    UNPAID("غير مدفوعة");

    companion object {
        fun safeParse(raw: String?): InvoiceStatus =
            entries.firstOrNull { it.name == raw } ?: PAID
    }
}

enum class TransactionType(val arabicLabel: String) {
    EXPENSE("مصروف"),
    REVENUE("إيراد");

    companion object {
        fun safeParse(raw: String?): TransactionType =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

enum class VoucherType(val arabicLabel: String) {
    RECEIPT("سند قبض"),
    PAYMENT("سند صرف");

    companion object {
        fun safeParse(raw: String?): VoucherType =
            entries.firstOrNull { it.name == raw } ?: RECEIPT
    }
}

enum class PartyType(val arabicLabel: String) {
    CUSTOMER("عميل"),
    SUPPLIER("مورد"),
    OTHER("جهة أخرى");

    companion object {
        fun safeParse(raw: String?): PartyType =
            entries.firstOrNull { it.name == raw } ?: CUSTOMER
    }
}

data class WorkspaceSettings(
    val id: String = "profile",
    val companyName: String = "شركة المحاسب الذكي للتجارة",
    val currency: String = "ر.س",
    val taxRate: Double = 15.0,
    val adminUsername: String = "مدير",
    val adminPasswordHash: String = "",
    val requireAppPin: Boolean = false,
    val phone: String = "",
    val address: String = ""
)

data class StaffMember(
    val id: String = "",
    val displayName: String = "",
    val username: String = "",
    val role: String = UserRole.ACCOUNTANT.name,
    val active: Boolean = true,
    val passwordHash: String = ""
) {
    val parsedRole: UserRole get() = UserRole.safeParse(role)
}

data class Party(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val openingBalance: Double = 0.0,
    val notes: String = "",
    val sampleData: Boolean = false
)

data class Product(
    val id: String = "",
    val name: String = "",
    val sku: String = "",
    val category: String = "عام",
    val unit: String = "قطعة",
    val buyPrice: Double = 0.0,
    val sellPrice: Double = 0.0,
    val stockQty: Double = 0.0,
    val minStock: Double = 5.0,
    val sampleData: Boolean = false
) {
    val lowStock: Boolean get() = stockQty <= minStock
    val profitMarginPercent: Double
        get() = if (buyPrice > 0.0) ((sellPrice - buyPrice) / buyPrice) * 100.0 else 0.0
}

data class InvoiceLineItem(
    val productId: String = "",
    val productName: String = "",
    val qty: Double = 1.0,
    val unitPrice: Double = 0.0,
    val total: Double = 0.0
)

data class Invoice(
    val id: String = "",
    val invoiceNumber: String = "",
    val invoiceType: String = InvoiceType.SALE.name,
    val partyId: String = "",
    val partyName: String = "",
    val paymentMethod: String = PaymentMethod.CASH.name,
    val status: String = InvoiceStatus.PAID.name,
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val taxAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val lineItems: List<InvoiceLineItem> = emptyList(),
    val notes: String = "",
    val dateMillis: Long = System.currentTimeMillis(),
    val sampleData: Boolean = false
) {
    val parsedType: InvoiceType get() = InvoiceType.safeParse(invoiceType)
    val parsedPayment: PaymentMethod get() = PaymentMethod.safeParse(paymentMethod)
    val parsedStatus: InvoiceStatus get() = InvoiceStatus.safeParse(status)
    val remainingAmount: Double get() = (totalAmount - paidAmount).coerceAtLeast(0.0)
    val parsedLineItems: List<InvoiceLineItem> get() = lineItems
}

data class CashTransaction(
    val id: String = "",
    val txType: String = TransactionType.EXPENSE.name,
    val category: String = "تشغيلية",
    val title: String = "",
    val amount: Double = 0.0,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val reference: String = "",
    val notes: String = "",
    val dateMillis: Long = System.currentTimeMillis(),
    val sampleData: Boolean = false
) {
    val parsedType: TransactionType get() = TransactionType.safeParse(txType)
    val parsedPayment: PaymentMethod get() = PaymentMethod.safeParse(paymentMethod)
}

data class Voucher(
    val id: String = "",
    val voucherNumber: String = "",
    val voucherType: String = VoucherType.RECEIPT.name,
    val partyType: String = PartyType.CUSTOMER.name,
    val partyId: String = "",
    val partyName: String = "",
    val amount: Double = 0.0,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val notes: String = "",
    val dateMillis: Long = System.currentTimeMillis(),
    val sampleData: Boolean = false
) {
    val parsedType: VoucherType get() = VoucherType.safeParse(voucherType)
    val parsedPartyType: PartyType get() = PartyType.safeParse(partyType)
    val parsedPayment: PaymentMethod get() = PaymentMethod.safeParse(paymentMethod)
}

data class JournalEntry(
    val id: String = "",
    val entryNumber: String = "",
    val description: String = "",
    val debitAccount: String = "",
    val creditAccount: String = "",
    val amount: Double = 0.0,
    val reference: String = "",
    val dateMillis: Long = System.currentTimeMillis(),
    val sampleData: Boolean = false
)

data class DashboardMetrics(
    val totalSales: Double = 0.0,
    val totalPurchases: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val otherRevenues: Double = 0.0,
    val netProfit: Double = 0.0,
    val cashboxBalance: Double = 0.0,
    val bankBalance: Double = 0.0,
    val receivables: Double = 0.0,
    val payables: Double = 0.0,
    val inventoryValue: Double = 0.0,
    val customerCount: Int = 0,
    val supplierCount: Int = 0,
    val lowStockCount: Int = 0,
    val totalReceiptVouchers: Double = 0.0,
    val totalPaymentVouchers: Double = 0.0,
    val hasSampleData: Boolean = false
)

data class StatementRow(
    val dateMillis: Long,
    val reference: String,
    val description: String,
    val debit: Double,
    val credit: Double,
    val runningBalance: Double
)

data class ActiveSessionUser(
    val displayName: String = "المدير العام",
    val username: String = "مدير",
    val role: UserRole = UserRole.ADMIN
)
