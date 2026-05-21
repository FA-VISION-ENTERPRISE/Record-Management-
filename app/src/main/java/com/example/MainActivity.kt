package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.CustomerDue
import com.example.data.Product
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.BusinessViewModel
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainAppScreen()
            }
        }
    }
}

enum class ProkipTab(val title: String, val icon: ImageVector) {
    DASHBOARD("KPIs", Icons.Default.Home),
    POS("POS Register", Icons.Default.ShoppingCart),
    INVENTORY("Inventory", Icons.Default.List),
    ACCOUNTING("Bookkeeping", Icons.Default.Refresh),
    CRM("CRM / Debt", Icons.Default.Person),
    AI_COACH("Prokip AI", Icons.Default.Star)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen() {
    val viewModel: BusinessViewModel = viewModel()
    var currentTab by remember { mutableStateOf(ProkipTab.DASHBOARD) }

    // Collect variables reactively from ViewModel
    val products by viewModel.products.collectAsState()
    val sales by viewModel.sales.collectAsState()
    val expenses by viewModel.expenses.collectAsState()
    val customers by viewModel.customers.collectAsState()

    val totalRevenue by viewModel.totalRevenue.collectAsState()
    val netProfit by viewModel.netOperatingProfit.collectAsState()
    val totalExpenses by viewModel.totalExpenses.collectAsState()
    val lowStockCount by viewModel.lowStockAlertsCount.collectAsState()
    val expiringCount by viewModel.expiringProductsCount.collectAsState()
    val totalReceivables by viewModel.totalReceivablesOutstanding.collectAsState()

    // Dialog sheets states
    var showAddProductDialog by remember { mutableStateOf(false) }
    var showAddExpenseDialog by remember { mutableStateOf(false) }
    var showAddCustomerDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = Color(0xFF6750A4), // PolishPrimary
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = "Vision Logo",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Vision Enterprise",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1D1B20), // PolishTextDark
                                letterSpacing = (-0.5).sp
                            )
                            Text(
                                text = "BUSINESS INTELLIGENCE",
                                fontSize = 10.sp,
                                color = Color(0xFF6750A4), // PolishPrimary
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showResetDialog = true },
                        modifier = Modifier.testTag("reset_data_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset Demo Data",
                            tint = Color(0xFF6750A4)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFFEF7FF) // PolishBgLight
                )
            )
        },
        bottomBar = {
            NavigationBar(
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                containerColor = Color(0xFFF3EDF7), // PolishContainerBg
                tonalElevation = 0.dp
            ) {
                ProkipTab.values().forEach { tab ->
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.title) },
                        label = {
                            Text(
                                text = tab.title,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF1D1B20), // PolishTextDark
                            selectedTextColor = Color(0xFF1D1B20),
                            unselectedIconColor = Color(0xFF1D1B20).copy(alpha = 0.60f),
                            unselectedTextColor = Color(0xFF1D1B20).copy(alpha = 0.60f),
                            indicatorColor = Color(0xFFE8DEF8) // PolishActive
                        )
                    )
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Screen View Routing with elegant Transitions
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                    fadeIn() togetherWith fadeOut()
                },
                label = "tab_navigation"
            ) { targetTab ->
                when (targetTab) {
                    ProkipTab.DASHBOARD -> DashboardScreen(
                        totalRevenue = totalRevenue,
                        netProfit = netProfit,
                        totalExpenses = totalExpenses,
                        lowStockCount = lowStockCount,
                        expiringCount = expiringCount,
                        receivables = totalReceivables,
                        productsCount = products.size,
                        sales = sales,
                        customersCount = customers.size,
                        onNavigateToPOS = { currentTab = ProkipTab.POS },
                        onNavigateToAI = { currentTab = ProkipTab.AI_COACH }
                    )
                    ProkipTab.POS -> PosScreen(
                        viewModel = viewModel,
                        products = products,
                        customers = customers
                    )
                    ProkipTab.INVENTORY -> InventoryScreen(
                        products = products,
                        onAddProduct = { showAddProductDialog = true },
                        onDeleteProduct = { viewModel.deleteProduct(it) }
                    )
                    ProkipTab.ACCOUNTING -> AccountingScreen(
                        sales = sales,
                        expenses = expenses,
                        onAddExpense = { showAddExpenseDialog = true }
                    )
                    ProkipTab.CRM -> CrmScreen(
                        customers = customers,
                        onAddCustomer = { showAddCustomerDialog = true },
                        onDeleteCustomer = { viewModel.removeCustomer(it) }
                    )
                    ProkipTab.AI_COACH -> AiCoachScreen(
                        viewModel = viewModel
                    )
                }
            }

            // Quick Floating Banner for transient state status alerts
            val msg = viewModel.statusMessage
            if (msg.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp, start = 16.dp, end = 16.dp)
                        .fillMaxWidth()
                        .clickable { viewModel.dismissStatus() },
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Info",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = msg,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { viewModel.dismissStatus() },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Modal Add Forms Dialog sheets
    if (showAddProductDialog) {
        AddProductDialog(
            onDismiss = { showAddProductDialog = false },
            onSubmit = { name, cost, sell, cat, stock, unit, expiry, threshold ->
                viewModel.addProduct(name, cost, sell, cat, stock, unit, expiry, threshold)
                showAddProductDialog = false
            }
        )
    }

    if (showAddExpenseDialog) {
        AddExpenseDialog(
            onDismiss = { showAddExpenseDialog = false },
            onSubmit = { cat, amt, desc ->
                viewModel.addExpense(cat, amt, desc)
                showAddExpenseDialog = false
            }
        )
    }

    if (showAddCustomerDialog) {
        AddCustomerDialog(
            onDismiss = { showAddCustomerDialog = false },
            onSubmit = { name, phone, email, startingDebt ->
                viewModel.addCustomer(name, phone, email, startingDebt)
                showAddCustomerDialog = false
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAllDatabase()
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Restore Default Demo Data")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel")
                }
            },
            title = { Text("Reset Business Records?") },
            text = { Text("This will replenish the database directory with default demo goods, sales receipts, and CRM accounts so you can preview the KPI dashboards elegantly.") }
        )
    }
}

