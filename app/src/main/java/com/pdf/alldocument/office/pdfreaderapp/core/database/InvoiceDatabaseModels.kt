package com.pdf.alldocument.office.pdfreaderapp.core.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "businesses")
data class BusinessEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String = "My Business",
    val email: String = "",
    val phone: String = "",
    val address: String = "",
    val website: String = "",
    val taxName: String = "",
    val taxId: String = "",
    val licenseNumber: String = "",
    val logoPath: String? = null,
    val signaturePath: String? = null,
    val defaultCurrencyCode: String = "USD",
    val defaultCurrencySymbol: String = "$",
    val defaultTemplateId: Int = 10001,
    val defaultTerms: String = "Thank you for your business!",
    val paymentInstructions: String = "",
    val isDefault: Boolean = true
)

@Serializable
@Entity(tableName = "clients")
data class ClientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val email: String = "",
    val phone: String = "",
    val address: String = "",
    val shippingAddress: String = "",
    val taxName: String = "",
    val taxId: String = "",
    val licenseNumber: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "items")
data class ItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val unitPrice: Double = 0.0,
    val defaultTaxRate: Double = 0.0,
    val unit: String = "pcs",
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "invoice_documents")
data class InvoiceDocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String = "INVOICE",
    val documentNumber: String,
    val documentTitle: String = "",
    val issueDateMillis: Long = System.currentTimeMillis(),
    val dueDateMillis: Long = System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000,
    val status: String = "UNPAID",
    val businessId: Long = 1,
    val businessName: String = "",
    val businessEmail: String = "",
    val businessPhone: String = "",
    val businessAddress: String = "",
    val businessWebsite: String = "",
    val businessTaxName: String = "",
    val businessTaxNumber: String = "",
    val businessLicenseNumber: String = "",
    val businessLogoPath: String? = null,
    val clientId: Long = 0,
    val clientName: String = "",
    val clientEmail: String = "",
    val clientPhone: String = "",
    val clientAddress: String = "",
    val clientShippingAddress: String = "",
    val clientTaxName: String = "",
    val clientTaxNumber: String = "",
    val clientLicenseNumber: String = "",
    val currencyCode: String = "USD",
    val currencySymbol: String = "$",
    val lineItemsJson: String = "[]",
    val paymentsJson: String = "[]",
    val discountType: String = "PERCENT",
    val discountValue: Double = 0.0,
    val globalTaxRate: Double = 0.0,
    val taxLabel: String = "Tax",
    val shippingAmount: Double = 0.0,
    val subtotal: Double = 0.0,
    val discountAmount: Double = 0.0,
    val taxAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val balanceDue: Double = 0.0,
    val templateId: Int = 10001,
    val customThemeColor: String? = null,
    val showPaidStamp: Boolean = false,
    val showWatermark: Boolean = false,
    val signaturePath: String? = null,
    val paymentMethod: String = "",
    val attachmentsJson: String = "[]",
    val poNumber: String = "",
    val notes: String = "",
    val terms: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface BusinessDao {
    @Query("SELECT * FROM businesses ORDER BY isDefault DESC, id ASC")
    fun observeAll(): Flow<List<BusinessEntity>>

    @Query("SELECT * FROM businesses ORDER BY isDefault DESC, id ASC LIMIT 1")
    fun observeDefault(): Flow<BusinessEntity?>

    @Query("SELECT * FROM businesses ORDER BY isDefault DESC, id ASC LIMIT 1")
    suspend fun getDefaultOnce(): BusinessEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(business: BusinessEntity): Long

    @Delete
    suspend fun delete(business: BusinessEntity)
}

@Dao
interface ClientDao {
    @Query("SELECT * FROM clients ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<ClientEntity>>

    @Query("SELECT * FROM clients WHERE id = :id")
    suspend fun getById(id: Long): ClientEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(client: ClientEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(clients: List<ClientEntity>)

    @Delete
    suspend fun delete(client: ClientEntity)
}

@Dao
interface ItemDao {
    @Query("SELECT * FROM items ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<ItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ItemEntity>)

    @Delete
    suspend fun delete(item: ItemEntity)
}

@Dao
interface InvoiceDocumentDao {
    @Query("SELECT * FROM invoice_documents ORDER BY issueDateMillis DESC, id DESC")
    fun observeAll(): Flow<List<InvoiceDocumentEntity>>

    @Query("SELECT * FROM invoice_documents WHERE type = :type ORDER BY issueDateMillis DESC, id DESC")
    fun observeByType(type: String): Flow<List<InvoiceDocumentEntity>>

    @Query("SELECT * FROM invoice_documents WHERE id = :id")
    fun observeById(id: Long): Flow<InvoiceDocumentEntity?>

    @Query("SELECT * FROM invoice_documents WHERE id = :id")
    suspend fun getById(id: Long): InvoiceDocumentEntity?

    @Query("SELECT COUNT(*) FROM invoice_documents WHERE type = :type")
    suspend fun countByType(type: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(document: InvoiceDocumentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(documents: List<InvoiceDocumentEntity>)

    @Update
    suspend fun update(document: InvoiceDocumentEntity)

    @Delete
    suspend fun delete(document: InvoiceDocumentEntity)

    @Query("DELETE FROM invoice_documents WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)
}
