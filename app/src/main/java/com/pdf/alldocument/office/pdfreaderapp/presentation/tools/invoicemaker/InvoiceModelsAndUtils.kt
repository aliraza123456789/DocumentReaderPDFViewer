package com.pdf.alldocument.office.pdfreaderapp.presentation.tools.invoicemaker

import android.content.Context
import com.pdf.alldocument.office.pdfreaderapp.core.database.BusinessDao
import com.pdf.alldocument.office.pdfreaderapp.core.database.BusinessEntity
import com.pdf.alldocument.office.pdfreaderapp.core.database.ClientDao
import com.pdf.alldocument.office.pdfreaderapp.core.database.ClientEntity
import com.pdf.alldocument.office.pdfreaderapp.core.database.InvoiceDocumentDao
import com.pdf.alldocument.office.pdfreaderapp.core.database.InvoiceDocumentEntity
import com.pdf.alldocument.office.pdfreaderapp.core.database.ItemDao
import com.pdf.alldocument.office.pdfreaderapp.core.database.ItemEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

enum class DocumentType(val label: String) {
    INVOICE("Invoice"),
    ESTIMATE("Estimate"),
    QUOTE("Quote")
}

enum class InvoiceStatus(val label: String) {
    UNPAID("Unpaid"),
    PARTIAL("Partial"),
    PAID("Paid"),
    OVERDUE("Overdue")
}

enum class DiscountType {
    PERCENT,
    FIXED
}

@Serializable
data class TemplateStyle(
    val id: Int,
    val vip: Boolean = false,
    val style: Int = 1,
    val themeColor: String = "#59C2BC",
    val textBlackColor: String = "#2C2D2F",
    val textWhiteColor: String = "#FFFFFF",
    val dividerColor: String = "#33000000",
    val backgroundRes: String? = null,
    val backAlign: Int = 0,
    val weightFive: Float = 2.77f,
    val weightFour: Float = 2.45f,
    val weightSix: Float = 2.56f,
    val top: TempTop = TempTop(),
    val item: TempItem = TempItem()
)

@Serializable
data class TempTop(
    val changeByTheme: Boolean = false,
    val textColor: String = "#2C2D2F",
    val titleTextColor: String = "#59C2BC",
    val titleThemeColor: Boolean = false,
    val logoTextColor: String = "#FFFFFF",
    val logoBgRes: String? = null,
    val headBgRes: String? = null,
    val head1Style: Int = 0
)

@Serializable
data class TempItem(
    val textColor: String = "#2C2D2F",
    val titleTextColor: String = "#FFFFFF",
    val chartBottomDivColor: String = "#33000000",
    val chartDivColor: String = "#DEF1F1",
    val chartHightLightColor: String = "#1A59C2BC",
    val chartNormalColor: String = "#00FFFFFF",
    val changeByTheme: Boolean = false,
    val chartHightLightByTheme: Boolean = false,
    val itemTextBold: Boolean = false,
    val itemTopOuterLine: Boolean = false,
    val itemListOuterLine: Boolean = false,
    val itemBottomBlock: Boolean = true,
    val itemBottomLine: Boolean = true,
    val itemBottomToDividerColor: Boolean = false
)

@Serializable
data class CurrencyInfo(
    val code: String = "USD",
    val symbol: String = "$",
    val name: String = "US Dollar"
)

@Serializable
data class InvoiceLineItem(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val quantity: Double = 1.0,
    val unit: String = "",
    val unitPrice: Double = 0.0,
    val taxRate: Double = 0.0,
    val discountPercent: Double = 0.0
)

@Serializable
data class PaymentRecord(
    val id: String = "",
    val amount: Double = 0.0,
    val dateMillis: Long = System.currentTimeMillis(),
    val method: String = "Cash",
    val note: String = ""
)

data class InvoiceTotals(
    val subtotal: Double = 0.0,
    val discountAmount: Double = 0.0,
    val taxAmount: Double = 0.0,
    val shippingAmount: Double = 0.0,
    val total: Double = 0.0,
    val paidAmount: Double = 0.0,
    val balanceDue: Double = 0.0
)

object InvoiceCalculator {

