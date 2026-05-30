package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Invoice
import com.example.viewmodel.InvoiceViewModel
import com.example.viewmodel.UiScreen
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: InvoiceViewModel,
    modifier: Modifier = Modifier
) {
    val invoices by viewModel.invoices.collectAsState()
    val context = LocalContext.current
    
    // Search and filter state
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterIndex by remember { mutableStateOf(0) } // 0: All, 1: Invoices, 2: Quotations, 3: Paid, 4: Unpaid
    val filterOptions = listOf("All", "Invoices Only", "Quotations", "Paid", "Unpaid")

    // Filter computation
    val filteredInvoices = remember(invoices, searchQuery, selectedFilterIndex) {
        invoices.filter { invoice ->
            val matchesQuery = invoice.invoiceNumber.contains(searchQuery, ignoreCase = true) ||
                    invoice.clientName.contains(searchQuery, ignoreCase = true) ||
                    invoice.clientCompany.contains(searchQuery, ignoreCase = true)

            val matchesFilter = when (selectedFilterIndex) {
                0 -> true
                1 -> !invoice.isQuotation
                2 -> invoice.isQuotation
                3 -> !invoice.isQuotation && invoice.isPaid
                4 -> !invoice.isQuotation && !invoice.isPaid
                else -> true
            }

            matchesQuery && matchesFilter
        }
    }

    // Calculating Metrics
    val totalInvoiced = remember(invoices) {
        invoices.filter { !it.isQuotation }.sumOf { it.grandTotal }
    }
    val outstandingPending = remember(invoices) {
        invoices.filter { !it.isQuotation && !it.isPaid }.sumOf { it.grandTotal }
    }
    val quotationCount = remember(invoices) {
        invoices.count { it.isQuotation }
    }

    val currentCompanyName by viewModel.companyName.collectAsState()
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

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            LargeTopAppBar(
                title = {
                    Column {
                        Text(
                            currentCompanyName,
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1C1B1F)
                        )
                        Text(
                            viewModel.translate("tagline"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF1C1B1F).copy(alpha = 0.6f)
                        )
                    }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Add Quotation FAB
                ExtendedFloatingActionButton(
                    text = { Text(viewModel.translate("add_quotation")) },
                    icon = { Icon(Icons.Default.RequestQuote, contentDescription = "New Quotation") },
                    onClick = { viewModel.navigateTo(UiScreen.CreateInvoice(isQuotation = true)) },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = RoundedCornerShape(24.dp), // rounded-3xl
                    modifier = Modifier.testTag("new_quotation_fab")
                )

                // Add Invoice FAB
                ExtendedFloatingActionButton(
                    text = { Text(viewModel.translate("add_invoice")) },
                    icon = { Icon(Icons.Default.Add, contentDescription = "New Invoice") },
                    onClick = { viewModel.navigateTo(UiScreen.CreateInvoice(isQuotation = false)) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(24.dp), // rounded-3xl
                    modifier = Modifier.testTag("new_invoice_fab")
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            // METRICS GRID SECTION
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Paid metric
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp), // rounded-3xl
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEADDFF)),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFFEADDFF) // Lavender theme from design HTML
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Icon(
                                imageVector = Icons.Default.TrendingUp,
                                contentDescription = null,
                                tint = Color(0xFF21005D)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                viewModel.translate("revenue"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF21005D).copy(alpha = 0.7f)
                            )
                            Text(
                                currencyFormat.format(totalInvoiced),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = Color(0xFF21005D)
                            )
                        }
                    }

                    // Pending Outstanding Metric
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp), // rounded-3xl
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF1C1B1F) // Dark Container theme from design HTML
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = Color(0xFFD0BCFF)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                viewModel.translate("outstanding"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.6f)
                            )
                            Text(
                                currencyFormat.format(outstandingPending),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = Color.White
                            )
                        }
                    }

                    // Quotations metric
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp), // rounded-3xl
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        colors = CardDefaults.cardColors(
                            containerColor = Color.White
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = Color(0xFF6750A4)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                viewModel.translate("quotations"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray
                            )
                            Text(
                                "$quotationCount files",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1C1B1F)
                            )
                        }
                    }
                }
            }

            // SEARCH BAR SECTION
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search number or client...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search icon") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_bar"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // FILTER HORIZONTAL ROW SECTION
            item {
                ScrollableTabRow(
                    selectedTabIndex = selectedFilterIndex,
                    edgePadding = 0.dp,
                    indicator = {},
                    divider = {},
                    modifier = Modifier.fillMaxWidth()
                ) {
                    filterOptions.forEachIndexed { index, title ->
                        FilterChip(
                            selected = selectedFilterIndex == index,
                            onClick = { selectedFilterIndex = index },
                            label = { Text(title) },
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .testTag("filter_chip_$index"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }

            // EMPTY STATE / LIST SECTION
            if (filteredInvoices.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ReceiptLong,
                            contentDescription = "Empty",
                            modifier = Modifier.size(72.dp),
                            tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "No invoices found",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Tap the action buttons below to register new papers.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.padding(horizontal = 32.dp)
                        )
                    }
                }
            } else {
                items(filteredInvoices, key = { it.id }) { invoice ->
                    InvoiceCard(
                        invoice = invoice,
                        onCardClick = { viewModel.navigateTo(UiScreen.ViewInvoiceDetail(invoice.id)) },
                        onShareClick = { viewModel.shareInvoiceGeneral(context, invoice) },
                        onWhatsAppClick = { viewModel.sendInvoiceWhatsAppDirect(context, invoice) },
                        onDeleteClick = { viewModel.deleteInvoice(invoice.id) },
                        currencyFormat = currencyFormat
                    )
                }
            }
        }
    }
}

