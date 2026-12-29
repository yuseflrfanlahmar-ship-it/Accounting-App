package com.example.data

import com.example.data.local.AccountingDao
import com.example.data.local.InvoiceEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.PartyEntity
import com.example.data.local.ProductEntity
import com.example.data.local.SettingsEntity
import com.example.data.local.StaffEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.VoucherEntity
import com.example.data.local.encodeLineItems
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class AccountingRepository(
    private val dao: AccountingDao
) {
    fun observeSettings(): Flow<WorkspaceSettings?> =
        dao.observeSettings().map { it?.toDomain() }

    fun observeStaff(): Flow<List<StaffMember>> =
        dao.observeStaff().map { list -> list.map { it.toDomain() } }

    fun observeCustomers(): Flow<List<Party>> =
        dao.observeParties(isCustomer = true).map { list -> list.map { it.toDomain() } }

    fun observeSuppliers(): Flow<List<Party>> =
        dao.observeParties(isCustomer = false).map { list -> list.map { it.toDomain() } }

    fun observeProducts(): Flow<List<Product>> =
        dao.observeProducts().map { list -> list.map { it.toDomain() } }

    fun observeInvoices(): Flow<List<Invoice>> =
        dao.observeInvoices().map { list -> list.map { it.toDomain() } }

    fun observeTransactions(): Flow<List<CashTransaction>> =
        dao.observeTransactions().map { list -> list.map { it.toDomain() } }

    fun observeVouchers(): Flow<List<Voucher>> =
        dao.observeVouchers().map { list -> list.map { it.toDomain() } }

    fun observeJournalEntries(): Flow<List<JournalEntry>> =
        dao.observeJournalEntries().map { list -> list.map { it.toDomain() } }

    suspend fun ensureDefaultSettings(): Result<Unit> = runSafe {
        if (dao.getSettings() == null) {
            dao.upsertSettings(
                SettingsEntity(
                    id = "profile",
                    companyName = "شركة المحاسب الذكي للتجارة",
                    currency = "ر.س",
                    taxRate = 15.0,
                    adminUsername = "مدير",
                    adminPasswordHash = sha256Hex("123"),
                    requireAppPin = false,
                    phone = "",
                    address = ""
                )
            )
        }
    }

    suspend fun updateSettings(
        companyName: String,
        currency: String,
        taxRate: Double,
        phone: String,
        address: String,
        requireAppPin: Boolean,
        adminUsername: String,
        newPasswordPlain: String? = null
    ): Result<Unit> = runSafe {
        val current = dao.getSettings()
        val cleanName = companyName.trim().take(120)
        require(cleanName.isNotEmpty()) { "يرجى إدخال اسم المنشأة" }
        val passwordHash = if (!newPasswordPlain.isNullOrBlank()) {
            sha256Hex(newPasswordPlain.trim())
        } else {
            current?.adminPasswordHash?.ifBlank { sha256Hex("123") } ?: sha256Hex("123")
        }
        dao.upsertSettings(
            SettingsEntity(
                id = "profile",
                companyName = cleanName,
                currency = currency.trim().take(20).ifEmpty { "ر.س" },
                taxRate = taxRate.coerceIn(0.0, 100.0),
                adminUsername = adminUsername.trim().take(60).ifEmpty { "مدير" },
                adminPasswordHash = passwordHash,
                requireAppPin = requireAppPin,
                phone = phone.trim().take(40),
                address = address.trim().take(240)
            )
        )
    }

    suspend fun saveStaff(member: StaffMember, rawPassword: String?): Result<Unit> = runSafe {
        require(member.displayName.isNotBlank() && member.username.isNotBlank()) { "يرجى تعبئة الاسم واسم المستخدم" }
        val id = member.id.ifBlank { "st_${shortId()}" }
        val hash = if (!rawPassword.isNullOrBlank()) {
            sha256Hex(rawPassword.trim())
        } else {
            member.passwordHash.ifBlank { sha256Hex("123") }
        }
        dao.upsertStaff(
            StaffEntity(
                id = id,
                displayName = member.displayName.trim().take(80),
                username = member.username.trim().take(60),
                role = member.parsedRole.name,
                active = member.active,
                passwordHash = hash
            )
        )
    }

    suspend fun saveParty(isCustomer: Boolean, party: Party): Result<Unit> = runSafe {
        val cleanName = party.name.trim().take(120)
        require(cleanName.isNotEmpty()) { "يرجى إدخال الاسم" }
        val id = party.id.ifBlank { "${if (isCustomer) "cu" else "su"}_${shortId()}" }
        dao.upsertParty(
            PartyEntity(
                id = id,
                isCustomer = isCustomer,
                name = cleanName,
                phone = party.phone.trim().take(40),
                email = party.email.trim().take(120),
                address = party.address.trim().take(240),
                openingBalance = party.openingBalance,
                notes = party.notes.trim().take(500),
                sampleData = party.sampleData
            )
        )
    }

    suspend fun saveProduct(product: Product): Result<Unit> = runSafe {
        val cleanName = product.name.trim().take(120)
        require(cleanName.isNotEmpty()) { "يرجى إدخال اسم الصنف" }
        val id = product.id.ifBlank { "pr_${shortId()}" }
        dao.upsertProduct(
            ProductEntity(
                id = id,
                name = cleanName,
                sku = product.sku.trim().take(60),
                category = product.category.trim().take(60).ifEmpty { "عام" },
                unit = product.unit.trim().take(30).ifEmpty { "قطعة" },
                buyPrice = product.buyPrice.coerceAtLeast(0.0),
                sellPrice = product.sellPrice.coerceAtLeast(0.0),
                stockQty = product.stockQty,
                minStock = product.minStock.coerceAtLeast(0.0),
                sampleData = product.sampleData
            )
        )
    }

    suspend fun adjustProductStock(productId: String, newQty: Double): Result<Unit> = runSafe {
        dao.updateProductStock(productId, newQty)
    }

    suspend fun createInvoice(
        invoice: Invoice,
        lineItems: List<InvoiceLineItem>
    ): Result<Unit> = runSafe {
        require(invoice.partyName.isNotBlank()) { "يرجى اختيار العميل أو المورد" }
        require(lineItems.isNotEmpty()) { "يرجى إضافة صنف واحد على الأقل" }

        val id = "inv_${shortId()}"
        val status = when {
            invoice.paidAmount >= invoice.totalAmount - 0.01 -> InvoiceStatus.PAID
            invoice.paidAmount > 0.0 -> InvoiceStatus.PARTIAL
            else -> InvoiceStatus.UNPAID
        }
        dao.upsertInvoice(
            InvoiceEntity(
                id = id,
                invoiceNumber = invoice.invoiceNumber.trim().take(60),
                invoiceType = invoice.parsedType.name,
                partyId = invoice.partyId.trim(),
                partyName = invoice.partyName.trim().take(120),
                paymentMethod = invoice.parsedPayment.name,
                status = status.name,
                subtotal = invoice.subtotal.coerceAtLeast(0.0),
                discount = invoice.discount.coerceAtLeast(0.0),
                taxAmount = invoice.taxAmount.coerceAtLeast(0.0),
                totalAmount = invoice.totalAmount.coerceAtLeast(0.0),
                paidAmount = invoice.paidAmount.coerceIn(0.0, invoice.totalAmount.coerceAtLeast(0.0)),
                itemsJson = encodeLineItems(lineItems.take(50)),
                notes = invoice.notes.trim().take(500),
                dateMillis = invoice.dateMillis,
                sampleData = invoice.sampleData
            )
        )

        lineItems.forEach { line ->
            if (line.productId.isNotBlank()) {
                val prod = dao.getProductById(line.productId)
                if (prod != null) {
                    val delta = if (invoice.parsedType == InvoiceType.SALE) -line.qty else line.qty
                    dao.updateProductStock(prod.id, prod.stockQty + delta)
                }
            }
        }

        if (invoice.totalAmount > 0.0) {
            val (debitAcct, creditAcct) = if (invoice.parsedType == InvoiceType.SALE) {
                val cashOrAr = when {
                    invoice.parsedPayment == PaymentMethod.BANK && status == InvoiceStatus.PAID -> "البنك"
                    status == InvoiceStatus.PAID -> "الصندوق"
                    else -> "العملاء (${invoice.partyName.take(30)})"
                }
                cashOrAr to "إيرادات المبيعات"
            } else {
                val cashOrAp = when {
                    invoice.parsedPayment == PaymentMethod.BANK && status == InvoiceStatus.PAID -> "البنك"
                    status == InvoiceStatus.PAID -> "الصندوق"
                    else -> "الموردون (${invoice.partyName.take(30)})"
                }
                "المشتريات والمخزون" to cashOrAp
            }
            dao.upsertJournalEntry(
                JournalEntryEntity(
                    id = "je_${shortId()}",
                    entryNumber = "JE-${invoice.invoiceNumber}",
                    description = "${invoice.parsedType.arabicLabel} - ${invoice.partyName}".take(200),
                    debitAccount = debitAcct,
                    creditAccount = creditAcct,
                    amount = invoice.totalAmount,
                    reference = invoice.invoiceNumber,
                    dateMillis = invoice.dateMillis,
                    sampleData = invoice.sampleData
                )
            )
        }
    }

    suspend fun recordInvoicePayment(invoice: Invoice, addedAmount: Double): Result<Unit> = runSafe {
        val newPaid = (invoice.paidAmount + addedAmount).coerceIn(0.0, invoice.totalAmount)
        val newStatus = when {
            newPaid >= invoice.totalAmount - 0.01 -> InvoiceStatus.PAID
            newPaid > 0.0 -> InvoiceStatus.PARTIAL
            else -> InvoiceStatus.UNPAID
        }
        dao.updateInvoicePayment(invoice.id, newPaid, newStatus.name)
    }

    suspend fun saveTransaction(tx: CashTransaction): Result<Unit> = runSafe {
        require(tx.title.isNotBlank()) { "يرجى إدخال البيان" }
        require(tx.amount > 0.0) { "يرجى إدخال مبلغ صحيح أكبر من صفر" }
        val isNew = tx.id.isBlank()
        val id = if (isNew) "tx_${shortId()}" else tx.id
        val payMethod = if (tx.parsedPayment == PaymentMethod.BANK) "BANK" else "CASH"
        dao.upsertTransaction(
            TransactionEntity(
                id = id,
                txType = tx.parsedType.name,
                category = tx.category.trim().take(80).ifEmpty { "عام" },
                title = tx.title.trim().take(120),
                amount = tx.amount,
                paymentMethod = payMethod,
                reference = tx.reference.trim().take(80),
                notes = tx.notes.trim().take(500),
                dateMillis = tx.dateMillis,
                sampleData = tx.sampleData
            )
        )
        if (isNew) {
            val acctCash = if (payMethod == "BANK") "البنك" else "الصندوق"
            val (debit, credit) = if (tx.parsedType == TransactionType.EXPENSE) {
                "مصروفات - ${tx.category.take(40)}" to acctCash
            } else {
                acctCash to "إيرادات - ${tx.category.take(40)}"
            }
            dao.upsertJournalEntry(
                JournalEntryEntity(
                    id = "je_${shortId()}",
                    entryNumber = "JE-TX-${id.takeLast(4).uppercase()}",
                    description = "${tx.parsedType.arabicLabel}: ${tx.title}".take(200),
                    debitAccount = debit,
                    creditAccount = credit,
                    amount = tx.amount,
                    reference = tx.reference.trim(),
                    dateMillis = tx.dateMillis,
                    sampleData = tx.sampleData
                )
            )
        }
    }

    suspend fun createVoucher(voucher: Voucher): Result<Unit> = runSafe {
        require(voucher.partyName.isNotBlank()) { "يرجى إدخال اسم الجهة" }
        require(voucher.amount > 0.0) { "يرجى إدخال مبلغ صحيح" }
        val id = "vc_${shortId()}"
        val payMethod = if (voucher.parsedPayment == PaymentMethod.BANK) "BANK" else "CASH"
        dao.upsertVoucher(
            VoucherEntity(
                id = id,
                voucherNumber = voucher.voucherNumber.trim().take(60),
                voucherType = voucher.parsedType.name,
                partyType = voucher.parsedPartyType.name,
                partyId = voucher.partyId.trim(),
                partyName = voucher.partyName.trim().take(120),
                amount = voucher.amount,
                paymentMethod = payMethod,
                notes = voucher.notes.trim().take(500),
                dateMillis = voucher.dateMillis,
                sampleData = voucher.sampleData
            )
        )
        val cashAcct = if (payMethod == "BANK") "البنك" else "الصندوق"
        val (debit, credit) = if (voucher.parsedType == VoucherType.RECEIPT) {
            cashAcct to "${voucher.parsedPartyType.arabicLabel} (${voucher.partyName.take(35)})"
        } else {
            "${voucher.parsedPartyType.arabicLabel} (${voucher.partyName.take(35)})" to cashAcct
        }
        dao.upsertJournalEntry(
            JournalEntryEntity(
                id = "je_${shortId()}",
                entryNumber = "JE-${voucher.voucherNumber}",
                description = "${voucher.parsedType.arabicLabel} - ${voucher.partyName}".take(200),
                debitAccount = debit,
                creditAccount = credit,
                amount = voucher.amount,
                reference = voucher.voucherNumber,
                dateMillis = voucher.dateMillis,
                sampleData = voucher.sampleData
            )
        )
    }

    suspend fun saveJournalEntry(entry: JournalEntry): Result<Unit> = runSafe {
        require(entry.description.isNotBlank()) { "يرجى إدخال شرح القيد" }
        require(entry.debitAccount.isNotBlank() && entry.creditAccount.isNotBlank()) { "يرجى تحديد الحساب المدين والدائن" }
        require(entry.amount > 0.0) { "يرجى إدخال مبلغ صحيح" }
        val id = entry.id.ifBlank { "je_${shortId()}" }
        dao.upsertJournalEntry(
            JournalEntryEntity(
                id = id,
                entryNumber = entry.entryNumber.trim().take(60),
                description = entry.description.trim().take(200),
                debitAccount = entry.debitAccount.trim().take(100),
                creditAccount = entry.creditAccount.trim().take(100),
                amount = entry.amount,
                reference = entry.reference.trim().take(80),
                dateMillis = entry.dateMillis,
                sampleData = entry.sampleData
            )
        )
    }

    suspend fun deleteDocument(collection: String, docId: String): Result<Unit> = runSafe {
        when (collection) {
            "customers", "suppliers" -> dao.deleteParty(docId)
            "products" -> dao.deleteProduct(docId)
            "invoices" -> dao.deleteInvoice(docId)
            "transactions" -> dao.deleteTransaction(docId)
            "vouchers" -> dao.deleteVoucher(docId)
            "journalEntries" -> dao.deleteJournalEntry(docId)
            "staff" -> dao.deleteStaff(docId)
        }
    }

    suspend fun seedSampleData(): Result<Unit> = runSafe {
        val now = System.currentTimeMillis()
        val day = 86_400_000L

        dao.upsertParty(PartyEntity("cu_sample_1", true, "مؤسسة الأفق التجارية", "0501234567", "", "الرياض - طريق الملك فهد", 1500.0, "بيانات تجريبية", true))
        dao.upsertParty(PartyEntity("cu_sample_2", true, "شركة الريادة للحلول", "0559876543", "", "الرياض", 0.0, "بيانات تجريبية", true))
        dao.upsertParty(PartyEntity("cu_sample_3", true, "متجر الندى للإلكترونيات", "0543219876", "", "الدمام", 800.0, "بيانات تجريبية", true))

        dao.upsertParty(PartyEntity("su_sample_1", false, "شركة الإمداد الذهبي", "0531122334", "", "جدة - حي الصناعية", 2200.0, "بيانات تجريبية", true))
        dao.upsertParty(PartyEntity("su_sample_2", false, "موردو الخليج للتوريدات", "0564455667", "", "جدة", 0.0, "بيانات تجريبية", true))

        dao.upsertProduct(ProductEntity("pr_sample_1", "حاسوب محمول احترافي", "SKU-101", "تقنية ومكاتب", "جهاز", 2400.0, 3150.0, 12.0, 4.0, true))
        dao.upsertProduct(ProductEntity("pr_sample_2", "طابعة ليزرية ملونة", "SKU-102", "تقنية ومكاتب", "جهاز", 680.0, 950.0, 3.0, 5.0, true))
        dao.upsertProduct(ProductEntity("pr_sample_3", "شاشة عرض 27 بوصة", "SKU-103", "تقنية ومكاتب", "جهاز", 520.0, 740.0, 18.0, 4.0, true))
        dao.upsertProduct(ProductEntity("pr_sample_4", "جهاز نقاط بيع ذكي", "SKU-104", "تقنية ومكاتب", "جهاز", 890.0, 1290.0, 7.0, 3.0, true))

        dao.upsertInvoice(
            InvoiceEntity(
                "inv_sample_1", "SAL-1001", "SALE", "cu_sample_1", "مؤسسة الأفق التجارية",
                "CASH", "PAID", 6300.0, 300.0, 900.0, 6900.0, 6900.0,
                encodeLineItems(listOf(InvoiceLineItem("pr_sample_1", "حاسوب محمول احترافي", 2.0, 3150.0, 6300.0))),
                "فاتورة مبيعات نقدية تجريبية", now - 4 * day, true
            )
        )
        dao.upsertInvoice(
            InvoiceEntity(
                "inv_sample_2", "SAL-1002", "SALE", "cu_sample_2", "شركة الريادة للحلول",
                "CREDIT", "PARTIAL", 4060.0, 0.0, 609.0, 4669.0, 2000.0,
                encodeLineItems(
                    listOf(
                        InvoiceLineItem("pr_sample_3", "شاشة عرض 27 بوصة", 2.0, 740.0, 1480.0),
                        InvoiceLineItem("pr_sample_4", "جهاز نقاط بيع ذكي", 2.0, 1290.0, 2580.0)
                    )
                ),
                "دفعة أولى والباقي آجل", now - 2 * day, true
            )
        )
        dao.upsertInvoice(
            InvoiceEntity(
                "inv_sample_3", "PUR-2001", "PURCHASE", "su_sample_1", "شركة الإمداد الذهبي",
                "BANK", "PAID", 3400.0, 0.0, 510.0, 3910.0, 3910.0,
                encodeLineItems(listOf(InvoiceLineItem("pr_sample_2", "طابعة ليزرية ملونة", 5.0, 680.0, 3400.0))),
                "توريد طابعات للمخزن", now - 5 * day, true
            )
        )

        dao.upsertTransaction(TransactionEntity("tx_sample_1", "EXPENSE", "إيجار ومرافق", "إيجار المكتب الشهري", 2500.0, "CASH", "EXP-01", "بيانات تجريبية", now - 3 * day, true))
        dao.upsertTransaction(TransactionEntity("tx_sample_2", "REVENUE", "خدمات صيانة", "إيراد عقود صيانة ودعم فني", 1850.0, "BANK", "REV-01", "بيانات تجريبية", now - day, true))

        dao.upsertVoucher(VoucherEntity("vc_sample_1", "REC-3001", "RECEIPT", "CUSTOMER", "cu_sample_1", "مؤسسة الأفق التجارية", 1500.0, "CASH", "سداد رصيد افتتاحي", now - 2 * day, true))
        dao.upsertVoucher(VoucherEntity("vc_sample_2", "PAY-4001", "PAYMENT", "SUPPLIER", "su_sample_1", "شركة الإمداد الذهبي", 1000.0, "CASH", "دفعة على الحساب", now - day, true))

        dao.upsertJournalEntry(JournalEntryEntity("je_sample_1", "JE-1001", "إثبات مبيعات فاتورة SAL-1001", "الصندوق", "إيرادات المبيعات", 6900.0, "SAL-1001", now - 4 * day, true))
        dao.upsertJournalEntry(JournalEntryEntity("je_sample_2", "JE-1002", "إثبات مصروف إيجار المكتب", "مصروفات - إيجار ومرافق", "الصندوق", 2500.0, "EXP-01", now - 3 * day, true))

        dao.upsertStaff(StaffEntity("st_sample_1", "أحمد المحاسب", "محاسب", UserRole.ACCOUNTANT.name, true, sha256Hex("123")))
    }

    suspend fun deleteAllSampleData(): Result<Unit> = runSafe {
        dao.deleteSampleParties()
        dao.deleteSampleProducts()
        dao.deleteSampleInvoices()
        dao.deleteSampleTransactions()
        dao.deleteSampleVouchers()
        dao.deleteSampleJournalEntries()
    }

    private suspend fun runSafe(block: suspend () -> Unit): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun shortId(): String = UUID.randomUUID().toString().replace("-", "").take(10)
}