// -------------------------------------------------------------
// TAB 1: KPI DASHBOARD SCREEN
// -------------------------------------------------------------
@Composable
fun DashboardScreen(
    totalRevenue: Double,
    netProfit: Double,
    totalExpenses: Double,
    lowStockCount: Int,
    expiringCount: Int,
    receivables: Double,
    productsCount: Int,
    sales: List<com.example.data.Sale>,
    customersCount: Int,
    onNavigateToPOS: () -> Unit,
    onNavigateToAI: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome and Quick Insights Callout
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Business Intelligence",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Real-time metrics for FA Vision",
                        color = Color(0xFF49454F),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Button(
                    onClick = onNavigateToPOS,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(imageVector = Icons.Default.ShoppingCart, contentDescription = "POS")
                    Spacer(Modifier.width(6.dp))
                    Text("POS Sale", fontSize = 13.sp)
                }
            }
        }

        // Financial Dashboard Overview Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Main Revenue Indicator
                KpiPrimaryCard(
                    title = "Total Gross Revenue",
                    value = "₵ " + String.format("%,.2f", totalRevenue),
                    subtitle = "All completed POS checkouts",
                    icon = Icons.Default.ShoppingCart,
                    gradientStart = Color(0xFF0F2642),
                    gradientEnd = Color(0xFF0A2240)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Net Operating Income Card
                    Box(modifier = Modifier.weight(1f)) {
                        KpiSecondaryCard(
                            title = "Net Profit",
                            value = "₵ " + String.format("%,.2f", netProfit),
                            subtitle = "Revenue minus item costs & expenses",
                            colorAccent = if (netProfit >= 0) Color(0xFF34D399) else Color(0xFFF87171),
                            isProfit = netProfit >= 0
                        )
                    }

                    // Total Expenses Card
                    Box(modifier = Modifier.weight(1f)) {
                        KpiSecondaryCard(
                            title = "Expenses",
                            value = "₵ " + String.format("%,.2f", totalExpenses),
                            subtitle = "Salaries, transit, utilities",
                            colorAccent = Color(0xFFEF4444),
                            isProfit = false
                        )
                    }
                }
            }
        }

        // Sales trend timeline custom canvas
        item {
            SimpleSalesLineTrend(sales = sales)
        }

        // Secondary Operations Metrics
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Outstanding accounts receivable card
                Box(modifier = Modifier.weight(1f)) {
                    StatusCircleCard(
                        title = "Outstand Receivables",
                        value = "₵ " + String.format("%,.0f", receivables),
                        subtitle = "Recoverable debt balance",
                        iconColor = Color(0xFFF7B500)
                    )
                }

                // Inventory Alert Indicators Card
                Box(modifier = Modifier.weight(1f)) {
                    StatusCircleCard(
                        title = "Inventory Alerts",
                        value = "$lowStockCount Items",
                        subtitle = "$expiringCount expiring in 60d",
                        iconColor = if (lowStockCount > 0) Color(0xFFEF4444) else Color(0xFF10B981)
                    )
                }
            }
        }

        // Prokip AI Consultant action banner
        item {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToAI() }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Advisor",
                                tint = Color.White
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Get Prokip AI Strategy Guide",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Generate insights on surplus stock and debt recovery options",
                            fontSize = 11.sp,
                            color = Color(0xFF49454F)
                        )
                    }
                    IconButton(onClick = onNavigateToAI) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "Forward Action",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // FAQ Package information derived from exact Prokip Brochure details pages 19-21
        item {
            Text(
                text = "Prokip Premium Service Schemes",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    PackagePricingCard(
                        title = "STANDARD",
                        price = "₵ 900 / yr",
                        renewal = "₵ 450",
                        limits = listOf("2 Users License", "1 Shop Location", "Up to 500 cataloged Goods")
                    )
                }
                item {
                    PackagePricingCard(
                        title = "PREMIUM (Popular)",
                        price = "₵ 1,200 / yr",
                        renewal = "₵ 600",
                        limits = listOf("3 Users License", "2 Shop Locations", "Up to 1500 cataloged Goods")
                    )
                }
                item {
                    PackagePricingCard(
                        title = "ULTIMATE",
                        price = "₵ 1,500 / yr",
                        renewal = "₵ 750",
                        limits = listOf("5 Users License", "3 Shop Locations", "5000 cataloged Goods")
                    )
                }
            }
        }
    }
}