@Composable
fun InvoiceCard(
    invoice: Invoice,
    onCardClick: () -> Unit,
    onShareClick: () -> Unit,
    onWhatsAppClick: () -> Unit,
    onDeleteClick: () -> Unit,
    currencyFormat: NumberFormat
) {
    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Document?") },
            text = { Text("Are you sure you want to permanently delete document ${invoice.invoiceNumber}? This action is irreversible.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteClick()
                        showDeleteDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardClick() }
            .testTag("invoice_card_${invoice.invoiceNumber}"),
        shape = RoundedCornerShape(24.dp), // rounded-3xl
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF1F5F9)), // border-slate-100 equivalent
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
        ) {
            // Header Row: Invoice ID & Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (invoice.isQuotation) Icons.Default.Description else Icons.Default.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = invoice.invoiceNumber,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                
                // Status Badge
                val containerColor: Color
                val contentColor: Color
                if (invoice.isQuotation) {
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                } else if (invoice.isPaid) {
                    containerColor = Color(0xFFE8F5E9) // soft green
                    contentColor = Color(0xFF2E7D32)
                } else {
                    containerColor = Color(0xFFFFF3E0) // soft yellow
                    contentColor = Color(0xFFE65100)
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(containerColor)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = invoice.statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Body: Client & Items count
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = invoice.clientName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (invoice.clientCompany.isNotBlank()) {
                        Text(
                            text = invoice.clientCompany,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Date: ${dateFormat.format(Date(invoice.date))} • ${invoice.items.size} line items",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Pricing total
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Total Due",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = currencyFormat.format(invoice.grandTotal),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
            Spacer(modifier = Modifier.height(8.dp))

            // Footer Quick Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Delete button
                IconButton(
                    onClick = { showDeleteDialog = true },
                    colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.error.copy(alpha = 0.7f))
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete invoice"
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // General share
                    IconButton(
                        onClick = onShareClick,
                        colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share details"
                        )
                    }

                    // Direct WhatsApp share
                    Button(
                        onClick = onWhatsAppClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF25D366), // Official WhatsApp brand green
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(50.dp) // rounded-full pill shape
                    ) {
                        Icon(
                            imageVector = Icons.Default.SendToMobile,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Share WhatsApp",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
