package com.pdf.alldocument.office.pdfreaderapp.presentation.tools.invoicemaker

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pdf.alldocument.office.pdfreaderapp.core.database.BusinessEntity
import com.pdf.alldocument.office.pdfreaderapp.core.database.ClientEntity
import com.pdf.alldocument.office.pdfreaderapp.core.database.InvoiceDocumentEntity
import com.pdf.alldocument.office.pdfreaderapp.core.database.ItemEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.util.UUID

data class InvoiceHomeUiState(
    val selectedType: DocumentType = DocumentType.INVOICE,
    val selectedStatus: InvoiceStatus? = null,
    val searchQuery: String = "",
    val documents: List<InvoiceDocumentEntity> = emptyList(),
    val totalCountForType: Int = 0,
    val templates: List<TemplateStyle> = emptyList(),
    val totalPaid: Double = 0.0,
    val totalDue: Double = 0.0,
    val currencySymbol: String = "$"
)

@HiltViewModel
class InvoiceHomeViewModel @Inject constructor(
    private val documentRepository: InvoiceDocumentRepository,
    private val businessRepository: BusinessRepository,
    private val templateRepository: TemplateRepository,
    private val clientRepository: ClientRepository
) : ViewModel() {
    private val selectedType = MutableStateFlow(DocumentType.INVOICE)
    private val selectedStatus = MutableStateFlow<InvoiceStatus?>(null)
    private val searchQuery = MutableStateFlow("")
    private val templatesFlow = MutableStateFlow<List<TemplateStyle>>(emptyList())

    init {
        viewModelScope.launch {
            templatesFlow.value = templateRepository.getAllTemplates()
        }
    }

    val uiState: StateFlow<InvoiceHomeUiState> = combine(
        documentRepository.observeAll(),
        businessRepository.observeDefault(),
        selectedType,
        selectedStatus,
        searchQuery
    ) { docs, business, type, status, query ->
        val byType = docs.filter { it.type == type.name }
        val filtered = byType.filter { doc ->
            val matchesStatus = status == null || doc.status == status.name
            val matchesQuery = query.isBlank() ||
                doc.documentNumber.contains(query, ignoreCase = true) ||
                doc.clientName.contains(query, ignoreCase = true)
            matchesStatus && matchesQuery
        }
        InvoiceHomeUiState(
            selectedType = type,
            selectedStatus = status,
            searchQuery = query,
            documents = filtered,
            totalCountForType = byType.size,
            templates = templatesFlow.value,
            totalPaid = byType.sumOf { it.paidAmount },
            totalDue = byType.sumOf { it.balanceDue },
            currencySymbol = business?.defaultCurrencySymbol ?: "$"
        )
    }.combine(templatesFlow) { state, templates ->
        state.copy(templates = templates)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), InvoiceHomeUiState())

    fun selectType(type: DocumentType) { selectedType.value = type }
    fun selectStatus(status: InvoiceStatus?) { selectedStatus.value = status }
    fun updateSearch(query: String) { searchQuery.value = query }

    fun deleteDocument(doc: InvoiceDocumentEntity) {
        viewModelScope.launch { documentRepository.delete(doc) }
    }

    fun convertEstimateToInvoice(doc: InvoiceDocumentEntity, onConverted: (Long) -> Unit) {
        viewModelScope.launch {
            val newId = documentRepository.convertEstimateToInvoice(doc)
            onConverted(newId)
        }
    }
}

data class DocumentEditorUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val documentId: Long = 0,
    val type: DocumentType = DocumentType.INVOICE,
    val documentNumber: String = "INV-0001",
    val documentTitle: String = "",
    val poNumber: String = "",
    val issueDateMillis: Long = System.currentTimeMillis(),
    val dueDateMillis: Long = System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000,
    val businessName: String = "My Business",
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
    val lineItems: List<InvoiceLineItem> = emptyList(),
    val payments: List<PaymentRecord> = emptyList(),
    val discountType: DiscountType = DiscountType.PERCENT,
    val discountValue: Double = 0.0,
    val globalTaxRate: Double = 0.0,
    val taxLabel: String = "Tax",
    val shippingAmount: Double = 0.0,
    val totals: InvoiceTotals = InvoiceTotals(),
    val status: InvoiceStatus = InvoiceStatus.UNPAID,
    val templateId: Int = 10001,
    val customThemeColor: String? = null,
    val showPaidStamp: Boolean = false,
    val signaturePath: String? = null,
    val paymentMethod: String = "",
    val attachments: List<String> = emptyList(),
    val notes: String = "",
    val terms: String = "",
    val savedClients: List<ClientEntity> = emptyList(),
    val savedItems: List<ItemEntity> = emptyList(),
    val currencies: List<CurrencyInfo> = emptyList()
)