    fun calculate(
        items: List<InvoiceLineItem>,
        discountType: DiscountType,
        discountValue: Double,
        globalTaxRate: Double,
        payments: List<PaymentRecord>,
        shippingAmount: Double = 0.0
    ): InvoiceTotals {
        var subtotalBd = BigDecimal.ZERO
        var itemTaxBd = BigDecimal.ZERO

        for (item in items) {
            val qty = BigDecimal.valueOf(item.quantity)
            val price = BigDecimal.valueOf(item.unitPrice)
            val lineBase = qty.multiply(price)
            val lineDiscount = if (item.discountPercent > 0.0) {
                lineBase.multiply(BigDecimal.valueOf(item.discountPercent))
                    .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP)
            } else {
                BigDecimal.ZERO
            }
            val lineNet = (lineBase - lineDiscount).max(BigDecimal.ZERO)
            subtotalBd += lineNet

            if (item.taxRate > 0.0) {
                itemTaxBd += lineNet.multiply(BigDecimal.valueOf(item.taxRate))
                    .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP)
            }
        }

        val globalDiscountBd = when (discountType) {
            DiscountType.PERCENT -> subtotalBd.multiply(BigDecimal.valueOf(discountValue))
                .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP)
            DiscountType.FIXED -> BigDecimal.valueOf(discountValue)
        }.coerceIn(BigDecimal.ZERO, subtotalBd)

        val discountedSubtotal = (subtotalBd - globalDiscountBd).max(BigDecimal.ZERO)
        val globalTaxBd = if (globalTaxRate > 0.0) {
            discountedSubtotal.multiply(BigDecimal.valueOf(globalTaxRate))
                .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO
        }

        val totalTaxBd = itemTaxBd + globalTaxBd
        val shippingBd = BigDecimal.valueOf(shippingAmount.coerceAtLeast(0.0))
        val totalBd = (discountedSubtotal + totalTaxBd + shippingBd).setScale(2, RoundingMode.DOWN)
        val paidBd = payments.fold(BigDecimal.ZERO) { acc, p -> acc + BigDecimal.valueOf(p.amount) }.setScale(2, RoundingMode.DOWN)
        val balanceDueBd = totalBd.subtract(paidBd)

        return InvoiceTotals(
            subtotal = subtotalBd.setScale(2, RoundingMode.HALF_UP).toDouble(),
            discountAmount = globalDiscountBd.setScale(2, RoundingMode.HALF_UP).toDouble(),
            taxAmount = totalTaxBd.setScale(2, RoundingMode.HALF_UP).toDouble(),
            shippingAmount = shippingBd.setScale(2, RoundingMode.HALF_UP).toDouble(),
            total = totalBd.toDouble(),
            paidAmount = paidBd.toDouble(),
            balanceDue = balanceDueBd.toDouble()
        )
    }

    fun resolveStatus(
        totals: InvoiceTotals,
        dueDateMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): InvoiceStatus {
        return when {
            totals.total > 0.0 && totals.balanceDue <= 0.01 -> InvoiceStatus.PAID
            totals.paidAmount > 0.0 && totals.balanceDue > 0.01 -> InvoiceStatus.PARTIAL
            dueDateMillis < nowMillis && totals.balanceDue > 0.01 -> InvoiceStatus.OVERDUE
            else -> InvoiceStatus.UNPAID
        }
    }

    fun formatMoney(amount: Double, symbol: String): String {
        val formatter = NumberFormat.getNumberInstance(Locale.getDefault()).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        return "$symbol${formatter.format(amount)}"
    }

    fun formatDate(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return sdf.format(Date(millis))
    }
}

object InputValidators {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val PHONE_CHAR_REGEX = Regex("[0-9()+\\- ]")

    fun isValidEmailOrEmpty(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.isEmpty() || EMAIL_REGEX.matches(trimmed)
    }

