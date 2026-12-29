package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.CashTransaction
import com.example.data.Invoice
import com.example.data.InvoiceLineItem
import com.example.data.JournalEntry
import com.example.data.Party
import com.example.data.Product
import com.example.data.StaffMember
import com.example.data.Voucher
import com.example.data.WorkspaceSettings
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: String = "profile",
    val companyName: String,
    val currency: String,
    val taxRate: Double,
    val adminUsername: String,
    val adminPasswordHash: String,
    val requireAppPin: Boolean,
    val phone: String,
    val address: String
) {
    fun toDomain() = WorkspaceSettings(
        id = id, companyName = companyName, currency = currency, taxRate = taxRate,
        adminUsername = adminUsername, adminPasswordHash = adminPasswordHash,
        requireAppPin = requireAppPin, phone = phone, address = address
    )
}

@Entity(tableName = "staff")
data class StaffEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val username: String,
    val role: String,
    val active: Boolean,
    val passwordHash: String
) {
    fun toDomain() = StaffMember(id, displayName, username, role, active, passwordHash)
}

@Entity(tableName = "parties")
data class PartyEntity(
    @PrimaryKey val id: String,
    val isCustomer: Boolean,
    val name: String,
    val phone: String,
    val email: String,
    val address: String,
    val openingBalance: Double,
    val notes: String,
    val sampleData: Boolean
) {
    fun toDomain() = Party(id, name, phone, email, address, openingBalance, notes, sampleData)
}

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val sku: String,
    val category: String,
    val unit: String,
    val buyPrice: Double,
    val sellPrice: Double,
    val stockQty: Double,
    val minStock: Double,
    val sampleData: Boolean
) {
    fun toDomain() = Product(id, name, sku, category, unit, buyPrice, sellPrice, stockQty, minStock, sampleData)
}

@Entity(tableName = "invoices")
data class InvoiceEntity(
    @PrimaryKey val id: String,
    val invoiceNumber: String,
    val invoiceType: String,
    val partyId: String,
    val partyName: String,
    val paymentMethod: String,
    val status: String,
    val subtotal: Double,
    val discount: Double,
    val taxAmount: Double,
    val totalAmount: Double,
    val paidAmount: Double,
    val itemsJson: String,
    val notes: String,
    val dateMillis: Long,
    val sampleData: Boolean
) {
    fun toDomain() = Invoice(
        id = id, invoiceNumber = invoiceNumber, invoiceType = invoiceType,
        partyId = partyId, partyName = partyName, paymentMethod = paymentMethod,
        status = status, subtotal = subtotal, discount = discount, taxAmount = taxAmount,
        totalAmount = totalAmount, paidAmount = paidAmount,
        lineItems = decodeLineItems(itemsJson), notes = notes, dateMillis = dateMillis,
        sampleData = sampleData
    )
}

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val txType: String,
    val category: String,
    val title: String,
    val amount: Double,
    val paymentMethod: String,
    val reference: String,
    val notes: String,
    val dateMillis: Long,
    val sampleData: Boolean
) {
    fun toDomain() = CashTransaction(
        id, txType, category, title, amount, paymentMethod, reference, notes, dateMillis, sampleData
    )
}

@Entity(tableName = "vouchers")
data class VoucherEntity(
    @PrimaryKey val id: String,
    val voucherNumber: String,
    val voucherType: String,
    val partyType: String,
    val partyId: String,
    val partyName: String,
    val amount: Double,
    val paymentMethod: String,
    val notes: String,
    val dateMillis: Long,
    val sampleData: Boolean
) {
    fun toDomain() = Voucher(
        id, voucherNumber, voucherType, partyType, partyId, partyName, amount, paymentMethod, notes, dateMillis, sampleData
    )
}

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey val id: String,
    val entryNumber: String,
    val description: String,
    val debitAccount: String,
    val creditAccount: String,
    val amount: Double,
    val reference: String,
    val dateMillis: Long,
    val sampleData: Boolean
) {
    fun toDomain() = JournalEntry(
        id, entryNumber, description, debitAccount, creditAccount, amount, reference, dateMillis, sampleData
    )
}

fun encodeLineItems(items: List<InvoiceLineItem>): String {
    val arr = JSONArray()
    items.forEach { item ->
        arr.put(
            JSONObject().apply {
                put("productId", item.productId)
                put("productName", item.productName)
                put("qty", item.qty)
                put("unitPrice", item.unitPrice)
                put("total", item.total)
            }
        )
    }
    return arr.toString()
}

