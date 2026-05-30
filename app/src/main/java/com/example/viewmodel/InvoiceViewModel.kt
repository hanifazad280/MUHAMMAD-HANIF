package com.example.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppRepository
import com.example.data.model.Client
import com.example.data.model.Invoice
import com.example.data.model.InvoiceLineItem
import com.example.data.model.StoredItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class InvoiceViewModel(
    private val repository: AppRepository,
    private val context: Context
) : ViewModel() {

    // Preferences Persistence Storage Layer
    private val prefs = context.getSharedPreferences("billing_desk_prefs", Context.MODE_PRIVATE)

    private val _companyName = MutableStateFlow(prefs.getString("company_name", "Billing Desk") ?: "Billing Desk")
    val companyName: StateFlow<String> = _companyName.asStateFlow()

    private val _companyLogo = MutableStateFlow(prefs.getString("company_logo", "default_invoice") ?: "default_invoice")
    val companyLogo: StateFlow<String> = _companyLogo.asStateFlow()

    private val _language = MutableStateFlow(prefs.getString("language", "en") ?: "en")
    val language: StateFlow<String> = _language.asStateFlow()

    private val _currencySymbol = MutableStateFlow(prefs.getString("currency_symbol", "Rs. ") ?: "Rs. ")
    val currencySymbol: StateFlow<String> = _currencySymbol.asStateFlow()

    fun updateSettings(name: String, logo: String, lang: String, currency: String) {
        prefs.edit().apply {
            putString("company_name", name)
            putString("company_logo", logo)
            putString("language", lang)
            putString("currency_symbol", currency)
            apply()
        }
        _companyName.value = name
        _companyLogo.value = logo
        _language.value = lang
        _currencySymbol.value = currency
    }

    // Unified helper for currency formatting
    fun formatCurrency(amount: Double): String {
        val sym = _currencySymbol.value
        val format = NumberFormat.getNumberInstance(Locale.US)
        format.minimumFractionDigits = 2
        format.maximumFractionDigits = 2
        return "$sym${format.format(amount)}"
    }

    // Dynamic translation helper dictionary
    private val translations = mapOf(
        "en" to mapOf(
            "app_title" to "Billing Desk",
            "tagline" to "Create, store, and dispatch invoices on the fly.",
            "revenue" to "Revenue",
            "outstanding" to "Outstanding",
            "quotations" to "Quotations",
            "add_invoice" to "Add Invoice",
            "add_quotation" to "Quotation",
            "billing_tab" to "Billing",
            "clients_tab" to "Clients",
            "catalog_tab" to "Catalog",
            "reports_tab" to "Reports",
            "settings_tab" to "Settings",
            "all" to "All",
            "invoices_only" to "Invoices Only",
            "search_placeholder" to "Search number or client...",
            "no_invoices" to "No invoices found",
            "no_invoices_sub" to "Tap the action buttons below to register new papers.",
            "delete_doc" to "Delete Document?",
            "delete_confirm" to "Are you sure you want to permanently delete document",
            "cancel" to "Cancel",
            "delete" to "Delete",
            "total_due" to "Total Due",
            "share" to "Share",
            "share_whatsapp" to "Share WhatsApp",
            "client_name" to "Client Name",
            "company_name" to "Company Name",
            "phone" to "Phone Number",
            "email" to "Email Address",
            "address" to "Address",
            "grand_total" to "GRAND TOTAL",
            "tax" to "Tax",
            "discount" to "Discount",
            "subtotal" to "Subtotal",
            "notes" to "Notes/Payment Details",
            "currency" to "Currency",
            "language" to "Language",
            "save_changes" to "Save Changes",
            "daily_summary" to "Daily Summary",
            "weekly_summary" to "Weekly Summary",
            "half_yearly_summary" to "Half-Yearly Summary",
            "yearly_summary" to "Yearly Summary",
            "analytics_dashboard" to "Analytics Dashboard",
            "six_month_overview" to "Last 6 Months Overview",
            "what_happened" to "What Happened (6 Months)",
            "what_not_happened" to "What Didn't Happen",
            "active_client_profiles" to "Active client profiles",
            "product_catalog_storage" to "Product catalog storage"
        ),
        "hi" to mapOf(
            "app_title" to "बिलिंग डेस्क",
            "tagline" to "तुरंत इन्वॉइस बनाएं, सहेजें और भेजें।",
            "revenue" to "कुल आय",
            "outstanding" to "बकाया राशि",
            "quotations" to "कोटेशन",
            "add_invoice" to "इन्वॉइस जोड़ें",
            "add_quotation" to "नया कोटेशन",
            "billing_tab" to "बिलिंग",
            "clients_tab" to "ग्राहक",
            "catalog_tab" to "कैटलॉग",
            "reports_tab" to "रिपोर्ट्स",
            "settings_tab" to "सेटिंग्स",
            "all" to "सभी",
            "invoices_only" to "केवल इन्वॉइस",
            "search_placeholder" to "नंबर या ग्राहक खोजें...",
            "no_invoices" to "कोई इन्वॉइस नहीं मिला",
            "no_invoices_sub" to "नया दस्तावेज़ बनाने के लिए नीचे दिए गए बटन दबाएं।",
            "delete_doc" to "दस्तावेज़ हटाएं?",
            "delete_confirm" to "क्या आप स्थायी रूप से दस्तावेज़ हटाना चाहते हैं",
            "cancel" to "रद्द करें",
            "delete" to "हटाएं",
            "total_due" to "कुल देय",
            "share" to "साझा करें",
            "share_whatsapp" to "व्हाट्सएप साझा",
            "client_name" to "ग्राहक का नाम",
            "company_name" to "कंपनी का नाम",
            "phone" to "फ़ोन नंबर",
            "email" to "ईमेल आईडी",
            "address" to "पता",
            "grand_total" to "कुल राशि",
            "tax" to "कर",
            "discount" to "छूट",
            "subtotal" to "उप-योग",
            "notes" to "भुगतान विवरण / नोट्स",
            "currency" to "मुद्रा",
            "language" to "भाषा",
            "save_changes" to "सहेजें",
            "daily_summary" to "दैनिक सारांश",
            "weekly_summary" to "साप्ताहिक सारांश",
            "half_yearly_summary" to "अर्धवार्षिक सारांश",
            "yearly_summary" to "वार्षिक सारांश",
            "analytics_dashboard" to "विश्लेषण डैशबोर्ड",
            "six_month_overview" to "पिछले ६ महीनों का अवलोकन",
            "what_happened" to "पिछले ६ महीनों में क्या हुआ",
            "what_not_happened" to "क्या नहीं हुआ",
            "active_client_profiles" to "सक्रिय ग्राहक प्रोफाइल",
            "product_catalog_storage" to "उत्पाद सूची संचय"
        ),
        "es" to mapOf(
            "app_title" to "Escritorio de Facturas",
            "tagline" to "Cree, almacene y envíe facturas sobre la marcha.",
            "revenue" to "Ingresos",
            "outstanding" to "Pendiente",
            "quotations" to "Cotizaciones",
            "add_invoice" to "Agregar Factura",
            "add_quotation" to "Cotización",
            "billing_tab" to "Facturación",
            "clients_tab" to "Clientes",
            "catalog_tab" to "Catálogo",
            "reports_tab" to "Informes",
            "settings_tab" to "Configuración",
            "all" to "Todo",
            "invoices_only" to "Solo Facturas",
            "search_placeholder" to "Buscar número o cliente...",
            "no_invoices" to "No se encontraron facturas",
            "no_invoices_sub" to "Toque el botón de acción para registrar nuevos documentos.",
            "delete_doc" to "¿Eliminar Documento?",
            "delete_confirm" to "¿Está seguro de eliminar permanentemente el documento",
            "cancel" to "Cancelar",
            "delete" to "Eliminar",
            "total_due" to "Total a Pagar",
            "share" to "Compartir",
            "share_whatsapp" to "Compartir WhatsApp",
            "client_name" to "Nombre del Cliente",
            "company_name" to "Nombre de Empresa",
            "phone" to "Teléfono",
            "email" to "Correo Electrónico",
            "address" to "Dirección",
            "grand_total" to "TOTAL GENERAL",
            "tax" to "Impuesto",
            "discount" to "Descuento",
            "subtotal" to "Subtotal",
            "notes" to "Detalles de Pago / Notas",
            "currency" to "Moneda",
            "language" to "Idioma",
            "save_changes" to "Guardar Cambios",
            "daily_summary" to "Resumen Diario",
            "weekly_summary" to "Resumen Semanal",
            "half_yearly_summary" to "Resumen Semestral",
            "yearly_summary" to "Resumen Anual",
            "analytics_dashboard" to "Panel de Análisis",
            "six_month_overview" to "Resumen de últimos 6 meses",
            "what_happened" to "Qué pasó en últimos 6 meses",
            "what_not_happened" to "Qué no pasó",
            "active_client_profiles" to "Perfiles de clientes activos",
            "product_catalog_storage" to "Almacenamiento de catálogo de productos"
        )
    )

    fun translate(key: String): String {
        val lang = language.value
        return translations[lang]?.get(key) ?: translations["en"]?.get(key) ?: key
    }

    // Reactive streams from database
    val invoices: StateFlow<List<Invoice>> = repository.allInvoices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val clients: StateFlow<List<Client>> = repository.allClients
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val storedItems: StateFlow<List<StoredItem>> = repository.allStoredItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // UI/Navigation State
    private val _currentScreenState = MutableStateFlow<UiScreen>(UiScreen.Dashboard)
    val currentScreenState: StateFlow<UiScreen> = _currentScreenState.asStateFlow()

    // Authentication State
    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _currentUser = MutableStateFlow<String?>(null)
    val currentUser: StateFlow<String?> = _currentUser.asStateFlow()

    var pendingDeepLinkScreen: UiScreen? = null

    fun attemptLogin(user: String, pass: String): Boolean {
        if (user.isNotBlank()) {
            _currentUser.value = user
            _isLoggedIn.value = true
            
            // Resolve any pending deep-link navigation
            pendingDeepLinkScreen?.let {
                _currentScreenState.value = it
                pendingDeepLinkScreen = null
            }
            return true
        }
        _errorMessage.value = "Authentication error. Please provide a username."
        return false
    }

    fun loginAsGuest() {
        _currentUser.value = "Guest Associate"
        _isLoggedIn.value = true
        pendingDeepLinkScreen?.let {
            _currentScreenState.value = it
            pendingDeepLinkScreen = null
        }
    }

    fun logout() {
        _isLoggedIn.value = false
        _currentUser.value = null
        _currentScreenState.value = UiScreen.Dashboard
    }

    // Active draft editor state for creating/editing invoices
    private val _draftInvoice = MutableStateFlow(InvoiceDraft())
    val draftInvoice: StateFlow<InvoiceDraft> = _draftInvoice.asStateFlow()

    // Secondary UI/dialog/selection states
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun navigateTo(screen: UiScreen) {
        _currentScreenState.value = screen
        if (screen is UiScreen.CreateInvoice) {
            setupNewInvoiceDraft(screen.isQuotation, screen.existingInvoiceId)
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    // Client Directory Operations
    fun saveClient(client: Client) {
        viewModelScope.launch {
            try {
                if (client.id == 0) {
                    repository.insertClient(client)
                } else {
                    repository.updateClient(client)
                }
            } catch (e: Exception) {
                _errorMessage.value = "Failed to save client: ${e.message}"
            }
        }
    }

    fun deleteClient(id: Int) {
        viewModelScope.launch {
            try {
                repository.deleteClient(id)
            } catch (e: Exception) {
                _errorMessage.value = "Failed to delete client: ${e.message}"
            }
        }
    }

    // Item Storage Operations
    fun saveStoredItem(item: StoredItem) {
        viewModelScope.launch {
            try {
                if (item.id == 0) {
                    repository.insertStoredItem(item)
                } else {
                    repository.updateStoredItem(item)
                }
            } catch (e: Exception) {
                _errorMessage.value = "Failed to save item: ${e.message}"
            }
        }
    }

    fun deleteStoredItem(id: Int) {
        viewModelScope.launch {
            try {
                repository.deleteStoredItem(id)
            } catch (e: Exception) {
                _errorMessage.value = "Failed to delete item: ${e.message}"
            }
        }
    }

    // Draft Invoice Management
    private fun setupNewInvoiceDraft(isQuotation: Boolean, editInvoiceId: Int?) {
        viewModelScope.launch {
            if (editInvoiceId != null) {
                // Loading existing invoice for edit
                val existing = repository.getInvoiceById(editInvoiceId)
                if (existing != null) {
                    _draftInvoice.value = InvoiceDraft(
                        id = existing.id,
                        invoiceNumber = existing.invoiceNumber,
                        isQuotation = existing.isQuotation,
                        date = existing.date,
                        dueDate = existing.dueDate,
                        clientId = existing.clientId,
                        clientName = existing.clientName,
                        clientPhone = existing.clientPhone,
                        clientEmail = existing.clientEmail,
                        clientAddress = existing.clientAddress,
                        clientCompany = existing.clientCompany,
                        items = existing.items,
                        taxPercentage = existing.taxPercentage,
                        discountAmount = existing.discountAmount,
                        isPaid = existing.isPaid,
                        notes = existing.notes
                    )
                } else {
                    _errorMessage.value = "Invoice not found for editing"
                    _currentScreenState.value = UiScreen.Dashboard
                }
            } else {
                // Creating a brand-new invoice with placeholder number
                val nextId = repository.getNextInvoiceId()
                val prefix = if (isQuotation) "QUO" else "INV"
                val sdf = SimpleDateFormat("yyyyMM", Locale.getDefault())
                val dateStr = sdf.format(Date())
                val formattedNumber = "$prefix-$dateStr-${String.format(Locale.getDefault(), "%03d", nextId)}"
                
                _draftInvoice.value = InvoiceDraft(
                    invoiceNumber = formattedNumber,
                    isQuotation = isQuotation,
                    date = System.currentTimeMillis(),
                    dueDate = System.currentTimeMillis() + (7 * 24 * 60 * 60 * 1000L)
                )
            }
        }
    }

    fun selectClientForDraft(client: Client) {
        _draftInvoice.update { current ->
            current.copy(
                clientId = client.id,
                clientName = client.name,
                clientPhone = client.phone,
                clientEmail = client.email,
                clientAddress = client.address,
                clientCompany = client.companyName
            )
        }
    }

    fun updateDraftClientDetails(
        name: String,
        phone: String,
        email: String,
        address: String,
        company: String
    ) {
        _draftInvoice.update { current ->
            current.copy(
                clientName = name,
                clientPhone = phone,
                clientEmail = email,
                clientAddress = address,
                clientCompany = company
            )
        }
    }

    fun updateDraftMetadata(
        number: String,
        isQuotation: Boolean,
        date: Long,
        dueDate: Long,
        notes: String
    ) {
        _draftInvoice.update { current ->
            current.copy(
                invoiceNumber = number,
                isQuotation = isQuotation,
                date = date,
                dueDate = dueDate,
                notes = notes
            )
        }
    }

    fun addDraftItem(name: String, unitPrice: Double, quantity: Int, unit: String, saveToCatalog: Boolean) {
        if (name.isBlank() || unitPrice <= 0 || quantity <= 0) return
        
        val newItem = InvoiceLineItem(
            id = UUID.randomUUID().toString(),
            name = name,
            unitPrice = unitPrice,
            quantity = quantity,
            unit = unit
        )

        _draftInvoice.update { current ->
            current.copy(items = current.items + newItem)
        }

        // Save to general storage catalog if checked
        if (saveToCatalog) {
            viewModelScope.launch {
                repository.insertStoredItem(
                    StoredItem(
                        name = name,
                        price = unitPrice,
                        unit = unit
                    )
                )
            }
        }
    }

    fun removeDraftItem(itemId: String) {
        _draftInvoice.update { current ->
            current.copy(items = current.items.filterNot { it.id == itemId })
        }
    }

    fun updateDraftFinancials(tax: Double, discount: Double) {
        _draftInvoice.update { current ->
            current.copy(
                taxPercentage = tax,
                discountAmount = discount
            )
        }
    }

    fun toggleDraftPaid() {
        _draftInvoice.update { current ->
            current.copy(isPaid = !current.isPaid)
        }
    }

    fun saveDraftInvoice(onSuccess: () -> Unit) {
        val draft = _draftInvoice.value
        if (draft.invoiceNumber.isBlank()) {
            _errorMessage.value = "Invoice number cannot be empty"
            return
        }
        if (draft.clientName.isBlank()) {
            _errorMessage.value = "Please select or enter client name"
            return
        }
        if (draft.items.isEmpty()) {
            _errorMessage.value = "Invoice must contain at least one item"
            return
        }

        viewModelScope.launch {
            try {
                val invoice = Invoice(
                    id = draft.id,
                    invoiceNumber = draft.invoiceNumber,
                    isQuotation = draft.isQuotation,
                    date = draft.date,
                    dueDate = draft.dueDate,
                    clientId = draft.clientId,
                    clientName = draft.clientName,
                    clientPhone = draft.clientPhone,
                    clientEmail = draft.clientEmail,
                    clientAddress = draft.clientAddress,
                    clientCompany = draft.clientCompany,
                    items = draft.items,
                    taxPercentage = draft.taxPercentage,
                    discountAmount = draft.discountAmount,
                    isPaid = draft.isPaid,
                    notes = draft.notes
                )
                repository.insertInvoice(invoice)
                _currentScreenState.value = UiScreen.Dashboard
                onSuccess()
            } catch (e: Exception) {
                _errorMessage.value = "Failed to save invoice: ${e.message}"
            }
        }
    }

    fun deleteInvoice(id: Int) {
        viewModelScope.launch {
            try {
                repository.deleteInvoice(id)
            } catch (e: Exception) {
                _errorMessage.value = "Failed to delete invoice: ${e.message}"
            }
        }
    }

    fun toggleInvoicePaidStatus(invoice: Invoice) {
        viewModelScope.launch {
            try {
                val updated = invoice.copy(isPaid = !invoice.isPaid)
                repository.insertInvoice(updated)
            } catch (e: Exception) {
                _errorMessage.value = "Failed to update payment status: ${e.message}"
            }
        }
    }

    // Text & Media Sharing Generation logic for WhatsApp
    fun formatInvoiceAsMessage(invoice: Invoice): String {
        val currencyFormat = NumberFormat.getCurrencyInstance(Locale.US).apply {
            if (this is java.text.DecimalFormat) {
                decimalFormatSymbols = decimalFormatSymbols.apply {
                    currencySymbol = "Rs. "
                }
            }
        }
        val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        
        val typeLabel = if (invoice.isQuotation) "QUOTATION" else "INVOICE"
        val statusSymbol = if (invoice.isQuotation) "📋" else if (invoice.isPaid) "✅ [PAID]" else "⏳ [PENDING]"
        
        val sb = StringBuilder()
        sb.append("📱 *${typeLabel} RECEIPT* ${statusSymbol}\n")
        sb.append("-------------------------------------------\n")
        sb.append("*${typeLabel} No:* ${invoice.invoiceNumber}\n")
        sb.append("*Date:* ${dateFormat.format(Date(invoice.date))}\n")
        if (!invoice.isQuotation) {
            sb.append("*Due Date:* ${dateFormat.format(Date(invoice.dueDate))}\n")
        }
        sb.append("-------------------------------------------\n")
        sb.append("*CLIENT DETAILS*\n")
        sb.append("👤 ${invoice.clientName}\n")
        if (invoice.clientCompany.isNotBlank()) {
            sb.append("🏢 Company: ${invoice.clientCompany}\n")
        }
        if (invoice.clientPhone.isNotBlank()) {
            sb.append("📞 Tel: ${invoice.clientPhone}\n")
        }
        if (invoice.clientAddress.isNotBlank()) {
            sb.append("📍 Address: ${invoice.clientAddress}\n")
        }
        sb.append("-------------------------------------------\n")
        sb.append("*BILLING ITEMS*\n")
        
        invoice.items.forEachIndexed { index, item ->
            val num = index + 1
            sb.append("$num. *${item.name}*\n")
            sb.append("   ${item.quantity} ${item.unit} x ${currencyFormat.format(item.unitPrice)} = *${currencyFormat.format(item.total)}*\n")
        }
        
        sb.append("-------------------------------------------\n")
        sb.append("*Subtotal:* ${currencyFormat.format(invoice.subtotal)}\n")
        if (invoice.taxPercentage > 0) {
            sb.append("*Tax (${invoice.taxPercentage}%):* ${currencyFormat.format(invoice.taxAmount)}\n")
        }
        if (invoice.discountAmount > 0) {
            sb.append("*Discount:* -${currencyFormat.format(invoice.discountAmount)}\n")
        }
        sb.append("━━━━━━━━━━━━━━━━━━━━━\n")
        sb.append("🏁 *GRAND TOTAL: ${currencyFormat.format(invoice.grandTotal)}*\n")
        sb.append("━━━━━━━━━━━━━━━━━━━━━\n")
        
        if (invoice.notes.isNotBlank()) {
            sb.append("\n📝 *Notes:*\n_${invoice.notes}_\n")
        }
        
        sb.append("\nThank you for choosing our services!\n")
        sb.append("Generated with *Invoice Builder* App")
        
        return sb.toString()
    }

    fun shareInvoiceGeneral(context: Context, invoice: Invoice) {
        val text = formatInvoiceAsMessage(invoice)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Invoice ${invoice.invoiceNumber}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share Invoice via"))
    }

    fun sendInvoiceWhatsAppDirect(context: Context, invoice: Invoice) {
        val rawMessage = formatInvoiceAsMessage(invoice)
        try {
            // Clean phone number: remove non-digits, and filter (e.g. if doesn't have country code, let user choose)
            var cleanPhone = invoice.clientPhone.filter { it.isDigit() }
            if (cleanPhone.isEmpty()) {
                // If phone number is empty, open standard WhatsApp custom text share chooser
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    `package` = "com.whatsapp"
                    putExtra(Intent.EXTRA_TEXT, rawMessage)
                }
                context.startActivity(intent)
                return
            }
            
            // Format for whatsapp API: e.g. https://api.whatsapp.com/send?phone=xxx&text=yyy
            // WhatsApp requires country prepended, so prompt warns the user if it's missing or handle as is
            val encodedMsg = URLEncoder.encode(rawMessage, "UTF-8")
            val url = "https://api.whatsapp.com/send?phone=$cleanPhone&text=$encodedMsg"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (e: Exception) {
            // Fallback: If WhatsApp app is not installed, open web link or generic share as safety fallback
            _errorMessage.value = "Could not open WhatsApp. Opening standard Share chooser instead."
            shareInvoiceGeneral(context, invoice)
        }
    }
}

// Sealed screen structures for single-view multi-route architectures
sealed class UiScreen {
    object Dashboard : UiScreen()
    object Clients : UiScreen()
    object StoredItems : UiScreen()
    object Reports : UiScreen()
    object Settings : UiScreen()
    data class CreateInvoice(val isQuotation: Boolean, val existingInvoiceId: Int? = null) : UiScreen()
    data class ViewInvoiceDetail(val invoiceId: Int) : UiScreen()
}

// Data class representation for local states within ViewModel
data class InvoiceDraft(
    val id: Int = 0,
    val invoiceNumber: String = "",
    val isQuotation: Boolean = false,
    val date: Long = System.currentTimeMillis(),
    val dueDate: Long = System.currentTimeMillis() + (7 * 24 * 60 * 60 * 1000L),
    val clientId: Int = 0,
    val clientName: String = "",
    val clientPhone: String = "",
    val clientEmail: String = "",
    val clientAddress: String = "",
    val clientCompany: String = "",
    val items: List<InvoiceLineItem> = emptyList(),
    val taxPercentage: Double = 0.0,
    val discountAmount: Double = 0.0,
    val isPaid: Boolean = false,
    val notes: String = ""
) {
    val subtotal: Double get() = items.sumOf { it.total }
    val taxAmount: Double get() = subtotal * (taxPercentage / 100.0)
    val grandTotal: Double get() = (subtotal + taxAmount - discountAmount).coerceAtLeast(0.0)
}

// Standard Factory
class InvoiceViewModelFactory(
    private val repository: AppRepository,
    private val context: Context
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(InvoiceViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return InvoiceViewModel(repository, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