@Composable
fun KpiPrimaryCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    gradientStart: Color,
    gradientEnd: Color
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFFEADDFF) // PolishHeroBg
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    color = Color(0xFF21005D), // PolishHeroText
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Surface(
                    color = Color.White.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(100.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = "Trending",
                            tint = Color(0xFF15803D), // green-700
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "14.2%",
                            color = Color(0xFF166534), // green-800
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                color = Color(0xFF21005D), // PolishHeroText
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = Color(0xFF21005D).copy(alpha = 0.7f),
                fontSize = 11.sp
            )

            // Timeline bar micro chart mockup from the exact HTML
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val mockPercentages = listOf(0.40f, 0.60f, 0.50f, 0.80f, 0.70f, 1.00f, 0.90f)
                mockPercentages.forEachIndexed { idx, pct ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(pct)
                            .background(
                                color = if (idx == 5) Color(0xFF21005D) else Color(0xFF21005D).copy(alpha = 0.15f),
                                shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
                            )
                    )
                }
            }
        }
    }
}

@Composable
fun KpiSecondaryCard(
    title: String,
    value: String,
    subtitle: String,
    colorAccent: Color,
    isProfit: Boolean
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF3EDF7)), // PolishContainerBg
        border = BorderStroke(1.dp, Color(0xFFCAC4D0).copy(alpha = 0.3f)) // PolishBorder
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(
                imageVector = if (isProfit) Icons.Default.CheckCircle else Icons.Default.Person,
                contentDescription = null,
                tint = Color(0xFF6750A4), // PolishPrimary
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                color = Color(0xFF49454F),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                color = Color(0xFF1D1B20), // PolishTextDark
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                overflow = TextOverflow.Ellipsis,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(12.dp))
            // Progress Bar representing efficiency or retention from HTML design spec
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(Color(0xFFE8DEF8), shape = RoundedCornerShape(100.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (isProfit) 0.94f else 0.88f)
                        .fillMaxHeight()
                        .background(Color(0xFF6750A4), shape = RoundedCornerShape(100.dp))
                )
            }
        }
    }
}

