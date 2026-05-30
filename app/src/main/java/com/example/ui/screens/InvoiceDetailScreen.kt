package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.Invoice
import com.example.viewmodel.InvoiceViewModel
import com.example.viewmodel.UiScreen
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.common.BitMatrix

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceDetailScreen(
    viewModel: InvoiceViewModel,
    invoiceId: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val invoices by viewModel.invoices.collectAsState()
    val currentCompanyName by viewModel.companyName.collectAsState()
    val currentCompanyLogo by viewModel.companyLogo.collectAsState()
    
    // Retrieve invoice by safe state
    val invoice = remember(invoices, invoiceId) {
        invoices.find { it.id == invoiceId }
    }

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
    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }

    if (invoice == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Invoice Details") },
                    navigationIcon = {
                        IconButton(onClick = { viewModel.navigateTo(UiScreen.Dashboard) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back home")
                        }
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Error: Invoice reference not found.")
            }
        }
        return
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Document Viewer", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(UiScreen.Dashboard) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Go back")
                    }
                },
                actions = {
                    // Edit Invoice button (Navigate to Create screen with existing id)
                    IconButton(
                        onClick = { viewModel.navigateTo(UiScreen.CreateInvoice(isQuotation = invoice.isQuotation, existingInvoiceId = invoice.id)) },
                        modifier = Modifier.testTag("edit_invoice_icon_button")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Amend document details")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // SCROLLABLE RECEIPT CANVAS
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                // STATUS BOX NOTIFICATION CARD
                item {
                    val statusText: String
                    val statusColor: Color
                    val containerColor: Color
                    val statusIcon: androidx.compose.ui.graphics.vector.ImageVector

                    if (invoice.isQuotation) {
                        statusText = "Quotation Draft (Estimate)"
                        statusColor = MaterialTheme.colorScheme.secondary
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                        statusIcon = Icons.Default.Description
                    } else if (invoice.isPaid) {
                        statusText = "Settled (Paid Receipt)"
                        statusColor = Color(0xFF2E7D32)
                        containerColor = Color(0xFFE8F5E9)
                        statusIcon = Icons.Default.CheckCircle
                    } else {
                        statusText = "Unresolved (Awaiting Payment)"
                        statusColor = Color(0xFFE65100)
                        containerColor = Color(0xFFFFF3E0)
                        statusIcon = Icons.Default.Schedule
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp)) // rounded-3xl
                            .background(containerColor)
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor
                                )
                                Text(
                                    text = if (invoice.isQuotation) "Prices estimated. Reference purposes only." 
                                           else if (invoice.isPaid) "This invoice has been recorded as settled." 
                                           else "Awaiting bank remittance from the client.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = statusColor.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }

                // PAPER BILL CANVAS
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("digital_paper_canvas"),
                        shape = RoundedCornerShape(24.dp), // rounded-3xl
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)), // slate-100 border
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            // Virtual header branding
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Elegant company branding logo icon
                                    Card(
                                        modifier = Modifier.size(44.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color.White),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (currentCompanyLogo == "business_star") {
                                                Icon(
                                                    imageVector = androidx.compose.material.icons.Icons.Default.Stars,
                                                    contentDescription = "Star logo branding",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                            } else if (currentCompanyLogo == "enterprise_build") {
                                                Icon(
                                                    imageVector = androidx.compose.material.icons.Icons.Default.Business,
                                                    contentDescription = "Business logo branding",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                            } else if (currentCompanyLogo == "tech_grid") {
                                                Icon(
                                                    imageVector = androidx.compose.material.icons.Icons.Default.Apps,
                                                    contentDescription = "Grid logo branding",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                            } else {
                                                Image(
                                                    painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.invoice_logo),
                                                    contentDescription = "Invoice logo branding",
                                                    modifier = Modifier.size(36.dp),
                                                    contentScale = androidx.compose.ui.layout.ContentScale.Fit
                                                )
                                            }
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = currentCompanyName.uppercase(Locale.getDefault()),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Black,
                                            fontFamily = FontFamily.Monospace,
                                            color = Color.DarkGray
                                        )
                                        Text(
                                            text = if (invoice.isQuotation) "PRICE ESTIMATE" else "PAYMENT REQUEST",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = Color.Gray
                                        )
                                    }
                                }
                                
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "DOC NO:",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        color = Color.Gray
                                    )
                                    Text(
                                        text = invoice.invoiceNumber,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f), thickness = 2.dp)
                            Spacer(modifier = Modifier.height(16.dp))

                            // Billing / Document Spec Columns
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                // BILLED TO column
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "CLIENT RECIPIENT:",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Gray,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = invoice.clientName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black
                                    )
                                    if (invoice.clientCompany.isNotBlank()) {
                                        Text(
                                            text = invoice.clientCompany,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.DarkGray
                                        )
                                    }
                                    if (invoice.clientPhone.isNotBlank()) {
                                        Text(
                                            text = "Tel: ${invoice.clientPhone}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.Gray
                                        )
                                    }
                                    if (invoice.clientEmail.isNotBlank()) {
                                        Text(
                                            text = invoice.clientEmail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.Gray
                                        )
                                    }
                                    if (invoice.clientAddress.isNotBlank()) {
                                        Text(
                                            text = invoice.clientAddress,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.DarkGray,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }
                                }

                                // DATE METADATA column
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(
                                        text = "ISSUE DATE:",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Gray,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = dateFormat.format(Date(invoice.date)),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.Black
                                    )

                                    if (!invoice.isQuotation) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "PAYMENT DUE:",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.Gray,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Text(
                                            text = dateFormat.format(Date(invoice.dueDate)),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFFC62828)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            // ITEMIZATION TABLE HEADERS
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFF5F5F5))
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = "ITEM DESCRIPTION",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.DarkGray,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.weight(1.8f)
                                )
                                Text(
                                    text = "QTY / UNIT",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.DarkGray,
                                    fontFamily = FontFamily.Monospace,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "TOTAL",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.DarkGray,
                                    fontFamily = FontFamily.Monospace,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // TABLE ROW ITEMS
                            invoice.items.forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1.8f)) {
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.Black
                                        )
                                    }
                                    
                                    Text(
                                        text = "${item.quantity} ${item.unit}\n@ ${currencyFormat.format(item.unitPrice)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.DarkGray,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f)
                                    )

                                    Text(
                                        text = currencyFormat.format(item.total),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                HorizontalDivider(color = Color.LightGray.copy(alpha = 0.3f))
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // TOTALS BREAKDOWN COLUMN
                            Column(
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .width(220.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Subtotal:", style = MaterialTheme.typography.bodySmall, color = Color.Gray, fontFamily = FontFamily.Monospace)
                                    Text(currencyFormat.format(invoice.subtotal), style = MaterialTheme.typography.bodySmall, color = Color.Black, fontWeight = FontWeight.SemiBold)
                                }

                                if (invoice.taxPercentage > 0) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Tax (${invoice.taxPercentage}%):", style = MaterialTheme.typography.bodySmall, color = Color.Gray, fontFamily = FontFamily.Monospace)
                                        Text(currencyFormat.format(invoice.taxAmount), style = MaterialTheme.typography.bodySmall, color = Color.Black, fontWeight = FontWeight.SemiBold)
                                    }
                                }

                                if (invoice.discountAmount > 0) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Discount:", style = MaterialTheme.typography.bodySmall, color = Color.Gray, fontFamily = FontFamily.Monospace)
                                        Text("-${currencyFormat.format(invoice.discountAmount)}", style = MaterialTheme.typography.bodySmall, color = Color(0xFFC62828), fontWeight = FontWeight.SemiBold)
                                    }
                                }

                                HorizontalDivider(color = Color.Black.copy(alpha = 0.15f))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "GRAND TOTAL:",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = currencyFormat.format(invoice.grandTotal),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            // Notes display footing
                            if (invoice.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(24.dp))
                                Text(
                                    text = "MEMO & REMITTANCE TERMS:",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Gray,
                                    fontFamily = FontFamily.Monospace
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                invoice.notes.split('\n').forEach { paragraph ->
                                    if (paragraph.isNotBlank()) {
                                        Text(
                                            text = paragraph.trim(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.DarkGray,
                                            fontWeight = FontWeight.Normal,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // SECURE QR PAYMENT CARD MODULE
                item {
                    PaymentQrCodeSection(
                        invoice = invoice,
                        currencyFormat = currencyFormat,
                        context = context
                    )
                }
            }

            // PRIMARY FIXED BUTTON CONTROLLER SHEET (STAYS FIXED AT THE SCREEN BOTTOM)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp), // rounded-3xl top
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Main share row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // General share
                        OutlinedButton(
                            onClick = { viewModel.shareInvoiceGeneral(context, invoice) },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("general_share_btn"),
                            shape = RoundedCornerShape(50.dp) // rounded-full pill shape
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share Raw")
                        }

                        // WhatsApp Direct share
                        Button(
                            onClick = { viewModel.sendInvoiceWhatsAppDirect(context, invoice) },
                            modifier = Modifier
                                .weight(2f)
                                .height(50.dp)
                                .testTag("whatsapp_share_btn"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF25D366), // WhatsApp brand color
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(50.dp) // rounded-full pill shape
                        ) {
                            Icon(Icons.Default.SendToMobile, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Dispatch WhatsApp",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Payment toggle action (Only if it's an Invoice, not a Quotation)
                    if (!invoice.isQuotation) {
                        Button(
                            onClick = { viewModel.toggleInvoicePaidStatus(invoice) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("toggle_payment_btn"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (invoice.isPaid) MaterialTheme.colorScheme.errorContainer 
                                                 else MaterialTheme.colorScheme.primaryContainer,
                                contentColor = if (invoice.isPaid) MaterialTheme.colorScheme.onErrorContainer 
                                               else MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            shape = RoundedCornerShape(50.dp) // rounded-full pill shape
                        ) {
                            Icon(
                                imageVector = if (invoice.isPaid) Icons.Default.CancelPresentation else Icons.Default.CheckCircleOutline,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (invoice.isPaid) "Mark as OUTSTANDING (Unpaid)" else "Mark as COMPLETE (Settled)",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

fun generateQrCodeBitmap(text: String, sizePx: Int = 350, tintColor: Int = 0xFF1C1B1F.toInt()): Bitmap? {
    if (text.isBlank()) return null
    return try {
        val qrCodeWriter = QRCodeWriter()
        val bitMatrix: BitMatrix = qrCodeWriter.encode(
            text,
            BarcodeFormat.QR_CODE,
            sizePx,
            sizePx
        )
        val width = bitMatrix.width
        val height = bitMatrix.height
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        for (x in 0 until width) {
            for (y in 0 until height) {
                bitmap.setPixel(x, y, if (bitMatrix.get(x, y)) tintColor else 0xFFFFFFFF.toInt())
            }
        }
        bitmap
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

@Composable
fun PaymentQrCodeSection(
    invoice: Invoice,
    currencyFormat: NumberFormat,
    context: android.content.Context
) {
    var qrMode by remember { mutableStateOf("app_link") } // "app_link", "text", or "link"
    var customPaymentUrl by remember { mutableStateOf("") }
    
    // Default dynamic shared URL
    val deepLinkUrl = remember(invoice) {
        "https://ais-pre-drdeoyakqriurjlq264zph-836037796226.asia-southeast1.run.app/invoice?id=${invoice.id}"
    }

    // Default text payload
    val defaultPaymentText = remember(invoice) {
        val notesText = if (invoice.notes.isNotBlank()) "\nNotes/Bank:\n${invoice.notes}" else ""
        "Invoice Number: #${invoice.invoiceNumber}\n" +
        "Billed To: ${invoice.clientName}\n" +
        "Amount Due: ${currencyFormat.format(invoice.grandTotal)}\n" +
        notesText
    }
    
    val paymentInstructionsText = when (qrMode) {
        "app_link" -> deepLinkUrl
        "link" -> if (customPaymentUrl.isNotBlank()) customPaymentUrl else deepLinkUrl
        else -> defaultPaymentText
    }
    
    val qrBitmap = remember(paymentInstructionsText) {
        generateQrCodeBitmap(paymentInstructionsText)
    }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("payment_qr_code_card"),
            shape = RoundedCornerShape(24.dp), // rounded-3xl
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)), // slate-100 border
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.QrCode2,
                        contentDescription = "QR Code",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (invoice.isQuotation) "Specs Quick Scan" else "Pay Desk",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1C1B1F)
                    )
                }
                
                // Status Badge
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = if (invoice.isPaid) Color(0xFFE8F5E9) else Color(0xFFFFF3E0),
                    modifier = Modifier.height(26.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (invoice.isQuotation) "ESTIMATE" else if (invoice.isPaid) "PAID" else "OUTSTANDING",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (invoice.isPaid) Color(0xFF2E7D32) else Color(0xFFE65100)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = Color.LightGray.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(14.dp))
            
            // Mode Selectors (3 choices: App Link, Standard Summary, Custom Payment Gateway)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF1F5F9), RoundedCornerShape(50.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // File/App Link Tab
                Box(
                    modifier = Modifier
                        .weight(1.2f)
                        .clip(RoundedCornerShape(50.dp))
                        .background(if (qrMode == "app_link") Color.White else Color.Transparent)
                        .clickable { qrMode = "app_link" }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "File Link QR",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (qrMode == "app_link") MaterialTheme.colorScheme.primary else Color.Gray
                    )
                }

                // Info Text Tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50.dp))
                        .background(if (qrMode == "text") Color.White else Color.Transparent)
                        .clickable { qrMode = "text" }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Text Info",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (qrMode == "text") MaterialTheme.colorScheme.primary else Color.Gray
                    )
                }
                
                // URL Link Tab
                Box(
                    modifier = Modifier
                        .weight(1.2f)
                        .clip(RoundedCornerShape(50.dp))
                        .background(if (qrMode == "link") Color.White else Color.Transparent)
                        .clickable { qrMode = "link" }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Custom Link",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (qrMode == "link") MaterialTheme.colorScheme.primary else Color.Gray
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Link Input Field if mode is "link"
            if (qrMode == "link") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (invoice.isQuotation) "Enter optional documentation spec URL / dynamic catalog link:" else "Enter payment handle / UPI / bank gateway link:",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.DarkGray,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = customPaymentUrl,
                        onValueChange = { customPaymentUrl = it },
                        placeholder = { Text(if (invoice.isQuotation) "e.g. https://mycatalog.com/spec..." else "e.g. upi://pay?pa=my@upi or https://paypal.me/...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("custom_qr_link_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color.LightGray
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
            
            // THE QR ENVELOPE / DISPLAY BOX
            Box(
                modifier = Modifier
                    .size(220.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFF8FAFC))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                if (qrBitmap != null) {
                    Box(modifier = Modifier.size(200.dp)) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "Payment QR Code scanner",
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("generated_payment_qr_image")
                        )
                        
                        // PAID Settle Watermark / Overlay Stamp
                        if (invoice.isPaid && !invoice.isQuotation) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.White.copy(alpha = 0.85f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Settled Stamp",
                                        tint = Color(0xFF2E7D32),
                                        modifier = Modifier.size(64.dp)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "PAID & SETTLED",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Black,
                                        color = Color(0xFF2E7D32)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Type content to generate QR Code",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(14.dp))
            
            // Payment instructions text summary or payload
            Text(
                text = when (qrMode) {
                    "app_link" -> "Scanning this QR link opens this invoice file instantly:"
                    "link" -> "Scanning this link launches the custom billing route:"
                    else -> if (invoice.isQuotation) "Scan to access document particulars:" else "Scan with bank or scanner to remit total:"
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.Gray
            )
            
            Text(
                text = paymentInstructionsText,
                style = MaterialTheme.typography.bodySmall,
                color = Color.DarkGray,
                fontWeight = FontWeight.Light,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // ACTION BUTTONS FOR THE QR BLOCK
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
                
                OutlinedButton(
                    onClick = {
                        val annotatedString = androidx.compose.ui.text.buildAnnotatedString { append(paymentInstructionsText) }
                        clipboardManager.setText(annotatedString)
                        android.widget.Toast.makeText(context, "Instructions copied to clipboard!", android.widget.Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("copy_qr_instructions_btn"),
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy Instructions",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy Details", style = MaterialTheme.typography.bodySmall)
                }
                
                // Share QR Intent (Share payment instructions context directly)
                Button(
                    onClick = {
                        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(android.content.Intent.EXTRA_SUBJECT, if (invoice.isQuotation) "Document Spec - Doc #${invoice.invoiceNumber}" else "Payment Instructions - Doc #${invoice.invoiceNumber}")
                            putExtra(android.content.Intent.EXTRA_TEXT, paymentInstructionsText)
                        }
                        context.startActivity(android.content.Intent.createChooser(intent, "Share particulars"))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("share_qr_instructions_btn"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share Particulars",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share Info", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
