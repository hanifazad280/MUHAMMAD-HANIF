package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.example.data.AppDatabase
import com.example.data.AppRepository
import com.example.ui.screens.ClientScreen
import com.example.ui.screens.CreateInvoiceScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.InvoiceDetailScreen
import com.example.ui.screens.ItemCatalogScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.InvoiceViewModel
import com.example.viewmodel.InvoiceViewModelFactory
import com.example.viewmodel.UiScreen

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: InvoiceViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Edge-to-edge padding mandate
        enableEdgeToEdge()

        // Initialize SQLite local storage engine components
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = AppRepository(
            clientDao = database.clientDao(),
            storedItemDao = database.storedItemDao(),
            invoiceDao = database.invoiceDao()
        )
        
        // Setup ViewModel
        val factory = InvoiceViewModelFactory(repository, applicationContext)
        viewModel = ViewModelProvider(this, factory)[InvoiceViewModel::class.java]

        // Parse any incoming deep link intent
        handleDeepLink(intent, viewModel)

        setContent {
            MyApplicationTheme {
                val currentScreen by viewModel.currentScreenState.collectAsState()
                val isLoggedIn by viewModel.isLoggedIn.collectAsState()
                val errorMessage by viewModel.errorMessage.collectAsState()
                val snackbarHostState = remember { SnackbarHostState() }

                // Auto slide error messages in primary Snackbar host
                LaunchedEffect(errorMessage) {
                    errorMessage?.let { errorMsg ->
                        snackbarHostState.showSnackbar(
                            message = errorMsg,
                            actionLabel = "OK",
                            duration = SnackbarDuration.Short
                        )
                        viewModel.clearError()
                    }
                }

                if (!isLoggedIn) {
                    LoginScreen(
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    // Determine whether to display the bottom navigation bar (Hide when editing or observing A4 details)
                    val showBottomBar = currentScreen is UiScreen.Dashboard || 
                                         currentScreen is UiScreen.Clients || 
                                         currentScreen is UiScreen.StoredItems ||
                                         currentScreen is UiScreen.Reports ||
                                         currentScreen is UiScreen.Settings

                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        bottomBar = {
                            if (showBottomBar) {
                                NavigationBar {
                                    NavigationBarItem(
                                        selected = currentScreen is UiScreen.Dashboard,
                                        onClick = { viewModel.navigateTo(UiScreen.Dashboard) },
                                        icon = { Icon(Icons.Default.ReceiptLong, contentDescription = "Invoices dashboard") },
                                        label = { Text(viewModel.translate("billing_tab")) }
                                    )
                                    NavigationBarItem(
                                        selected = currentScreen is UiScreen.Clients,
                                        onClick = { viewModel.navigateTo(UiScreen.Clients) },
                                        icon = { Icon(Icons.Default.People, contentDescription = "Active client profiles") },
                                        label = { Text(viewModel.translate("clients_tab")) }
                                    )
                                    NavigationBarItem(
                                        selected = currentScreen is UiScreen.StoredItems,
                                        onClick = { viewModel.navigateTo(UiScreen.StoredItems) },
                                        icon = { Icon(Icons.Default.Inventory2, contentDescription = "Product catalog storage") },
                                        label = { Text(viewModel.translate("catalog_tab")) }
                                    )
                                    NavigationBarItem(
                                        selected = currentScreen is UiScreen.Reports,
                                        onClick = { viewModel.navigateTo(UiScreen.Reports) },
                                        icon = { Icon(Icons.Default.Assessment, contentDescription = "Analytics and Reports") },
                                        label = { Text(viewModel.translate("reports_tab")) }
                                    )
                                    NavigationBarItem(
                                        selected = currentScreen is UiScreen.Settings,
                                        onClick = { viewModel.navigateTo(UiScreen.Settings) },
                                        icon = { Icon(Icons.Default.Settings, contentDescription = "System setup settings") },
                                        label = { Text(viewModel.translate("settings_tab")) }
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        // Navigation routing container
                        Surface(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    bottom = if (showBottomBar) innerPadding.calculateBottomPadding() else 0.dp
                                ),
                            color = MaterialTheme.colorScheme.background
                        ) {
                            when (val screen = currentScreen) {
                                is UiScreen.Dashboard -> {
                                    DashboardScreen(
                                        viewModel = viewModel,
                                        modifier = Modifier.padding(top = innerPadding.calculateTopPadding())
                                    )
                                }
                                is UiScreen.Clients -> {
                                    ClientScreen(
                                        viewModel = viewModel,
                                        modifier = Modifier.padding(top = innerPadding.calculateTopPadding())
                                    )
                                }
                                is UiScreen.StoredItems -> {
                                    ItemCatalogScreen(
                                        viewModel = viewModel,
                                        modifier = Modifier.padding(top = innerPadding.calculateTopPadding())
                                    )
                                }
                                is UiScreen.Reports -> {
                                    ReportsScreen(
                                        viewModel = viewModel,
                                        modifier = Modifier.padding(top = innerPadding.calculateTopPadding())
                                    )
                                }
                                is UiScreen.Settings -> {
                                    SettingsScreen(
                                        viewModel = viewModel,
                                        modifier = Modifier.padding(top = innerPadding.calculateTopPadding())
                                    )
                                }
                                is UiScreen.CreateInvoice -> {
                                    CreateInvoiceScreen(
                                        viewModel = viewModel,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                is UiScreen.ViewInvoiceDetail -> {
                                    InvoiceDetailScreen(
                                        viewModel = viewModel,
                                        invoiceId = screen.invoiceId,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (::viewModel.isInitialized) {
            handleDeepLink(intent, viewModel)
        }
    }

    private fun handleDeepLink(intent: android.content.Intent?, viewModel: InvoiceViewModel) {
        val data: android.net.Uri? = intent?.data
        if (data != null) {
            val idStr = data.getQueryParameter("id")
            if (idStr != null) {
                val id = idStr.toIntOrNull()
                if (id != null) {
                    val targetScreen = UiScreen.ViewInvoiceDetail(id)
                    if (viewModel.isLoggedIn.value) {
                        viewModel.navigateTo(targetScreen)
                    } else {
                        viewModel.pendingDeepLinkScreen = targetScreen
                    }
                }
            }
        }
    }
}