@Composable
fun StatusCircleCard(
    title: String,
    value: String,
    subtitle: String,
    iconColor: Color
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF3EDF7)), // PolishContainerBg
        border = BorderStroke(1.dp, Color(0xFFCAC4D0).copy(alpha = 0.3f)) // PolishBorder
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(iconColor)
            )
            Column {
                Text(
                    text = title,
                    color = Color(0xFF49454F),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1D1B20) // PolishTextDark
                )
                Text(
                    text = subtitle,
                    color = Color(0xFF49454F).copy(alpha = 0.8f),
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun PackagePricingCard(
    title: String,
    price: String,
    renewal: String,
    limits: List<String>
) {
    Card(
        modifier = Modifier
            .width(230.dp)
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F2642))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                color = Color(0xFFF7B500),
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = price,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Renewal: GH₵ $renewal /yr",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 10.sp
            )
            Divider(color = Color.White.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 8.dp))
            limits.forEach { lim ->
                Row(
                    modifier = Modifier.padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Active Feature",
                        tint = Color(0xFFF7B500),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = lim,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Interactive Custom Line Trend Canvas
// -------------------------------------------------------------
@Composable
fun SimpleSalesLineTrend(sales: List<com.example.data.Sale>) {
    val itemsToShow = sales.take(5).reversed()
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0A2240))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Weekly POS Sales Flow",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    text = "Ghana Cedis (₵)",
                    color = Color(0xFFF7B500),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

            if (itemsToShow.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No recent sales recorded to display timeline.",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 11.sp
                    )
                }
            } else {
                val maxVolume = itemsToShow.maxOfOrNull { it.totalAmount } ?: 1.0
                val volumeCeil = maxVolume * 1.25

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                ) {
                    val w = size.width
                    val h = size.height

                    val points = itemsToShow.mapIndexed { index, sale ->
                        val px = if (itemsToShow.size > 1) {
                            index * (w / (itemsToShow.size - 1))
                        } else {
                            w / 2f
                        }
                        val relativeRatio = sale.totalAmount / volumeCeil
                        val py = h - (h * relativeRatio.toFloat())
                        px to py
                    }

                    // Draw line path connectors
                    if (points.size > 1) {
                        val path = androidx.compose.ui.graphics.Path().apply {
                            moveTo(points[0].first, points[0].second)
                            for (i in 1 until points.size) {
                                lineTo(points[i].first, points[i].second)
                            }
                        }
                        drawPath(
                            path = path,
                            color = Color(0xFFF7B500),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 5f)
                        )
                    }

                    // Draw individual data nodes
                    points.forEachIndexed { i, (px, py) ->
                        drawCircle(
                            color = Color.White,
                            radius = 10f,
                            center = androidx.compose.ui.geometry.Offset(px, py)
                        )
                        drawCircle(
                            color = Color(0xFFF7B500),
                            radius = 6f,
                            center = androidx.compose.ui.geometry.Offset(px, py)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                // X-Axis transaction labels
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    itemsToShow.forEachIndexed { i, sale ->
                        Text(
                            text = "Tx ${sale.id}",
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 9.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// TAB 2: POINT OF SALE (POS) REGISTER
// -------------------------------------------------------------
@Composable
fun PosScreen(
    viewModel: BusinessViewModel,
    products: List<Product>,
    customers: List<CustomerDue>
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredProducts = products.filter {
        it.name.contains(searchQuery, ignoreCase = true) ||
                it.category.contains(searchQuery, ignoreCase = true)
    }

    // Scrollable layout for dual operations or standard forms
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Point of Sale Register",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        // Quick Search Selector
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search product range or category...") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_pos_input"),
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = Color.Gray.copy(alpha = 0.4f)
            )
        )

        // Horizontal layout for Products selection list in POS
        Text(
            text = "Products in Stock (Tap to add)",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF49454F)
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (filteredProducts.isEmpty()) {
                item {
                    Text(
                        text = "No compatible products in stock matching parameters.",
                        color = Color.Gray,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            } else {
                items(filteredProducts) { prod ->
                    Card(
                        onClick = { viewModel.addToCart(prod, 1.0) },
                        modifier = Modifier
                            .width(160.dp)
                            .testTag("pos_prod_${prod.id}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(0.5.dp, Color.Gray.copy(alpha = 0.2f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = prod.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = prod.category,
                                fontSize = 10.sp,
                                color = Color.Gray
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "₵ " + String.format("%.2f", prod.sellingPrice),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Available: ${prod.stockQuantity.toInt()} ${prod.unitType}",
                                fontSize = 10.sp,
                                color = if (prod.stockQuantity <= prod.lowStockThreshold) Color.Red else Color.DarkGray,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        Divider(color = Color.Gray.copy(alpha = 0.15f))

        // Receipt Cart / Billings Breakdown Column
        Text(
            text = "Current Checkout Bill",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF49454F)
        )

        val cartItems = viewModel.cart.toList()
        if (cartItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "POS Cart is empty. Tap products to add them above.",
                    color = Color.Gray,
                    fontSize = 12.sp
                )
            }
        } else {
            // Display products inside checkout list
            cartItems.forEach { (prod, qty) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = prod.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "₵${prod.sellingPrice} per ${prod.unitType}",
                            fontSize = 10.sp,
                            color = Color.Gray
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = { viewModel.updateCartQuantity(prod, qty - 1) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Text("-", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        }
                        Text(
                            text = qty.toInt().toString(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.width(20.dp),
                            textAlign = TextAlign.Center
                        )
                        IconButton(
                            onClick = { viewModel.updateCartQuantity(prod, qty + 1) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Text("+", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                        IconButton(
                            onClick = { viewModel.removeFromCart(prod) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete",
                                tint = Color.Red,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            val currentTotal = cartItems.sumOf { it.first.sellingPrice * it.second }
            Divider(color = Color.Gray.copy(alpha = 0.1f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Payable Amount:",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    text = "₵ " + String.format("%.2f", currentTotal),
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Options selection section
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Receipt Options & Parameters",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Payment Mode Dropdown Choice
                    Column {
                        Text("Payment Scheme Method:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            listOf("Cash", "MoMo", "Credit (Debt)").forEach { method ->
                                FilterChip(
                                    selected = viewModel.selectedPaymentMethod == method,
                                    onClick = { viewModel.selectedPaymentMethod = method },
                                    label = { Text(method, fontSize = 11.sp) }
                                )
                            }
                        }
                    }

                    // CRM Debtors associate mapping
                    if (viewModel.selectedPaymentMethod == "Credit (Debt)") {
                        Column {
                            Text("Associate CRM Customer Balance:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Red)
                            if (customers.isEmpty()) {
                                Text(
                                    "No custom profiles saved. Add customers first inside 'CRM / Debt' tab.",
                                    color = Color.Red,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            } else {
                                var expandedCustomers by remember { mutableStateOf(false) }
                                TextButton(onClick = { expandedCustomers = !expandedCustomers }) {
                                    Text(
                                        text = viewModel.selectedCustomerForSale?.name ?: "Tap to associate client account ▾",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 13.sp
                                    )
                                }
                                if (expandedCustomers) {
                                    Card(border = BorderStroke(0.5.dp, Color.Gray)) {
                                        customers.forEach { cust ->
                                            DropdownMenuItem(
                                                text = { Text(cust.name + " (" + cust.phone + ")") },
                                                onClick = {
                                                    viewModel.selectedCustomerForSale = cust
                                                    expandedCustomers = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Cashier logging check
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Attendant Cashier:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("Ama (Cashier 1)", "Yaw (Manager)").forEach { c ->
                                FilterChip(
                                    selected = viewModel.cashierName == c,
                                    onClick = { viewModel.cashierName = c },
                                    label = { Text(c, fontSize = 10.sp) }
                                )
                            }
                        }
                    }
                }
            }

            // Checkout Complete button trigger
            Button(
                onClick = { viewModel.processPOSSale() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("process_checkout_btn"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF7B500)),
                enabled = viewModel.selectedPaymentMethod != "Credit (Debt)" || viewModel.selectedCustomerForSale != null
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color.Black
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "RECORD POS SALE RECEIPT",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            TextButton(
                onClick = { viewModel.clearCart() },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("clear_cart_btn")
            ) {
                Text("Dismiss Register Item Cart", color = Color.Gray, fontSize = 12.sp)
            }
        }
    }
}

// -------------------------------------------------------------
// TAB 3: INVENTORY DIRECTORY SCREEN
// -------------------------------------------------------------
@Composable
fun InventoryScreen(
    products: List<Product>,
    onAddProduct: () -> Unit,
    onDeleteProduct: (Product) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val matching = products.filter { it.name.contains(query, ignoreCase = true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Inventory Directory",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${products.size} Products Registered",
                    color = Color.Gray,
                    fontSize = 11.sp
                )
            }
            Button(
                onClick = onAddProduct,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("trigger_add_prod_dialog"),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Item")
                Spacer(modifier = Modifier.width(4.dp))
                Text("New Product", fontSize = 12.sp)
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Query inventory system...") },
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            shape = RoundedCornerShape(12.dp)
        )

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (matching.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No stock items found. Add products to display them.", color = Color.Gray)
                    }
                }
            } else {
                items(matching) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(0.5.dp, Color.Gray.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(14.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = item.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = item.category,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Retail: ₵${item.sellingPrice}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "(Cost: ₵${item.costPrice})",
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))

                                // Stock quantity tracker info
                                val isLowStock = item.stockQuantity <= item.lowStockThreshold
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (isLowStock) Icons.Default.Warning else Icons.Default.Check,
                                        contentDescription = null,
                                        tint = if (isLowStock) Color.Red else Color(0xFF10B981),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Stock: ${item.stockQuantity.toInt()} ${item.unitType} (Alert limit: ${item.lowStockThreshold.toInt()})",
                                        fontSize = 11.sp,
                                        color = if (isLowStock) Color.Red else Color.Black,
                                        fontWeight = if (isLowStock) FontWeight.Bold else FontWeight.Medium
                                    )
                                }

                                if (item.expiryDate != null) {
                                    val daysDiff = ((item.expiryDate - System.currentTimeMillis()) / (24 * 60 * 60 * 1000)).toInt()
                                    Text(
                                        text = if (daysDiff < 0) "Expired! Please remove" else "Expires in: $daysDiff Days",
                                        color = if (daysDiff < 30) Color.Red else Color(0xFFFF9800),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = { onDeleteProduct(item) },
                                modifier = Modifier.testTag("delete_prod_${item.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete Item",
                                    tint = Color.Red.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// TAB 4: ADVANCED ACCOUNTING & BOOKKEEPING SCREEN
// -------------------------------------------------------------
@Composable
fun AccountingScreen(
    sales: List<com.example.data.Sale>,
    expenses: List<com.example.data.Expense>,
    onAddExpense: () -> Unit
) {
    var selectedReportSubTab by remember { mutableStateOf("sales") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Financial Ledger Books",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Dynamic Bookkeeping & Outlay Audit",
                    color = Color.Gray,
                    fontSize = 11.sp
                )
            }
            Button(
                onClick = onAddExpense,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("trigger_add_expense_dialog"),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Expense")
                Spacer(modifier = Modifier.width(4.dp))
                Text("New Expense", fontSize = 12.sp)
            }
        }

        // Selected ledger toggle
        TabRow(
            selectedTabIndex = if (selectedReportSubTab == "sales") 0 else 1,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(
                selected = selectedReportSubTab == "sales",
                onClick = { selectedReportSubTab = "sales" },
                text = { Text("Receipt Sales (${sales.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            )
            Tab(
                selected = selectedReportSubTab == "expenses",
                onClick = { selectedReportSubTab = "expenses" },
                text = { Text("Expenses (${expenses.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (selectedReportSubTab == "sales") {
                if (sales.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(top = 30.dp), contentAlignment = Alignment.Center) {
                            Text("No POS receipts filed yet.", color = Color.Gray)
                        }
                    }
                } else {
                    items(sales) { s ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(0.5.dp, Color.Gray.copy(alpha = 0.2f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Receipt: POS-${s.id}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(s.timestamp)),
                                            color = Color.Gray,
                                            fontSize = 10.sp
                                        )
                                    }
                                    Surface(
                                        color = if (s.paymentMethod == "Credit (Debt)") Color(0xFFFF9800).copy(alpha = 0.1f) else Color(0xFF10B981).copy(alpha = 0.1f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = s.paymentMethod,
                                            fontSize = 10.sp,
                                            color = if (s.paymentMethod == "Credit (Debt)") Color(0xFFFF9800) else Color(0xFF10B981),
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Purchased items: ${s.itemsSummary}",
                                    fontSize = 12.sp,
                                    color = Color.DarkGray
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Customer: ${s.customerName} | Register: ${s.cashierName}",
                                        fontSize = 10.sp,
                                        color = Color.Gray
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = "Profit: ₵${String.format("%.2f", s.profitAmount)}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF10B981)
                                        )
                                        Text(
                                            text = "Total: ₵${String.format("%.2f", s.totalAmount)}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Black,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (expenses.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(top = 30.dp), contentAlignment = Alignment.Center) {
                            Text("No store expenses filed yet.", color = Color.Gray)
                        }
                    }
                } else {
                    items(expenses) { e ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(0.5.dp, Color.Gray.copy(alpha = 0.2f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(14.dp)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = e.category,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(e.timestamp)),
                                            fontSize = 10.sp,
                                            color = Color.Gray
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = e.description,
                                        fontSize = 12.sp,
                                        color = Color.DarkGray
                                    )
                                }
                                Text(
                                    text = "-₵ ${String.format("%.2f", e.amount)}",
                                    color = Color(0xFFEF4444),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// TAB 5: CRM & OUTSTANDING CREDIT DEBTORS SCREEN
// -------------------------------------------------------------
@Composable
fun CrmScreen(
    customers: List<CustomerDue>,
    onAddCustomer: () -> Unit,
    onDeleteCustomer: (Int) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = customers.filter { it.name.contains(query, ignoreCase = true) }

    // Dialog holding debt text summary reminder
    var activeReminderText by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "CRM & Debtors Platform",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${customers.size} Associated accounts on file",
                    color = Color.Gray,
                    fontSize = 11.sp
                )
            }
            Button(
                onClick = onAddCustomer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("trigger_add_customer_dialog"),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Customer")
                Spacer(modifier = Modifier.width(4.dp))
                Text("New Client", fontSize = 12.sp)
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search CRM directory accounts...") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (filtered.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(top = 30.dp), contentAlignment = Alignment.Center) {
                        Text("No client accounts mapped. Run default reset to preview maps.", color = Color.Gray)
                    }
                }
            } else {
                items(filtered) { client ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(0.5.dp, Color.Gray.copy(alpha = 0.2f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = client.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Phone: ${client.phone} | Email: ${client.email}",
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteCustomer(client.id) },
                                    modifier = Modifier.testTag("delete_cust_${client.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete Customer",
                                        tint = Color.Red.copy(alpha = 0.5f)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Outstanding Balance Checked:",
                                        fontSize = 10.sp,
                                        color = Color.Gray
                                    )
                                    Text(
                                        text = "₵ " + String.format("%.2f", client.outstandingBalance),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 16.sp,
                                        color = if (client.outstandingBalance > 0.0) Color(0xFFFF9800) else Color(0xFF10B981)
                                    )
                                }

                                if (client.outstandingBalance > 0.0) {
                                    Button(
                                        onClick = {
                                            // Dynamic reminder calculation matching Prokip payment recovery (Brochure page 13 & 17)
                                            activeReminderText = "Dear ${client.name},\n\nThis is a friendly payment reminder from the Management of FA Vision Enterprise. Your account currently holds an outstanding balance of GH₵ ${String.format("%.2f", client.outstandingBalance)} due from recent POS credit transactions.\n\nKindly process dynamic payment through the website or standard MoMo merchant. Thank you for your continued partnership!"
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2642)),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Send, contentDescription = null, modifier = Modifier.size(12.dp), tint = Color.White)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("RECOVERY CHAT REMINDER", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Surface(
                                        color = Color(0xFF10B981).copy(alpha = 0.1f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "ACCOUNT CLEAR",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF10B981),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal dialogue display for CRM Debt automated text reminder
    if (activeReminderText != null) {
        Dialog(onDismissRequest = { activeReminderText = null }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.padding(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Automated Debt Recovery Message",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFF0A2240)
                    )
                    Text(
                        text = "This simulates the automatic email/SMS workflow feature of the Prokip CRM network module used to recover debts rapidly:",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                    Surface(
                        color = Color.LightGray.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = activeReminderText!!,
                            modifier = Modifier.padding(12.dp),
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                    }
                    Button(
                        onClick = { activeReminderText = null },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Simulate SMS Sent Successfully")
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// TAB 6: PROKIP AI COACH / CONSULTANT SCREEN
// -------------------------------------------------------------
@Composable
fun AiCoachScreen(viewModel: BusinessViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // AI Title Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Prokip AI Advisor",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Intelligent analytical strategy reports",
                    color = Color.Gray,
                    fontSize = 11.sp
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "Gemini Flash Ready",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F2642)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = Color(0xFFF7B500),
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = "Optimize FA Vision Operations",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    text = "By tapping the request button below, Prokip AI Advisor will extract direct real-time KPI aggregates (sales velocity, product profits, operating expense outlays, and total CRM credit debts) from your database files. It compiles and streams actionable business suggestions directly using standard secure server parameters.",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )

                Button(
                    onClick = { viewModel.triggerAiInsightAnalysis() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .testTag("trigger_ai_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF7B500)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (viewModel.isAiLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.Black)
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = null, tint = Color.Black)
                            Text("RUN LIVE PERFORMANCE STUDY", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Output Display Card
        if (viewModel.aiInsightText.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(0.5.dp, Color.Gray.copy(alpha = 0.2f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Consultant Strategic Findings",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Live dynamic report",
                            fontSize = 10.sp,
                            color = Color.Gray
                        )
                    }
                    Divider(color = Color.Gray.copy(alpha = 0.1f))
                    SelectionContainer {
                        Text(
                            text = viewModel.aiInsightText,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("ai_response_text")
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// ADD FORMS DIALOG SHEETS COMPOSABLES
// -------------------------------------------------------------

@Composable
fun AddProductDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, Double, Double, String, Double, String, Long?, Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var costPrice by remember { mutableStateOf("") }
    var sellingPrice by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Groceries") }
    var stockQuantity by remember { mutableStateOf("") }
    var unitType by remember { mutableStateOf("Pieces") }
    var daysToExpiry by remember { mutableStateOf("") }
    var lowStockThreshold by remember { mutableStateOf("5") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.padding(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Replenish Goods Directory",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product Label Name") },
                    modifier = Modifier.fillMaxWidth().testTag("add_prod_name")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = costPrice,
                        onValueChange = { costPrice = it },
                        label = { Text("Cost Price (₵)") },
                        modifier = Modifier.weight(1f).testTag("add_prod_cost")
                    )
                    OutlinedTextField(
                        value = sellingPrice,
                        onValueChange = { sellingPrice = it },
                        label = { Text("POS Sell Price (₵)") },
                        modifier = Modifier.weight(1f).testTag("add_prod_sell")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stockQuantity,
                        onValueChange = { stockQuantity = it },
                        label = { Text("Add Quantity") },
                        modifier = Modifier.weight(1f).testTag("add_prod_qty")
                    )
                    OutlinedTextField(
                        value = lowStockThreshold,
                        onValueChange = { lowStockThreshold = it },
                        label = { Text("Low Stock Alert Key") },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Quick choose Category
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Category Group:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            listOf("Groceries", "Electronics").forEach { cat ->
                                FilterChip(
                                    selected = category == cat,
                                    onClick = { category = cat },
                                    label = { Text(cat, fontSize = 10.sp) }
                                )
                            }
                        }
                    }

                    // Choose Unit Type
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Measure Unit:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            listOf("Pieces", "Packs", "Rolls").forEach { unit ->
                                FilterChip(
                                    selected = unitType == unit,
                                    onClick = { unitType = unit },
                                    label = { Text(unit, fontSize = 10.sp) }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = daysToExpiry,
                    onValueChange = { daysToExpiry = it },
                    label = { Text("Days until perishable expires (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        val cost = costPrice.toDoubleOrNull() ?: 0.0
                        val selling = sellingPrice.toDoubleOrNull() ?: 0.0
                        val qty = stockQuantity.toDoubleOrNull() ?: 1.0
                        val threshold = lowStockThreshold.toDoubleOrNull() ?: 5.0
                        val days = daysToExpiry.toLongOrNull()
                        val expiryDateLong = if (days != null) {
                            System.currentTimeMillis() + (days * 24 * 60 * 60 * 1000)
                        } else null

                        if (name.isNotEmpty()) {
                            onSubmit(name, cost, selling, category, qty, unitType, expiryDateLong, threshold)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .testTag("submit_add_prod_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("SAVE TO INVENTORY")
                }
            }
        }
    }
}

@Composable
fun AddExpenseDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, Double, String) -> Unit
) {
    var category by remember { mutableStateOf("Transport") }
    var amount by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.padding(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Record Business Expense",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Color(0xFFEF4444)
                )

                Text("Expense Category Label:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("Transport", "Salaries", "Utilities", "Other").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, fontSize = 10.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Expenditure Amount (₵)") },
                    modifier = Modifier.fillMaxWidth().testTag("add_expense_amt")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Expenditure Purpose Notes") },
                    modifier = Modifier.fillMaxWidth().testTag("add_expense_desc")
                )

                Button(
                    onClick = {
                        val amt = amount.toDoubleOrNull() ?: 0.0
                        if (amt > 0.0) {
                            onSubmit(category, amt, description)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .testTag("submit_add_expense_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                ) {
                    Text("RECORD LEDGER EXPENSE", color = Color.White)
                }
            }
        }
    }
}

@Composable
fun AddCustomerDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var outstandingDebt by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.padding(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Register CRM Account",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Customer Enterprise Name") },
                    modifier = Modifier.fillMaxWidth().testTag("add_cust_name")
                )

                Spacer(modifier = Modifier.height(2.dp))

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Active Mobile Phone Number") },
                    modifier = Modifier.fillMaxWidth().testTag("add_cust_phone")
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Contact Address") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = outstandingDebt,
                    onValueChange = { outstandingDebt = it },
                    label = { Text("Starting Outstanding Receivable Debt (₵, Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        val debt = outstandingDebt.toDoubleOrNull() ?: 0.0
                        if (name.isNotEmpty() && phone.isNotEmpty()) {
                            onSubmit(name, phone, email, debt)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .testTag("submit_add_cust_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("SAVE TO REGISTER")
                }
            }
        }
    }
}
