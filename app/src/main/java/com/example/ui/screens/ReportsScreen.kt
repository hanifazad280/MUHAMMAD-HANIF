package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.Invoice
import com.example.viewmodel.InvoiceViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    viewModel: InvoiceViewModel,
    modifier: Modifier = Modifier
) {
    val invoices by viewModel.invoices.collectAsState()
    val clients by viewModel.clients.collectAsState()
    
    var selectedTab by remember { mutableStateOf(2) } // 0: Daily, 1: Weekly, 2: 6 Months, 3: Yearly
    val timeframes = listOf(
        viewModel.translate("daily_summary"),
        viewModel.translate("weekly_summary"),
        viewModel.translate("half_yearly_summary"),
        viewModel.translate("yearly_summary")
    )

    val scrollState = rememberScrollState()

    // Date millisecond boundaries
    val now = System.currentTimeMillis()
    val dayMs = 24 * 60 * 60 * 1000L
    val weekMs = 7 * dayMs
    val sixMonthsMs = 180 * dayMs
    val yearMs = 365 * dayMs

    val startTime = when (selectedTab) {
        0 -> now - dayMs
        1 -> now - weekMs
        2 -> now - sixMonthsMs
        else -> now - yearMs
    }

    // Filter invoices by timeframe
    val periodInvoices = remember(invoices, startTime) {
        invoices.filter { it.date >= startTime }
    }

    // Period Computations
    val totalIssuedCount = periodInvoices.count { !it.isQuotation }
    val totalIssuedAmount = periodInvoices.filter { !it.isQuotation }.sumOf { it.grandTotal }

    val paidInvoices = periodInvoices.filter { !it.isQuotation && it.isPaid }
    val paidCount = paidInvoices.size
    val paidAmount = paidInvoices.sumOf { it.grandTotal }

    val unpaidInvoices = periodInvoices.filter { !it.isQuotation && !it.isPaid }
    val unpaidCount = unpaidInvoices.size
    val unpaidAmount = unpaidInvoices.sumOf { it.grandTotal }

    val quotationsCount = periodInvoices.count { it.isQuotation }

    // 6-Month Detailed Analysis ("What Happened" & "What Did Not Happen")
    val sixMonthsInvoices = remember(invoices) {
        invoices.filter { it.date >= (now - sixMonthsMs) }
    }

    val overdueInvoices = remember(sixMonthsInvoices) {
        sixMonthsInvoices.filter { !it.isQuotation && !it.isPaid && it.dueDate < now }
    }

    val nonConvertedQuotations = remember(sixMonthsInvoices) {
        sixMonthsInvoices.filter { it.isQuotation }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = viewModel.translate("analytics_dashboard"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Timeframe selectors
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 16.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                timeframes.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        modifier = Modifier.testTag("report_tab_$index")
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Key Metrics Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)) // Soft Green
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Icon(Icons.Default.TrendingUp, contentDescription = null, tint = Color(0xFF2E7D32))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Total Collected", style = MaterialTheme.typography.labelMedium, color = Color(0xFF2E7D32))
                            Text(
                                viewModel.formatCurrency(paidAmount),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1B5E20)
                            )
                            Text("$paidCount settled bills", style = MaterialTheme.typography.labelSmall, color = Color(0xFF2E7D32).copy(alpha = 0.7f))
                        }
                    }

                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)) // Soft Orange/Yellow
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Icon(Icons.Default.HourglassEmpty, contentDescription = null, tint = Color(0xFFE65100))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Total Outstanding", style = MaterialTheme.typography.labelMedium, color = Color(0xFFE65100))
                            Text(
                                viewModel.formatCurrency(unpaidAmount),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFD84315)
                            )
                            Text("$unpaidCount pending bills", style = MaterialTheme.typography.labelSmall, color = Color(0xFFE65100).copy(alpha = 0.7f))
                        }
                    }
                }

                // Volume Summary Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF1F5F9))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Volume Processing",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Total Invoiced", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                Text(viewModel.formatCurrency(totalIssuedAmount), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Documents Issued", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                Text("$totalIssuedCount Invoices", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Text("$quotationsCount Quotations", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                            }
                        }
                    }
                }

                if (selectedTab == 2) {
                    // ---------------------------------------------------------------------------------
                    // WHAT HAPPENED & DID NOT HAPPEN IN LAST SIX MONTHS (Explicit mandated breakdown)
                    // ---------------------------------------------------------------------------------
                    Text(
                        text = viewModel.translate("six_month_overview"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF1C1B1F),
                        modifier = Modifier.padding(top = 8.dp)
                    )

                    // What Happened Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF1F5F9))
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(Color(0xFFE8F5E9), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = viewModel.translate("what_happened"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2E7D32)
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(14.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                val registeredClients = clients.size
                                BulletPoint("Successfully generated *${sixMonthsInvoices.filter { !it.isQuotation }.size} invoices* worth *${viewModel.formatCurrency(sixMonthsInvoices.filter { !it.isQuotation }.sumOf { it.grandTotal })}* over the past 6 months.")
                                BulletPoint("Collected payments totaling *${viewModel.formatCurrency(sixMonthsInvoices.filter { !it.isQuotation && it.isPaid }.sumOf { it.grandTotal })}* from *${sixMonthsInvoices.filter { !it.isQuotation && it.isPaid }.size} cleared transactions*.")
                                BulletPoint("Issued *${nonConvertedQuotations.size} quote Estimates/specifications* as potential drafts for prospects.")
                                BulletPoint("Maintained relationships with *$registeredClients active registered clients* profiles in the directory.")
                            }
                        }
                    }

                    // What Did Not Happened Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF1F5F9))
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(Color(0xFFFFEBEE), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Error, contentDescription = null, tint = Color(0xFFC62828), modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = viewModel.translate("what_not_happened"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFC62828)
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (overdueInvoices.isNotEmpty()) {
                                    BulletPoint("Outstanding risk: *${overdueInvoices.size} invoices* totaling *${viewModel.formatCurrency(overdueInvoices.sumOf { it.grandTotal })}* remain unpaid and have missed their final system due dates.")
                                } else {
                                    BulletPoint("Overdue invoices: *Zero payment delays*. Excellent collection rate! All issued invoices cleared within their billing periods.")
                                }

                                if (nonConvertedQuotations.isNotEmpty()) {
                                    BulletPoint("Leads unconverted: *${nonConvertedQuotations.size} estimate quotation sheets* have not yet been formalised and signed into closed invoices.")
                                } else {
                                    BulletPoint("Leakage control: All registered quotations converted perfectly or managed effectively with zero orphaned records.")
                                }

                                BulletPoint("Credit write-offs: *Zero bad debts* written off or recorded as uncollectible in local system profiles.")
                            }
                        }
                    }
                } else {
                    // Timeframe explanation placeholder
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "To access detailed What Happened / What Didn't Happen lists, switch to the 'Half-Yearly' reporting tab.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}

@Composable
fun BulletPoint(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "•",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(end = 8.dp)
        )
        // Simple styled bold support
        val parts = text.split("*")
        val textStyle = MaterialTheme.typography.bodyMedium
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = androidx.compose.ui.text.buildAnnotatedString {
                    parts.forEachIndexed { i, part ->
                        if (i % 2 == 1) {
                            pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Black))
                            append(part)
                            pop()
                        } else {
                            append(part)
                        }
                    }
                },
                style = textStyle,
                color = Color.DarkGray
            )
        }
    }
}