    fun filterPhone(input: String): String {
        val sb = StringBuilder()
        for (ch in input) {
            if (PHONE_CHAR_REGEX.matches(ch.toString())) {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun filterDecimal(input: String, maxDecimals: Int = 2): String {
        val sb = StringBuilder()
        var hasDot = false
        var decimals = 0
        for (ch in input) {
            when {
                ch.isDigit() -> {
                    if (!hasDot || decimals < maxDecimals) {
                        sb.append(ch)
                        if (hasDot) decimals++
                    }
                }
                ch == '.' && !hasDot -> {
                    if (sb.isEmpty()) sb.append('0')
                    sb.append('.')
                    hasDot = true
                }
            }
        }
        return sb.toString()
    }
}

@Singleton
class BusinessRepository @Inject constructor(private val dao: BusinessDao) {
    fun observeAll(): Flow<List<BusinessEntity>> = dao.observeAll()
    fun observeDefault(): Flow<BusinessEntity?> = dao.observeDefault()

    suspend fun ensureDefaultExists(): BusinessEntity {
        return dao.getDefaultOnce() ?: BusinessEntity().let { initial ->
            val id = dao.upsert(initial)
            initial.copy(id = id)
        }
    }

    suspend fun save(business: BusinessEntity): Long = dao.upsert(business)
    suspend fun delete(business: BusinessEntity) = dao.delete(business)
}

@Singleton
class ClientRepository @Inject constructor(private val dao: ClientDao) {
    fun observeAll(): Flow<List<ClientEntity>> = dao.observeAll()
    suspend fun getById(id: Long): ClientEntity? = dao.getById(id)
    suspend fun save(client: ClientEntity): Long = dao.upsert(client)
    suspend fun delete(client: ClientEntity) = dao.delete(client)
}

@Singleton
class ItemRepository @Inject constructor(private val dao: ItemDao) {
    fun observeAll(): Flow<List<ItemEntity>> = dao.observeAll()
    suspend fun save(item: ItemEntity): Long = dao.upsert(item)
    suspend fun delete(item: ItemEntity) = dao.delete(item)
}

@Singleton
class InvoiceDocumentRepository @Inject constructor(private val dao: InvoiceDocumentDao) {
    fun observeAll(): Flow<List<InvoiceDocumentEntity>> = dao.observeAll()
    fun observeByType(type: DocumentType): Flow<List<InvoiceDocumentEntity>> = dao.observeByType(type.name)
    fun observeById(id: Long): Flow<InvoiceDocumentEntity?> = dao.observeById(id)
    suspend fun getById(id: Long): InvoiceDocumentEntity? = dao.getById(id)

    suspend fun nextDocumentNumber(type: DocumentType): String {
        val prefix = when (type) {
            DocumentType.INVOICE -> "INV"
            DocumentType.ESTIMATE -> "EST"
            DocumentType.QUOTE -> "QUO"
        }
        val count = dao.countByType(type.name) + 1
        return "$prefix-${count.toString().padStart(4, '0')}"
    }

    suspend fun save(document: InvoiceDocumentEntity): Long = dao.upsert(document.copy(updatedAt = System.currentTimeMillis()))
    suspend fun delete(document: InvoiceDocumentEntity) = dao.delete(document)
    suspend fun deleteByIds(ids: List<Long>) = dao.deleteByIds(ids)

    suspend fun convertEstimateToInvoice(estimate: InvoiceDocumentEntity): Long {
        val nextNum = nextDocumentNumber(DocumentType.INVOICE)
        val invoice = estimate.copy(
            id = 0,
            type = DocumentType.INVOICE.name,
            documentNumber = nextNum,
            issueDateMillis = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        return dao.upsert(invoice)
    }
}

@Serializable
private data class RawCurrencyJson(
    val country: String = "",
    @SerialName("currenyCode") val code: String = "USD",
    @SerialName("currenySymbol") val symbol: String = "$"
)

@Singleton
class TemplateRepository @Inject constructor(@ApplicationContext private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Volatile
    private var cachedTemplates: List<TemplateStyle>? = null

    @Volatile
    private var cachedCurrencies: List<CurrencyInfo>? = null

    suspend fun getAllTemplates(): List<TemplateStyle> = withContext(Dispatchers.IO) {
        cachedTemplates?.let { return@withContext it }
        val dirs = context.assets.list("template")?.sorted() ?: emptyList()
        val loaded = dirs.mapNotNull { dir ->
            runCatching {
                val raw = context.assets.open("template/$dir/data.json").bufferedReader().use { it.readText() }
                json.decodeFromString<TemplateStyle>(raw)
            }.getOrNull()
        }.sortedBy { it.id }
            .mapIndexed { idx, tpl -> tpl.copy(vip = idx >= 3 || tpl.vip) }
        cachedTemplates = loaded
        loaded
    }

    suspend fun getTemplateById(id: Int): TemplateStyle {
        val all = getAllTemplates()
        return all.firstOrNull { it.id == id } ?: all.firstOrNull() ?: TemplateStyle(id = 10001)
    }

    suspend fun getAllCurrencies(): List<CurrencyInfo> = withContext(Dispatchers.IO) {
        cachedCurrencies?.let { return@withContext it }
        val list = runCatching {
            val raw = context.assets.open("currency.json").bufferedReader().use { it.readText() }
            json.decodeFromString<List<RawCurrencyJson>>(raw)
                .map { CurrencyInfo(code = it.code, symbol = it.symbol, name = it.country) }
                .distinctBy { it.code }
                .sortedBy { it.code }
        }.getOrElse {
            listOf(
                CurrencyInfo("USD", "$", "United States"),
                CurrencyInfo("EUR", "€", "Eurozone"),
                CurrencyInfo("GBP", "£", "United Kingdom"),
                CurrencyInfo("PKR", "Rs", "Pakistan"),
                CurrencyInfo("INR", "₹", "India")
            )
        }
        cachedCurrencies = list
        list
    }
}

@Serializable
data class BackupPayload(
    val businesses: List<BusinessEntity> = emptyList(),
    val clients: List<ClientEntity> = emptyList(),
    val items: List<ItemEntity> = emptyList(),
    val documents: List<InvoiceDocumentEntity> = emptyList()
)

@Singleton
class BackupRepository @Inject constructor(
    private val businessDao: BusinessDao,
    private val clientDao: ClientDao,
    private val itemDao: ItemDao,
    private val documentDao: InvoiceDocumentDao
) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    suspend fun exportJson(): String = withContext(Dispatchers.IO) {
        val payload = BackupPayload(
            businesses = businessDao.observeAll().first(),
            clients = clientDao.observeAll().first(),
            items = itemDao.observeAll().first(),
            documents = documentDao.observeAll().first()
        )
        json.encodeToString(payload)
    }

    suspend fun importJson(rawJson: String) = withContext(Dispatchers.IO) {
        val payload = json.decodeFromString<BackupPayload>(rawJson)
        payload.businesses.forEach { businessDao.upsert(it) }
        if (payload.clients.isNotEmpty()) clientDao.upsertAll(payload.clients)
        if (payload.items.isNotEmpty()) itemDao.upsertAll(payload.items)
        if (payload.documents.isNotEmpty()) documentDao.upsertAll(payload.documents)
    }
}

val BrandPrimary = androidx.compose.ui.graphics.Color(0xFF2962FF)
val BrandPrimary12 = androidx.compose.ui.graphics.Color(0x1F2962FF)
val BrandPrimary30 = androidx.compose.ui.graphics.Color(0x4D2962FF)
val PageBg = androidx.compose.ui.graphics.Color(0xFFF1F5FA)
val CardBg = androidx.compose.ui.graphics.Color(0xFFFFFFFF)
val OverviewCardBg = androidx.compose.ui.graphics.Color(0xFFE4EDFF)
val SelectedStrongBg = androidx.compose.ui.graphics.Color(0xFFBED8FF)
val TextPrimary = androidx.compose.ui.graphics.Color(0xFF090E36)
val TextSecondary = androidx.compose.ui.graphics.Color(0x7A090E36)
val TextTertiary = androidx.compose.ui.graphics.Color(0xA3090E36)
val Border10 = androidx.compose.ui.graphics.Color(0x1A090E36)
val UnpaidBg = androidx.compose.ui.graphics.Color(0xFFE8EEFF)
val UnpaidBorder = androidx.compose.ui.graphics.Color(0xFF8CB1E7)
val UnpaidText = androidx.compose.ui.graphics.Color(0xFF2C6BC9)
val PaidBg = androidx.compose.ui.graphics.Color(0xFFEDFFF1)
val PaidBorder = androidx.compose.ui.graphics.Color(0xFFA2CAAB)
val PaidText = androidx.compose.ui.graphics.Color(0xFF49613E)
val PartialBg = androidx.compose.ui.graphics.Color(0xFFFFF5EB)
val PartialBorder = androidx.compose.ui.graphics.Color(0xFFEFC697)
val PartialText = androidx.compose.ui.graphics.Color(0xFF7D592F)
val OverdueBg = androidx.compose.ui.graphics.Color(0x1FFF6174)
val OverdueBorder = androidx.compose.ui.graphics.Color(0x3DFF6174)
val OverdueText = androidx.compose.ui.graphics.Color(0xFFFF6174)