@HiltViewModel
class DocumentEditorViewModel @Inject constructor(
    private val documentRepository: InvoiceDocumentRepository,
    private val businessRepository: BusinessRepository,
    private val templateRepository: TemplateRepository,
    private val clientRepository: ClientRepository,
    private val itemRepository: ItemRepository
) : ViewModel() {
    private val json = Json { ignoreUnknownKeys = true }
    private val _uiState = MutableStateFlow(DocumentEditorUiState())
    val uiState: StateFlow<DocumentEditorUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            launch {
                clientRepository.observeAll().collect { clients ->
                    _uiState.update { it.copy(savedClients = clients) }
                }
            }
            launch {
                itemRepository.observeAll().collect { items ->
                    _uiState.update { it.copy(savedItems = items) }
                }
            }
            launch {
                val list = templateRepository.getAllCurrencies()
                _uiState.update { it.copy(currencies = list) }
            }
        }
    }

    fun load(documentId: Long, type: DocumentType, initialTemplateId: Int = 10001) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val business = businessRepository.ensureDefaultExists()
            if (documentId > 0) {
                val doc = documentRepository.getById(documentId)
                if (doc != null) {
                    val items = runCatching { json.decodeFromString<List<InvoiceLineItem>>(doc.lineItemsJson) }.getOrDefault(emptyList())
                    val payments = runCatching { json.decodeFromString<List<PaymentRecord>>(doc.paymentsJson) }.getOrDefault(emptyList())
                    val attachments = runCatching { json.decodeFromString<List<String>>(doc.attachmentsJson) }.getOrDefault(emptyList())
                    val dType = runCatching { DiscountType.valueOf(doc.discountType) }.getOrDefault(DiscountType.PERCENT)
                    val totals = InvoiceCalculator.calculate(items, dType, doc.discountValue, doc.globalTaxRate, payments, doc.shippingAmount)
                    val docType = runCatching { DocumentType.valueOf(doc.type) }.getOrDefault(type)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            documentId = doc.id,
                            type = docType,
                            documentNumber = doc.documentNumber,
                            documentTitle = doc.documentTitle,
                            poNumber = doc.poNumber,
                            issueDateMillis = doc.issueDateMillis,
                            dueDateMillis = doc.dueDateMillis,
                            businessName = doc.businessName,
                            businessEmail = doc.businessEmail,
                            businessPhone = doc.businessPhone,
                            businessAddress = doc.businessAddress,
                            businessWebsite = doc.businessWebsite,
                            businessTaxName = doc.businessTaxName,
                            businessTaxNumber = doc.businessTaxNumber,
                            businessLicenseNumber = doc.businessLicenseNumber,
                            businessLogoPath = doc.businessLogoPath,
                            clientId = doc.clientId,
                            clientName = doc.clientName,
                            clientEmail = doc.clientEmail,
                            clientPhone = doc.clientPhone,
                            clientAddress = doc.clientAddress,
                            clientShippingAddress = doc.clientShippingAddress,
                            clientTaxName = doc.clientTaxName,
                            clientTaxNumber = doc.clientTaxNumber,
                            clientLicenseNumber = doc.clientLicenseNumber,
                            currencyCode = doc.currencyCode,
                            currencySymbol = doc.currencySymbol,
                            lineItems = items,
                            payments = payments,
                            discountType = dType,
                            discountValue = doc.discountValue,
                            globalTaxRate = doc.globalTaxRate,
                            taxLabel = doc.taxLabel,
                            shippingAmount = doc.shippingAmount,
                            totals = totals,
                            status = InvoiceCalculator.resolveStatus(totals, doc.dueDateMillis),
                            templateId = doc.templateId,
                            customThemeColor = doc.customThemeColor,
                            showPaidStamp = doc.showPaidStamp,
                            signaturePath = doc.signaturePath,
                            paymentMethod = doc.paymentMethod,
                            attachments = attachments,
                            notes = doc.notes,
                            terms = doc.terms
                        )
                    }
                    return@launch
                }
            }
            val nextNum = documentRepository.nextDocumentNumber(type)
            _uiState.update {
                DocumentEditorUiState(
                    isLoading = false,
                    documentId = 0,
                    type = type,
                    documentNumber = nextNum,
                    documentTitle = type.label.uppercase(),
                    businessName = business.name,
                    businessEmail = business.email,
                    businessPhone = business.phone,
                    businessAddress = business.address,
                    businessWebsite = business.website,
                    businessTaxName = business.taxName,
                    businessTaxNumber = business.taxId,
                    businessLicenseNumber = business.licenseNumber,
                    businessLogoPath = business.logoPath,
                    currencyCode = business.defaultCurrencyCode,
                    currencySymbol = business.defaultCurrencySymbol,
                    templateId = if (initialTemplateId > 0) initialTemplateId else business.defaultTemplateId,
                    terms = business.defaultTerms,
                    signaturePath = business.signaturePath,
                    savedClients = it.savedClients,
                    savedItems = it.savedItems,
                    currencies = it.currencies
                )
            }
        }
    }

    private fun recalculate(transform: (DocumentEditorUiState) -> DocumentEditorUiState) {
        _uiState.update { current ->
            val updated = transform(current)
            val totals = InvoiceCalculator.calculate(
                updated.lineItems,
                updated.discountType,
                updated.discountValue,
                updated.globalTaxRate,
                updated.payments,
                updated.shippingAmount
            )
            val status = InvoiceCalculator.resolveStatus(totals, updated.dueDateMillis)
            updated.copy(totals = totals, status = status)
        }
    }

    fun updateNumber(value: String, po: String = _uiState.value.poNumber, title: String = _uiState.value.documentTitle) = _uiState.update {
        it.copy(documentNumber = value, poNumber = po, documentTitle = title)
    }

    fun updateDates(issueDateMillis: Long, dueDateMillis: Long) = recalculate {
        it.copy(issueDateMillis = issueDateMillis, dueDateMillis = dueDateMillis)
    }

    fun updateShipping(amount: Double) = recalculate { it.copy(shippingAmount = amount.coerceAtLeast(0.0)) }

    fun updatePaymentMethod(method: String) = _uiState.update { it.copy(paymentMethod = method) }

    fun addAttachment(uri: String) = _uiState.update { it.copy(attachments = it.attachments + uri) }

    fun removeAttachment(uri: String) = _uiState.update { it.copy(attachments = it.attachments - uri) }

    fun saveBusinessAndApply(
        name: String,
        email: String,
        phone: String,
        address: String,
        website: String = "",
        taxName: String = "",
        taxNumber: String = "",
        licenseNumber: String = "",
        logoPath: String? = _uiState.value.businessLogoPath
    ) {
        viewModelScope.launch {
            val current = businessRepository.ensureDefaultExists()
            businessRepository.save(
                current.copy(
                    name = name,
                    email = email,
                    phone = phone,
                    address = address,
                    website = website,
                    taxName = taxName,
                    taxId = taxNumber,
                    licenseNumber = licenseNumber,
                    logoPath = logoPath
                )
            )
            _uiState.update {
                it.copy(
                    businessName = name,
                    businessEmail = email,
                    businessPhone = phone,
                    businessAddress = address,
                    businessWebsite = website,
                    businessTaxName = taxName,
                    businessTaxNumber = taxNumber,
                    businessLicenseNumber = licenseNumber,
                    businessLogoPath = logoPath
                )
            }
        }
    }

    fun saveClientAndSelect(
        name: String,
        email: String,
        phone: String,
        address: String,
        shippingAddress: String = "",
        taxName: String = "",
        taxNumber: String = "",
        licenseNumber: String = "",
        notes: String = ""
    ) {
        viewModelScope.launch {
            val id = clientRepository.save(
                ClientEntity(
                    name = name,
                    email = email,
                    phone = phone,
                    address = address,
                    shippingAddress = shippingAddress,
                    taxName = taxName,
                    taxId = taxNumber,
                    licenseNumber = licenseNumber,
                    notes = notes
                )
            )
            _uiState.update {
                it.copy(
                    clientId = id,
                    clientName = name,
                    clientEmail = email,
                    clientPhone = phone,
                    clientAddress = address,
                    clientShippingAddress = shippingAddress,
                    clientTaxName = taxName,
                    clientTaxNumber = taxNumber,
                    clientLicenseNumber = licenseNumber
                )
            }
        }
    }

    fun saveItemAndAdd(name: String, desc: String, qty: Double, unit: String = "", price: Double, taxRate: Double, discountPct: Double) {
        viewModelScope.launch {
            itemRepository.save(
                ItemEntity(
                    name = name,
                    description = desc,
                    unitPrice = price,
                    defaultTaxRate = taxRate,
                    unit = unit.ifBlank { "pcs" }
                )
            )
            addOrUpdateLineItem(
                InvoiceLineItem(
                    name = name,
                    description = desc,
                    quantity = qty,
                    unit = unit,
                    unitPrice = price,
                    taxRate = taxRate,
                    discountPercent = discountPct
                )
            )
        }
    }

    fun deleteCurrentDocument(onDeleted: () -> Unit) {
        viewModelScope.launch {
            val id = _uiState.value.documentId
            if (id > 0L) {
                documentRepository.getById(id)?.let { documentRepository.delete(it) }
            }
            onDeleted()
        }
    }
    fun selectClient(client: ClientEntity) = _uiState.update {
        it.copy(
            clientId = client.id,
            clientName = client.name,
            clientEmail = client.email,
            clientPhone = client.phone,
            clientAddress = client.address,
            clientShippingAddress = client.shippingAddress,
            clientTaxName = client.taxName,
            clientTaxNumber = client.taxId,
            clientLicenseNumber = client.licenseNumber
        )
    }

    fun updateClientManual(name: String, email: String, phone: String, address: String) {
        _uiState.update { it.copy(clientName = name, clientEmail = email, clientPhone = phone, clientAddress = address) }
    }

    fun addOrUpdateLineItem(item: InvoiceLineItem) {
        recalculate { state ->
            val newItem = if (item.id.isBlank()) item.copy(id = UUID.randomUUID().toString()) else item
            val exists = state.lineItems.any { it.id == newItem.id }
            val list = if (exists) state.lineItems.map { if (it.id == newItem.id) newItem else it } else state.lineItems + newItem
            state.copy(lineItems = list)
        }
    }

    fun removeLineItem(id: String) = recalculate { state ->
        state.copy(lineItems = state.lineItems.filterNot { it.id == id })
    }

    fun updateDiscount(type: DiscountType, value: Double) = recalculate {
        it.copy(discountType = type, discountValue = value)
    }

    fun updateTax(label: String, rate: Double) = recalculate {
        it.copy(taxLabel = label, globalTaxRate = rate)
    }

    fun addPayment(amount: Double, method: String) = recalculate { state ->
        val record = PaymentRecord(id = UUID.randomUUID().toString(), amount = amount, method = method)
        state.copy(payments = state.payments + record)
    }

    fun updateNotesAndTerms(notes: String, terms: String) = _uiState.update {
        it.copy(notes = notes, terms = terms)
    }

    fun updateBusinessManual(name: String, email: String, phone: String, address: String) {
        _uiState.update { it.copy(businessName = name, businessEmail = email, businessPhone = phone, businessAddress = address) }
    }

    fun updateCurrency(code: String, symbol: String) {
        _uiState.update { it.copy(currencyCode = code, currencySymbol = symbol) }
    }

    fun togglePaidStamp(enabled: Boolean) {
        _uiState.update { it.copy(showPaidStamp = enabled) }
    }

    fun updateStatus(status: InvoiceStatus) {
        _uiState.update { it.copy(status = status, showPaidStamp = status == InvoiceStatus.PAID) }
    }

    fun updateTemplate(templateId: Int, customColor: String? = null) = _uiState.update {
        it.copy(templateId = templateId, customThemeColor = customColor)
    }

    fun save(onSaved: (Long) -> Unit) {
        if (_uiState.value.isSaving) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val s = _uiState.value
            val docNum = s.documentNumber.ifBlank { documentRepository.nextDocumentNumber(s.type) }
            val entity = InvoiceDocumentEntity(
                id = s.documentId,
                type = s.type.name,
                documentNumber = docNum,
                documentTitle = s.documentTitle,
                poNumber = s.poNumber,
                issueDateMillis = s.issueDateMillis,
                dueDateMillis = s.dueDateMillis,
                status = s.status.name,
                businessName = s.businessName,
                businessEmail = s.businessEmail,
                businessPhone = s.businessPhone,
                businessAddress = s.businessAddress,
                businessWebsite = s.businessWebsite,
                businessTaxName = s.businessTaxName,
                businessTaxNumber = s.businessTaxNumber,
                businessLicenseNumber = s.businessLicenseNumber,
                businessLogoPath = s.businessLogoPath,
                clientId = s.clientId,
                clientName = s.clientName,
                clientEmail = s.clientEmail,
                clientPhone = s.clientPhone,
                clientAddress = s.clientAddress,
                clientShippingAddress = s.clientShippingAddress,
                clientTaxName = s.clientTaxName,
                clientTaxNumber = s.clientTaxNumber,
                clientLicenseNumber = s.clientLicenseNumber,
                currencyCode = s.currencyCode,
                currencySymbol = s.currencySymbol,
                lineItemsJson = json.encodeToString(s.lineItems),
                paymentsJson = json.encodeToString(s.payments),
                discountType = s.discountType.name,
                discountValue = s.discountValue,
                globalTaxRate = s.globalTaxRate,
                taxLabel = s.taxLabel,
                shippingAmount = s.shippingAmount,
                subtotal = s.totals.subtotal,
                discountAmount = s.totals.discountAmount,
                taxAmount = s.totals.taxAmount,
                totalAmount = s.totals.total,
                paidAmount = s.totals.paidAmount,
                balanceDue = s.totals.balanceDue,
                templateId = s.templateId,
                customThemeColor = s.customThemeColor,
                showPaidStamp = s.showPaidStamp || s.status == InvoiceStatus.PAID,
                signaturePath = s.signaturePath,
                paymentMethod = s.paymentMethod,
                attachmentsJson = json.encodeToString(s.attachments),
                notes = s.notes,
                terms = s.terms
            )
            val savedId = documentRepository.save(entity)
            _uiState.update { it.copy(documentId = savedId, documentNumber = docNum, isSaving = false) }
            onSaved(savedId)
        }
    }
}