fun decodeLineItems(json: String): List<InvoiceLineItem> = try {
    val arr = JSONArray(json)
    buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            add(
                InvoiceLineItem(
                    productId = obj.optString("productId", ""),
                    productName = obj.optString("productName", ""),
                    qty = obj.optDouble("qty", 0.0),
                    unitPrice = obj.optDouble("unitPrice", 0.0),
                    total = obj.optDouble("total", 0.0)
                )
            )
        }
    }
} catch (_: Exception) {
    emptyList()
}

@Dao
interface AccountingDao {
    @Query("SELECT * FROM settings WHERE id = 'profile' LIMIT 1")
    fun observeSettings(): Flow<SettingsEntity?>

    @Query("SELECT * FROM settings WHERE id = 'profile' LIMIT 1")
    suspend fun getSettings(): SettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: SettingsEntity)

    @Query("SELECT * FROM staff")
    fun observeStaff(): Flow<List<StaffEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStaff(member: StaffEntity)

    @Query("DELETE FROM staff WHERE id = :id")
    suspend fun deleteStaff(id: String)

    @Query("SELECT * FROM parties WHERE isCustomer = :isCustomer")
    fun observeParties(isCustomer: Boolean): Flow<List<PartyEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertParty(party: PartyEntity)

    @Query("DELETE FROM parties WHERE id = :id")
    suspend fun deleteParty(id: String)

    @Query("DELETE FROM parties WHERE sampleData = 1")
    suspend fun deleteSampleParties()

    @Query("SELECT * FROM products")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProduct(product: ProductEntity)

    @Query("UPDATE products SET stockQty = :newQty WHERE id = :id")
    suspend fun updateProductStock(id: String, newQty: Double)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteProduct(id: String)

    @Query("DELETE FROM products WHERE sampleData = 1")
    suspend fun deleteSampleProducts()

    @Query("SELECT * FROM invoices ORDER BY dateMillis DESC")
    fun observeInvoices(): Flow<List<InvoiceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInvoice(invoice: InvoiceEntity)

    @Query("UPDATE invoices SET paidAmount = :paidAmount, status = :status WHERE id = :id")
    suspend fun updateInvoicePayment(id: String, paidAmount: Double, status: String)

    @Query("DELETE FROM invoices WHERE id = :id")
    suspend fun deleteInvoice(id: String)

    @Query("DELETE FROM invoices WHERE sampleData = 1")
    suspend fun deleteSampleInvoices()

    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC")
    fun observeTransactions(): Flow<List<TransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(tx: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransaction(id: String)

    @Query("DELETE FROM transactions WHERE sampleData = 1")
    suspend fun deleteSampleTransactions()

    @Query("SELECT * FROM vouchers ORDER BY dateMillis DESC")
    fun observeVouchers(): Flow<List<VoucherEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVoucher(voucher: VoucherEntity)

    @Query("DELETE FROM vouchers WHERE id = :id")
    suspend fun deleteVoucher(id: String)

    @Query("DELETE FROM vouchers WHERE sampleData = 1")
    suspend fun deleteSampleVouchers()

    @Query("SELECT * FROM journal_entries ORDER BY dateMillis DESC")
    fun observeJournalEntries(): Flow<List<JournalEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJournalEntry(entry: JournalEntryEntity)

    @Query("DELETE FROM journal_entries WHERE id = :id")
    suspend fun deleteJournalEntry(id: String)

    @Query("DELETE FROM journal_entries WHERE sampleData = 1")
    suspend fun deleteSampleJournalEntries()
}

@Database(
    entities = [
        SettingsEntity::class,
        StaffEntity::class,
        PartyEntity::class,
        ProductEntity::class,
        InvoiceEntity::class,
        TransactionEntity::class,
        VoucherEntity::class,
        JournalEntryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SmartAccountantDatabase : RoomDatabase() {
    abstract fun accountingDao(): AccountingDao

    companion object {
        @Volatile
        private var INSTANCE: SmartAccountantDatabase? = null

        fun getInstance(context: Context): SmartAccountantDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SmartAccountantDatabase::class.java,
                    "smart_accountant.db"
                ).build().also { INSTANCE = it }
            }
    }
}
