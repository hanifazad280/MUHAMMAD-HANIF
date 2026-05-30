package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Client
import com.example.data.model.InvoiceLineItem
import com.example.data.model.StoredItem
import com.example.viewmodel.InvoiceViewModel
import com.example.viewmodel.UiScreen
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateInvoiceScreen(
    viewModel: InvoiceViewModel,
    modifier: Modifier = Modifier
) {
    val draft by viewModel.draftInvoice.collectAsState()
    val clients by viewModel.clients.collectAsState()
    val storedItems by viewModel.storedItems.collectAsState()
    val context = LocalContext.current
    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }
    val currentCurrencySymbol by viewModel.currencySymbol.collectAsState()
    val currencyFormat = remember(currentCurrencySymbol) {
        NumberFormat.getCurrencyInstance(Locale.US).apply {
            if (this is java.text.DecimalFormat) {
                decimalFormatSymbols = decimalFormatSymbols.apply {
                    currencySymbol = currentCurrencySymbol
                }
            }
        }
    }

    // Line item addition modal dialog state
    var showLineItemDialog by remember { mutableStateOf(false) }
    var selectedStoredItem by remember { mutableStateOf<StoredItem?>(null) }
    var itemNameInput by remember { mutableStateOf("") }
    var itemPriceInput by remember { mutableStateOf("") }
    var itemQtyInput by remember { mutableStateOf("1") }
    var itemUnitInput by remember { mutableStateOf("pcs") }
    var saveItemToCatalog by remember { mutableStateOf(false) }

    // Direct edit controllers for metadata inputs (to avoid recomposition lag)
    var numInput by remember { mutableStateOf("") }
    var notesInput by remember { mutableStateOf("") }
    var taxInput by remember { mutableStateOf("") }
    var discountInput by remember { mutableStateOf("") }

    // Manual client entry controllers (for over-writing/typing clients directly)
    var clientName by remember { mutableStateOf("") }
    var clientPhone by remember { mutableStateOf("") }
    var clientEmail by remember { mutableStateOf("") }
    var clientAddress by remember { mutableStateOf("") }
    var clientCompany by remember { mutableStateOf("") }

    var isClientSectionExpanded by remember { mutableStateOf(true) }

    // Load initial values on launch or when draft resets
    LaunchedEffect(draft) {
        if (numInput == "") numInput = draft.invoiceNumber
        if (notesInput == "") notesInput = draft.notes
        if (taxInput == "") taxInput = if (draft.taxPercentage > 0) draft.taxPercentage.toString() else ""
        if (discountInput == "") discountInput = if (draft.discountAmount > 0) draft.discountAmount.toString() else ""
        
        clientName = draft.clientName
        clientPhone = draft.clientPhone
        clientEmail = draft.clientEmail
        clientAddress = draft.clientAddress
        clientCompany = draft.clientCompany
    }

    // Propagate text changes instantly to draft to keep VM financial calculations synchronous
    LaunchedEffect(taxInput, discountInput) {
        val taxVal = taxInput.toDoubleOrNull() ?: 0.0
        val discountVal = discountInput.toDoubleOrNull() ?: 0.0
        viewModel.updateDraftFinancials(taxVal, discountVal)
    }

    LaunchedEffect(clientName, clientPhone, clientEmail, clientAddress, clientCompany) {
        viewModel.updateDraftClientDetails(
            name = clientName,
            phone = clientPhone,
            email = clientEmail,
            address = clientAddress,
            company = clientCompany
        )
    }

    LaunchedEffect(numInput, notesInput) {
        viewModel.updateDraftMetadata(
            number = numInput,
            isQuotation = draft.isQuotation,
            date = draft.date,
            dueDate = draft.dueDate,
            notes = notesInput
        )
    }

    // Helper functions to show standard DatePickers
    fun showDatePicker(isDueDate: Boolean) {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = if (isDueDate) draft.dueDate else draft.date
        val dialog = DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val selectedCalendar = Calendar.getInstance()
                selectedCalendar.set(year, month, dayOfMonth)
                if (isDueDate) {
                    viewModel.updateDraftMetadata(
                        number = numInput,
                        isQuotation = draft.isQuotation,
                        date = draft.date,
                        dueDate = selectedCalendar.timeInMillis,
                        notes = notesInput
                    )
                } else {
                    viewModel.updateDraftMetadata(
                        number = numInput,
                        isQuotation = draft.isQuotation,
                        date = selectedCalendar.timeInMillis,
                        dueDate = draft.dueDate,
                        notes = notesInput
                    )
                }
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
        dialog.show()
    }

    // Reset modals on item selection changes
    LaunchedEffect(selectedStoredItem) {
        if (selectedStoredItem != null) {
            itemNameInput = selectedStoredItem!!.name
            itemPriceInput = selectedStoredItem!!.price.toString()
            itemUnitInput = selectedStoredItem!!.unit
        }
    }

    // Clean dialog reset helper
    fun resetLineItemDialog() {
        selectedStoredItem = null
        itemNameInput = ""
        itemPriceInput = ""
        itemQtyInput = "1"
        itemUnitInput = "pcs"
        saveItemToCatalog = false
        showLineItemDialog = false
    }

    // RENDER THE BILLING LINE ITEM OVERLAY
    if (showLineItemDialog) {
        AlertDialog(
            onDismissRequest = { resetLineItemDialog() },
            title = {
                Text(
                    "Insert Billing Row",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Catalog autofill drawer
                    if (storedItems.isNotEmpty()) {
                        Text(
                            "Autofill from registry:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(storedItems) { item ->
                                val isSelected = selectedStoredItem?.id == item.id
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primaryContainer 
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                        )
                                        .clickable { selectedStoredItem = item }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "${item.name} (${currencyFormat.format(item.price)})",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                    }

                    OutlinedTextField(
                        value = itemNameInput,
                        onValueChange = { itemNameInput = it },
                        label = { Text("Billing Name *") },
                        placeholder = { Text("e.g. Graphic design, Consult fee") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("line_item_name_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = itemPriceInput,
                            onValueChange = { itemPriceInput = it },
                            label = { Text("Price *") },
                            leadingIcon = { Text("$", style = MaterialTheme.typography.bodyMedium) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1.5f)
                                .testTag("line_item_price_input")
                        )

                        OutlinedTextField(
                            value = itemQtyInput,
                            onValueChange = { itemQtyInput = it },
                            label = { Text("Qty *") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("line_item_qty_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = itemUnitInput,
                            onValueChange = { itemUnitInput = it },
                            label = { Text("Unit descriptor") },
                            placeholder = { Text("pcs") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("line_item_unit_input")
                        )

                        Spacer(modifier = Modifier.width(16.dp))

                        // Save to Catalog toggle
                        if (selectedStoredItem == null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1.5f)
                                    .clickable { saveItemToCatalog = !saveItemToCatalog }
                            ) {
                                Checkbox(
                                    checked = saveItemToCatalog,
                                    onCheckedChange = { saveItemToCatalog = it },
                                    modifier = Modifier.testTag("save_to_catalog_checkbox")
                                )
                                Text(
                                    "Save product",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1.5f))
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val price = itemPriceInput.toDoubleOrNull() ?: 0.0
                        val qty = itemQtyInput.toIntOrNull() ?: 0
                        if (itemNameInput.isBlank() || price <= 0.0 || qty <= 0) {
                            return@Button
                        }
                        viewModel.addDraftItem(
                            name = itemNameInput.trim(),
                            unitPrice = price,
                            quantity = qty,
                            unit = if (itemUnitInput.isNotBlank()) itemUnitInput.trim() else "pcs",
                            saveToCatalog = saveItemToCatalog
                        )
                        resetLineItemDialog()
                    },
                    modifier = Modifier.testTag("line_item_add_btn")
                ) {
                    Text("Add To Receipt")
                }
            },
            dismissButton = {
                TextButton(onClick = { resetLineItemDialog() }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (draft.id == 0) {
                            if (draft.isQuotation) "Draft Quotation" else "New Invoice"
                        } else {
                            if (draft.isQuotation) "Amend Quotation" else "Amend Invoice"
                        },
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(UiScreen.Dashboard) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back back")
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            viewModel.saveDraftInvoice {
                                // On Success, dashboard handles navigation
                            }
                        },
                        modifier = Modifier.testTag("invoice_save_btn")
                    ) {
                        Icon(Icons.Default.Done, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "Done",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 120.dp)
        ) {
            // DOCUMENT CLASSIFICATION SELECTORS
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp), // rounded-3xl
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)), // slate-100 border
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Document Classification",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (draft.isQuotation) "Filing as Quotation (Non-binding price quotation)" else "Filing as Standard Invoice (Official payment request)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        
                        // Switch between Invoice vs Quotation
                        Switch(
                            checked = draft.isQuotation,
                            onCheckedChange = { isQuo ->
                                viewModel.updateDraftMetadata(
                                    number = numInput,
                                    isQuotation = isQuo,
                                    date = draft.date,
                                    dueDate = draft.dueDate,
                                    notes = notesInput
                                )
                            },
                            modifier = Modifier.testTag("document_type_switch")
                        )
                    }
                }
            }

            // DOC IDENTIFIERS AND DATES
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Document Identifiers",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = numInput,
                        onValueChange = { numInput = it },
                        label = { Text("Code / Sequence Number *") },
                        leadingIcon = { Icon(Icons.Default.Pin, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("invoice_num_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Date picker
                        OutlinedCard(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showDatePicker(false) }
                                .testTag("invoice_date_card")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Issue Date", style = MaterialTheme.typography.labelSmall)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                               ) {
                                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(
                                        dateFormat.format(Date(draft.date)),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        if (!draft.isQuotation) {
                            // Due Date picker
                            OutlinedCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { showDatePicker(true) }
                                    .testTag("invoice_duedate_card")
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Payment Due Date", style = MaterialTheme.typography.labelSmall)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Default.Event, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text(
                                            dateFormat.format(Date(draft.dueDate)),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // CLIENT DATABASE CHIP SELECTION
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Client File Source",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    if (clients.isNotEmpty()) {
                        Text(
                            "Autofill matching client record:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(clients) { client ->
                                val isSelected = draft.clientId == client.id
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primaryContainer 
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                        )
                                        .clickable { viewModel.selectClientForDraft(client) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = client.getDisplayName(),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            "No clients cataloged yet. Fill details below manually (they will be recorded with this invoice).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }

            // DETAILED CLIENT DATA SHEET (COLLAPSIBLE FOR SPACIOUS TYPING)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isClientSectionExpanded = !isClientSectionExpanded }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Client Billing Specs",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = if (isClientSectionExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Expand collapsible client detailed sheet"
                        )
                    }

                    AnimatedVisibility(
                        visible = isClientSectionExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = clientName,
                                onValueChange = { clientName = it },
                                label = { Text("Client Name *") },
                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("invoice_client_name_input")
                            )

                            OutlinedTextField(
                                value = clientCompany,
                                onValueChange = { clientCompany = it },
                                label = { Text("Client Company (Optional)") },
                                leadingIcon = { Icon(Icons.Default.Business, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("invoice_client_company_input")
                            )

                            OutlinedTextField(
                                value = clientPhone,
                                onValueChange = { clientPhone = it },
                                label = { Text("Client Phone / WhatsApp *") },
                                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("invoice_client_phone_input")
                            )

                            OutlinedTextField(
                                value = clientEmail,
                                onValueChange = { clientEmail = it },
                                label = { Text("Client Email") },
                                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("invoice_client_email_input")
                            )

                            OutlinedTextField(
                                value = clientAddress,
                                onValueChange = { clientAddress = it },
                                label = { Text("Client Address / Billing Address") },
                                leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("invoice_client_address_input")
                            )
                        }
                    }
                }
            }

            // BILLING LINE ITEMS LIST
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Billing Itemization",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    
                    TextButton(
                        onClick = { showLineItemDialog = true },
                        modifier = Modifier.testTag("add_item_line_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Item Row")
                    }
                }
            }

            if (draft.items.isEmpty()) {
                item {
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FormatListBulleted,
                                contentDescription = "",
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "No lines appended",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.outline
                            )
                            Text(
                                "Select 'Add Item Row' to itemize services or consultancy timelines.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            } else {
                items(draft.items) { lineItem ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("draft_line_item_${lineItem.id}"),
                        shape = RoundedCornerShape(24.dp), // rounded-3xl
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF1F5F9)), // slate-100 border
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lineItem.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${lineItem.quantity} ${lineItem.unit} x ${currencyFormat.format(lineItem.unitPrice)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = currencyFormat.format(lineItem.total),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(
                                    onClick = { viewModel.removeDraftItem(lineItem.id) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Remove billing line item",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // FINANCIAL MODIFIERS (TAX & DISCOUNT INPUT SHEETS)
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Financial Adjustments",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = taxInput,
                            onValueChange = { taxInput = it },
                            label = { Text("Tax Levy (%)") },
                            placeholder = { Text("0.0") },
                            leadingIcon = { Icon(Icons.Default.Percent, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("invoice_tax_input")
                        )

                        OutlinedTextField(
                            value = discountInput,
                            onValueChange = { discountInput = it },
                            label = { Text("Flat Discount ($)") },
                            placeholder = { Text("0.00") },
                            leadingIcon = { Text("$", style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("invoice_discount_input")
                        )
                    }
                }
            }

            // NOTES text area
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Payment Directives & Notes",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = notesInput,
                        onValueChange = { notesInput = it },
                        label = { Text("E.g., Bank details, Payment timeline, Terms") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .testTag("invoice_notes_input")
                    )
                }
            }

            // FINANCIAL SUMMARY BOX
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp), // rounded-3xl
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEADDFF)), // soft border
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFEADDFF)) // Lavender highlight panel
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Subtotal", style = MaterialTheme.typography.bodySmall, color = Color(0xFF21005D))
                            Text(currencyFormat.format(draft.subtotal), style = MaterialTheme.typography.bodySmall, color = Color(0xFF21005D))
                        }

                        if (draft.taxPercentage > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Calculated Tax (${draft.taxPercentage}%)", style = MaterialTheme.typography.bodySmall, color = Color(0xFF21005D))
                                Text(currencyFormat.format(draft.taxAmount), style = MaterialTheme.typography.bodySmall, color = Color(0xFF21005D))
                            }
                        }

                        if (draft.discountAmount > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Applied Service Discount", style = MaterialTheme.typography.bodySmall, color = Color(0xFF21005D))
                                Text("-${currencyFormat.format(draft.discountAmount)}", style = MaterialTheme.typography.bodySmall, color = Color(0xFFC62828))
                            }
                        }

                        HorizontalDivider(color = Color(0xFF21005D).copy(alpha = 0.15f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Grand Total Due",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF21005D)
                            )
                            Text(
                                currencyFormat.format(draft.grandTotal),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF21005D)
                            )
                        }
                    }
                }
            }
        }
    }
}