@HiltViewModel
class TemplatePickerViewModel @Inject constructor(
    private val templateRepository: TemplateRepository
) : ViewModel() {
    private val _templates = MutableStateFlow<List<TemplateStyle>>(emptyList())
    val templates: StateFlow<List<TemplateStyle>> = _templates.asStateFlow()

    init {
        viewModelScope.launch {
            _templates.value = templateRepository.getAllTemplates()
        }
    }
}

data class PreviewUiState(
    val document: InvoiceDocumentEntity? = null,
    val template: TemplateStyle = TemplateStyle(id = 10001),
    val items: List<InvoiceLineItem> = emptyList()
)

@HiltViewModel
class PreviewViewModel @Inject constructor(
    private val documentRepository: InvoiceDocumentRepository,
    private val templateRepository: TemplateRepository
) : ViewModel() {
    private val json = Json { ignoreUnknownKeys = true }
    private val _uiState = MutableStateFlow(PreviewUiState())
    val uiState: StateFlow<PreviewUiState> = _uiState.asStateFlow()

    fun load(documentId: Long) {
        viewModelScope.launch {
            documentRepository.observeById(documentId).collect { doc ->
                if (doc != null) {
                    val tpl = templateRepository.getTemplateById(doc.templateId)
                    val items = runCatching { json.decodeFromString<List<InvoiceLineItem>>(doc.lineItemsJson) }.getOrDefault(emptyList())
                    _uiState.value = PreviewUiState(document = doc, template = tpl, items = items)
                }
            }
        }
    }

    fun togglePaidStamp() {
        viewModelScope.launch {
            val doc = _uiState.value.document ?: return@launch
            documentRepository.save(doc.copy(showPaidStamp = !doc.showPaidStamp))
        }
    }

    fun updateSignature(path: String) {
        viewModelScope.launch {
            val doc = _uiState.value.document ?: return@launch
            documentRepository.save(doc.copy(signaturePath = path))
        }
    }

    fun updateTemplate(templateId: Int, customColor: String? = null) {
        viewModelScope.launch {
            val doc = _uiState.value.document ?: return@launch
            documentRepository.save(doc.copy(templateId = templateId, customThemeColor = customColor))
        }
    }
}

