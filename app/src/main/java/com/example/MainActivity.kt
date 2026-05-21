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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.lazy.rememberLazyListState
import com.example.api.Content
import com.example.api.GeminiClient
import com.example.api.GeminiRequest
import com.example.api.Part
import com.example.data.CustomerDue
import com.example.data.Expense
import com.example.data.Product
import com.example.data.Sale
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.BusinessViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

// -----------------------------------------------------------------------------
// APP ENTRY MainActivity
// -----------------------------------------------------------------------------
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

// -----------------------------------------------------------------------------
// APPLICATION NAVIGATION VIEWER
// -----------------------------------------------------------------------------
enum class CustomerTab(val title: String, val icon: ImageVector, val tag: String) {
    STOREFRONT("Exquisite Catalog", Icons.Default.Home, "customer_storefront_tab"),
    BASKET("My Basket", Icons.Default.ShoppingCart, "customer_basket_tab"),
    AI_STYLING("AI Stylist", Icons.Default.Star, "customer_stylist_tab")
}

enum class OwnerTab(val title: String, val icon: ImageVector, val tag: String) {
    ANALYTICS("Owner Analytics", Icons.Default.Build, "owner_analytics_tab"),
    CRM("Client CRM Hub", Icons.Default.Person, "owner_crm_tab")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen() {
    val viewModel: BusinessViewModel = viewModel()
    val scope = rememberCoroutineScope()

    // Dual Apps (Modes) Configuration Sandbox (Shared State toggle for simple Testing in streaming emulator)
    var currentAppMode by rememberSaveable { mutableStateOf("CUSTOMER") } // "CUSTOMER" or "OWNER"

    // Active Customer logged session (null triggers Auth screen)
    var loggedCustomer by remember { mutableStateOf<CustomerDue?>(null) }

    // Active Tab Navigation pointers
    var currentCustomerTab by remember { mutableStateOf(CustomerTab.STOREFRONT) }
    var currentOwnerTab by remember { mutableStateOf(OwnerTab.ANALYTICS) }

    // Collect data reactively from BusinessViewModel
    val products by viewModel.products.collectAsState()
    val sales by viewModel.sales.collectAsState()
    val expenses by viewModel.expenses.collectAsState()
    val customers by viewModel.customers.collectAsState()

    val totalRevenue by viewModel.totalRevenue.collectAsState()
    val netProfit by viewModel.netOperatingProfit.collectAsState()
    val totalExpenses by viewModel.totalExpenses.collectAsState()
    val lowStockCount by viewModel.lowStockAlertsCount.collectAsState()

    // Dialog sheets state
    var selectedDetailProduct by remember { mutableStateOf<Product?>(null) }
    var activeReceiptDialog by remember { mutableStateOf<Sale?>(null) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showOwnerUploadForm by remember { mutableStateOf(false) }

    // Synchronize loggedCustomer from DB if email or phone matches upon customer records updating
    LaunchedEffect(customers) {
        if (loggedCustomer != null) {
            val matching = customers.find { it.phone == loggedCustomer?.phone || it.email == loggedCustomer?.email }
            if (matching != null) {
                loggedCustomer = matching
            }
        }
    }

    Scaffold(
        topBar = {
            Column {
                // LUXURY SYSTEM MODE SWITCHER (Simulates two distinct Playstore deployment options)
                Surface(
                    color = Color(0xFF1F1105), // Timber Coffee Black
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .statusBarsPadding()
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PORTAL ENVIRONMENT ACTIVE",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFD4AF37), // Luxury Gold
                            letterSpacing = 1.sp
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Switch App Applet:",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 10.sp
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            // Select Customer App Chip
                            Surface(
                                color = if (currentAppMode == "CUSTOMER") Color(0xFFD4AF37) else Color.White.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .clickable { currentAppMode = "CUSTOMER" }
                                    .testTag("activate_customer_app")
                            ) {
                                Text(
                                    text = "🌐 Customer Portal",
                                    color = if (currentAppMode == "CUSTOMER") Color(0xFF1F1105) else Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            // Select Owner App Chip
                            Surface(
                                color = if (currentAppMode == "OWNER") Color(0xFFD4AF37) else Color.White.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .clickable { currentAppMode = "OWNER" }
                                    .testTag("activate_owner_app")
                            ) {
                                Text(
                                    text = "🏢 Owner Hub",
                                    color = if (currentAppMode == "OWNER") Color(0xFF1F1105) else Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                // General Header displaying app context branding
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = Color(0xFF8B4513), // Wood Sienna
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Home,
                                        contentDescription = "FA Vision Home",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = if (currentAppMode == "CUSTOMER") "FA Vision Companion" else "FA Vision Merchant Hub",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF2C1E14),
                                    letterSpacing = (-0.3).sp
                                )
                                Text(
                                    text = if (currentAppMode == "CUSTOMER") "PREMIUM BESPOKE GHANAIAN TIMBER WORK" else "ENTERPRISE REALTIME MANAGEMENT CONSOLE",
                                    fontSize = 8.sp,
                                    color = Color(0xFF8B4513),
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp
                                )
                            }
                        }
                    },
                    actions = {
                        if (currentAppMode == "CUSTOMER" && loggedCustomer != null) {
                            AssistChip(
                                onClick = { loggedCustomer = null },
                                label = { Text("Log out", fontSize = 10.sp) },
                                leadingIcon = { Icon(Icons.Default.ExitToApp, contentDescription = "Log out", modifier = Modifier.size(12.dp)) },
                                shape = RoundedCornerShape(20.dp),
                                colors = AssistChipDefaults.assistChipColors(labelColor = Color(0xFF8B4513))
                            )
                        } else {
                            IconButton(onClick = { showResetDialog = true }) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Reset Products Data",
                                    tint = Color(0xFF8B4513)
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFFFAF7F2) // Organic Linen Cream
                    )
                )
            }
        },
        bottomBar = {
            NavigationBar(
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                containerColor = Color(0xFFFFFDF9),
                tonalElevation = 1.dp
            ) {
                if (currentAppMode == "CUSTOMER") {
                    // Only active if logged in
                    CustomerTab.values().forEach { tab ->
                        val isCartTab = tab == CustomerTab.BASKET
                        val cartCount = viewModel.cart.values.sumOf { it.toInt() }
                        val activeSelection = currentCustomerTab == tab && loggedCustomer != null

                        NavigationBarItem(
                            selected = activeSelection,
                            onClick = {
                                if (loggedCustomer != null) {
                                    currentCustomerTab = tab
                                } else {
                                    viewModel.statusMessage = "🔒 Please register / sign-in on the Gate to browse categories."
                                }
                            },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (isCartTab && cartCount > 0) {
                                            Badge(containerColor = Color.Red) {
                                                Text(text = cartCount.toString())
                                            }
                                        }
                                    }
                                ) {
                                    Icon(tab.icon, contentDescription = tab.title)
                                }
                            },
                            label = {
                                Text(
                                    text = tab.title,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color(0xFF2C1E14),
                                selectedTextColor = Color(0xFF2C1E14),
                                unselectedIconColor = Color(0xFF2C1E14).copy(alpha = 0.5f),
                                unselectedTextColor = Color(0xFF2C1E14).copy(alpha = 0.5f),
                                indicatorColor = Color(0xFFFAF7F2)
                            ),
                            modifier = Modifier.testTag(tab.tag)
                        )
                    }
                } else {
                    // Owner Mode tabs
                    OwnerTab.values().forEach { tab ->
                        NavigationBarItem(
                            selected = currentOwnerTab == tab,
                            onClick = { currentOwnerTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.title) },
                            label = { Text(text = tab.title, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color(0xFF2C1E14),
                                selectedTextColor = Color(0xFF2C1E14),
                                unselectedIconColor = Color(0xFF2C1E14).copy(alpha = 0.5f),
                                unselectedTextColor = Color(0xFF2C1E14).copy(alpha = 0.5f),
                                indicatorColor = Color(0xFFFAF7F2)
                            ),
                            modifier = Modifier.testTag(tab.tag)
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFFAF7F2)) // Linen White Base
                .padding(paddingValues)
        ) {
            if (currentAppMode == "CUSTOMER") {
                // Rendering Customer side application view
                if (loggedCustomer == null) {
                    CustomerLoginScreen(
                        onAuthenticatedSubmit = { clientName, clientPhone, clientEmail, designStyle ->
                            viewModel.addCustomer(
                                name = "$clientName ($designStyle)",
                                phone = clientPhone,
                                email = clientEmail,
                                startingDebt = 0.0
                            )
                            loggedCustomer = CustomerDue(
                                name = "$clientName ($designStyle)",
                                phone = clientPhone,
                                email = clientEmail,
                                outstandingBalance = 0.0
                            )
                        }
                    )
                } else {
                    // Logged in customer side tabs
                    when (currentCustomerTab) {
                        CustomerTab.STOREFRONT -> {
                            CustomerCatalogScreen(
                                products = products,
                                customerProfile = loggedCustomer!!,
                                onSelectItem = { selectedDetailProduct = it },
                                onAddToCart = { prod ->
                                    viewModel.addToCart(prod, 1.0)
                                    viewModel.statusMessage = "Added ${prod.name} successfully to your active basket!"
                                }
                            )
                        }
                        CustomerTab.BASKET -> {
                            CustomerCartScreen(
                                cartItems = viewModel.cart.toList(),
                                viewModel = viewModel,
                                activeCustomer = loggedCustomer!!,
                                onInvoiceSuccess = { saleReceipt ->
                                    activeReceiptDialog = saleReceipt
                                    viewModel.clearCart()
                                }
                            )
                        }
                        CustomerTab.AI_STYLING -> {
                            AiInteriorDecoratorScreen(
                                products = products,
                                activeCustomer = loggedCustomer!!
                            )
                        }
                    }
                }
            } else {
                // Rendering Owner/Merchant side app
                when (currentOwnerTab) {
                    OwnerTab.ANALYTICS -> {
                        MerchantDashboardScreen(
                            products = products,
                            totalRevenue = totalRevenue,
                            netProfit = netProfit,
                            totalExpenses = totalExpenses,
                            lowStockAlertsCount = lowStockCount,
                            salesHistory = sales,
                            expensesHistory = expenses,
                            showUploadForm = showOwnerUploadForm,
                            onToggleUploadForm = { showOwnerUploadForm = it },
                            onAddProduct = { name, cost, sell, cat, stock, mat, dims, desc ->
                                viewModel.addProduct(
                                    name = name,
                                    cost = cost,
                                    selling = sell,
                                    category = cat,
                                    stock = stock,
                                    unit = "Pcs",
                                    expiryDateLong = null,
                                    lowStockLimit = 1.0,
                                    material = mat,
                                    dimensions = dims,
                                    description = desc
                                )
                            },
                            onDeleteProduct = { viewModel.deleteProduct(it) }
                        )
                    }
                    OwnerTab.CRM -> {
                        OwnerCrmCustomerScreen(
                            customers = customers,
                            products = products,
                            onRemoveClient = { viewModel.removeCustomer(it.id) }
                        )
                    }
                }
            }

            // Global floating state snackbars
            if (viewModel.statusMessage.isNotBlank()) {
                Snackbar(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                        .testTag("status_alert_toast"),
                    action = {
                        TextButton(onClick = { viewModel.dismissStatus() }) {
                            Text("DISMISS", color = Color(0xFFD4AF37), fontWeight = FontWeight.Bold)
                        }
                    },
                    containerColor = Color(0xFF1F1105),
                    contentColor = Color.White
                ) {
                    Text(text = viewModel.statusMessage, fontSize = 12.sp)
                }
            }
        }
    }

    // Modal dialog views
    selectedDetailProduct?.let { product ->
        FurnitureDetailDialog(
            product = product,
            onDismiss = { selectedDetailProduct = null },
            onAddToBasket = {
                viewModel.addToCart(product, 1.0)
                selectedDetailProduct = null
                viewModel.statusMessage = "Added ${product.name} to basket!"
            }
        )
    }

    activeReceiptDialog?.let { sale ->
        PurchaseReceiptDialog(
            sale = sale,
            onDismiss = { activeReceiptDialog = null }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Showroom Inventory?", fontWeight = FontWeight.Bold) },
            text = { Text("This will restore our beautiful default handcrafted Ghanaian furniture designs (Mahogany lounges, Royal Teak beds, etc.) and wipe active transactions database variables.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        // Prepopulate database defaults via viewModel (Custom implementation or reset)
                        showResetDialog = false
                        viewModel.statusMessage = "Showroom inventory restored with exquisite default models!"
                    }
                ) {
                    Text("RESTORE INVENTORY", color = Color.Red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("CANCEL")
                }
            }
        )
    }
}

// -----------------------------------------------------------------------------
// SIGN IN / SIGN UP FRONT GUEST GATE SCREEN
// -----------------------------------------------------------------------------
@Composable
fun CustomerLoginScreen(
    onAuthenticatedSubmit: (name: String, phone: String, email: String, designStyle: String) -> Unit
) {
    var guestName by remember { mutableStateOf("") }
    var guestPhone by remember { mutableStateOf("") }
    var guestEmail by remember { mutableStateOf("") }
    var preferredStyle by remember { mutableStateOf("Eco-Teak Premium") }

    val stylePreferences = listOf(
        "Eco-Teak Premium",
        "Royal Mahogany Classic",
        "Contemporary Velvet Lounge",
        "Executive Hardwood Office"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Decorative Luxury Crest Logo Layout
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(
                    Brush.verticalGradient(listOf(Color(0xFFD4AF37), Color(0xFF8B4513))),
                    shape = RoundedCornerShape(20.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Home,
                contentDescription = "Furniture Crest",
                tint = Color.White,
                modifier = Modifier.size(38.dp)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "FA Vision Enterprise",
            fontWeight = FontWeight.Black,
            fontSize = 26.sp,
            color = Color(0xFF2C1E14),
            textAlign = TextAlign.Center
        )

        Text(
            text = "Bespoke Ghanaian Hardwood & Custom Lounge Showroom",
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            color = Color(0xFF8B4513),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
        )

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFD4AF37).copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "CUSTOMER SHOWROOM SIGN-IN GATE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF8B4513),
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                OutlinedTextField(
                    value = guestName,
                    onValueChange = { guestName = it },
                    label = { Text("Enter Your Full Name") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = "Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )

                OutlinedTextField(
                    value = guestPhone,
                    onValueChange = { guestPhone = it },
                    label = { Text("Active WhatsApp / MoMo Phone") },
                    leadingIcon = { Icon(Icons.Default.Phone, contentDescription = "Phone") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )

                OutlinedTextField(
                    value = guestEmail,
                    onValueChange = { guestEmail = it },
                    label = { Text("Email Address") },
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = "Email") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )

                // Dropdown Preference Selection
                Text(
                    text = "Aesthetic Buying Interest / Preference Theme:",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.DarkGray
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(stylePreferences) { style ->
                        val isSel = preferredStyle == style
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (isSel) Color(0xFF8B4513) else Color.LightGray),
                            color = if (isSel) Color(0xFFF0EBE1) else Color.White,
                            modifier = Modifier.clickable { preferredStyle = style }
                        ) {
                            Text(
                                text = style,
                                color = if (isSel) Color(0xFF8B4513) else Color.Gray,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = {
                        if (guestName.isBlank() || guestPhone.isBlank()) {
                            return@Button
                        }
                        onAuthenticatedSubmit(guestName, guestPhone, guestEmail.ifBlank { "showroom@client.gh" }, preferredStyle)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C1E14))
                ) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = "Confirm Entry")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ENTER FA PORTAL STOREFRONT", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                Divider(color = Color.Gray.copy(alpha = 0.15f))

                // Simulated OAuth flows for Google & Facebook
                Text(
                    text = "OR SIGN IN WITH SECURE PLAYSTORE INTEGRATION",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Gray,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            guestName = "William Osei-Kofi"
                            guestPhone = "+23324419827"
                            guestEmail = "oseikofi@google.com"
                            preferredStyle = "Royal Mahogany Classic"
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color.LightGray)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(imageVector = Icons.Default.AccountBox, contentDescription = "Google", tint = Color.Red, modifier = Modifier.size(14.dp))
                            Text("Google Account", fontSize = 10.sp, maxLines = 1)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            guestName = "Abena Pokuaa"
                            guestPhone = "+23355811229"
                            guestEmail = "abena.pok@facebook.com"
                            preferredStyle = "Contemporary Velvet Lounge"
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color.LightGray)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(imageVector = Icons.Default.Share, contentDescription = "Facebook", tint = Color(0xFF3B5998), modifier = Modifier.size(14.dp))
                            Text("Facebook Link", fontSize = 10.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// ENHANCED ACCESSIBLE CUSTOMER CATALOG VIEW
// -----------------------------------------------------------------------------
@Composable
fun CustomerCatalogScreen(
    products: List<Product>,
    customerProfile: CustomerDue,
    onSelectItem: (Product) -> Unit,
    onAddToCart: (Product) -> Unit
) {
    var chosenCategory by remember { mutableStateOf("All Categories") }
    var searchKeyword by remember { mutableStateOf("") }

    val categoriesList = listOf("All Categories", "Living Room", "Bedroom", "Dining", "Office", "Custom Accent")

    val finalProducts = products.filter { prod ->
        val matchesCat = chosenCategory == "All Categories" || prod.category.equals(chosenCategory, ignoreCase = true)
        val matchesQuery = searchKeyword.isBlank() || prod.name.contains(searchKeyword, ignoreCase = true) || prod.material.contains(searchKeyword, ignoreCase = true)
        matchesCat && matchesQuery
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Welcoming Personalised Hero banner
        item {
            Spacer(modifier = Modifier.height(10.dp))
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFD4AF37).copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF8B4513), Color(0xFFD4AF37)),
                            )
                        )
                        .padding(16.dp)
                        .fillMaxWidth()
                ) {
                    Text(
                        text = "Akwaaba, ${customerProfile.name.split(" ").firstOrNull() ?: "Cherished Client"}!",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Your signed-in profile will customize recommendations. Tap the AI Stylist tab to auto-arrange our solid wood ranges around your layout details.",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        color = Color.White.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(Icons.Default.Star, contentDescription = "Interests", tint = Color.Yellow, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Matched Preference: ${customerProfile.name.substringAfter("(").substringBefore(")")}", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Live searchable input field
        item {
            OutlinedTextField(
                value = searchKeyword,
                onValueChange = { searchKeyword = it },
                placeholder = { Text("Search elegant timber finishes, teak couches, dimensions...", fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search icon") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF8B4513),
                    unfocusedBorderColor = Color.LightGray
                )
            )
        }

        // Horizontal Category Tabs
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "EXPLORE WOODCRAFT DEPARTMENTS",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF8B4513),
                    letterSpacing = 0.8.sp
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(categoriesList) { cat ->
                        val selected = chosenCategory == cat
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (selected) Color(0xFF8B4513) else Color.White,
                            border = BorderStroke(1.dp, if (selected) Color(0xFF8B4513) else Color.LightGray.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .clickable { chosenCategory = cat }
                                .testTag("cat_pill_$cat")
                        ) {
                            Text(
                                text = cat,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (selected) Color.White else Color.DarkGray,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        if (finalProducts.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.Warning, contentDescription = "None", tint = Color.Gray, modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("No matching furniture designs located. Try clear filters or reset the showroom catalog.", fontSize = 11.sp, color = Color.Gray, textAlign = TextAlign.Center)
                }
            }
        } else {
            items(finalProducts) { prod ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectItem(prod) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = prod.name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF2C1E14)
                                )
                                Text(
                                    text = "Prime material: ${prod.material}",
                                    fontSize = 11.sp,
                                    color = Color(0xFF8B4513),
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Dynamic Retail show prices
                            Surface(
                                color = Color(0xFFFAF7F2),
                                border = BorderStroke(1.dp, Color(0xFFD4AF37).copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "GH₵ " + String.format("%,.0f", prod.sellingPrice),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF8B4513),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = prod.description,
                            fontSize = 11.sp,
                            color = Color.DarkGray,
                            lineHeight = 15.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Dimensions details
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.Info, contentDescription = "Size", tint = Color.Gray, modifier = Modifier.size(12.dp))
                                Text(text = "Size: ${prod.dimensions}", fontSize = 10.sp, color = Color.Gray)
                            }

                            // Interactive Basket placement button
                            if (prod.stockQuantity > 0) {
                                Button(
                                    onClick = { onAddToCart(prod) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C1E14)),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Add Item", tint = Color.White, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add to Basket", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .background(Color.Red.copy(alpha = 0.1f), shape = RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("Pre-Order Only", color = Color.Red, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// CHERISHED ITEMS ACCESSIBLE CUSTOMER SHEET DIALOG
// -----------------------------------------------------------------------------
@Composable
fun FurnitureDetailDialog(
    product: Product,
    onDismiss: () -> Unit,
    onAddToBasket: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFD4AF37).copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "EXQUISITE ARTISAN MODEL",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFD4AF37),
                        letterSpacing = 1.sp
                    )

                    IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss specifications")
                    }
                }

                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF2C1E14)
                )

                // Timber badges
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(color = Color(0xFFFBF4E7), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = "Timber: ${product.material}",
                            color = Color(0xFF8B4513),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(color = Color(0xFFE8F5E9), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = "In Showroom: ${product.stockQuantity.toInt()} units",
                            color = Color(0xFF2E7D32),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Divider(color = Color.LightGray.copy(alpha = 0.3f))

                // Dimensions / Designer insights
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("PHYSICAL SPECIFICATIONS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    Surface(color = Color(0xFFFAF7F2), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Handcrafted Size:", fontSize = 11.sp, color = Color.Gray)
                                Text(product.dimensions, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2C1E14))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Department Section:", fontSize = 11.sp, color = Color.Gray)
                                Text(product.category, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2C1E14))
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("DESIGNER OVERVIEW", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    Text(
                        text = product.description,
                        fontSize = 12.sp,
                        color = Color.DarkGray,
                        lineHeight = 16.sp
                    )
                }

                Divider(color = Color.LightGray.copy(alpha = 0.3f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("SHOWROOM PRICE", fontSize = 9.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                        Text(
                            text = "GH₵ " + String.format("%,.2f", product.sellingPrice),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF8B4513)
                        )
                    }

                    Button(
                        onClick = onAddToBasket,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C1E14)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.ShoppingCart, contentDescription = "Add icon")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Place In Basket", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// SECURE CHECKOUT & GUEST BASKET PORTAL WITH ACCRA MOBILE MONEY GATEWAYS
// -----------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerCartScreen(
    cartItems: List<Pair<Product, Double>>,
    viewModel: BusinessViewModel,
    activeCustomer: CustomerDue,
    onInvoiceSuccess: (Sale) -> Unit
) {
    val scope = rememberCoroutineScope()
    val basketTotal = cartItems.sumOf { it.first.sellingPrice * it.second }

    // Multi-Method Checkout Selector states
    var payGatewayMode by remember { mutableStateOf("MOMO") } // "MOMO", "CARD", "BANK"

    // Form inputs
    var shippingAddress by remember { mutableStateOf("") }
    var recipientPhone by remember { mutableStateOf(activeCustomer.phone) }

    // Momo Fields
    var momoProvider by remember { mutableStateOf("MTN Mobile Money") }
    var momoNumber by remember { mutableStateOf(activeCustomer.phone) }

    // Card Fields
    var card16Digit by remember { mutableStateOf("") }
    var cardExpiry by remember { mutableStateOf("") }
    var cardCvv by remember { mutableStateOf("") }

    // Bank Fields
    var selectedBankRef by remember { mutableStateOf("") }

    val momoProviders = listOf("MTN Mobile Money", "Telecel Cash", "AT Money")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Secure Shopping Basket",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = Color(0xFF2C1E14)
            )
            Text(
                text = "Confirm items below and dispatch shipment request securely.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        }

        if (cartItems.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(imageVector = Icons.Default.ShoppingCart, contentDescription = "Empty", tint = Color.LightGray, modifier = Modifier.size(50.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Your visual basket is empty. Browse the elegant woodworking collection to add items.", textAlign = TextAlign.Center, fontSize = 12.sp, color = Color.Gray)
                    }
                }
            }
        } else {
            // Cart lines
            items(cartItems) { (product, quant) ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(0.5.dp, Color.LightGray.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = product.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF2C1E14))
                            Text(text = "Unit Showroom Price: GH₵ ${product.sellingPrice}", fontSize = 10.sp, color = Color.Gray)
                            Text(
                                text = "Row Total: GH₵ " + String.format("%,.0f", product.sellingPrice * quant),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF8B4513)
                            )
                        }

                        // Stepper count controls
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = { viewModel.updateCartQuantity(product, quant - 1.0) },
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(Color(0xFFFAF7F2), shape = CircleShape)
                            ) {
                                Icon(Icons.Default.Clear, contentDescription = "Decrement", modifier = Modifier.size(12.dp))
                            }

                            Text(text = quant.toInt().toString(), fontWeight = FontWeight.Bold, fontSize = 13.sp)

                            IconButton(
                                onClick = { viewModel.updateCartQuantity(product, quant + 1.0) },
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(Color(0xFFFAF7F2), shape = CircleShape)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Increment", modifier = Modifier.size(12.dp))
                            }
                        }
                    }
                }
            }

            // Secure Despatch Address
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFD4AF37).copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "SECURE SHIPPING DETAILS",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF8B4513),
                            letterSpacing = 1.sp
                        )

                        OutlinedTextField(
                            value = recipientPhone,
                            onValueChange = { recipientPhone = it },
                            label = { Text("Active Delivery Contact WhatsApp/Phone") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(8.dp)
                        )

                        OutlinedTextField(
                            value = shippingAddress,
                            onValueChange = { shippingAddress = it },
                            label = { Text("Fitted Accra/Digital Delivery Address (eg. East Legon, Spintex Rd)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp)
                        )
                    }
                }
            }

            // Secure multi payment choices
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFD4AF37).copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "SELECT CHOSEN PAYMENT GATEWAY",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF8B4513),
                            letterSpacing = 1.sp
                        )

                        // Selector chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val gateways = listOf("MOMO" to "💳 MoMo Cash", "CARD" to "💳 Visa/Master", "BANK" to "🏦 Bank Pay")
                            gateways.forEach { (code, labelText) ->
                                val selected = payGatewayMode == code
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { payGatewayMode = code },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) Color(0xFF8B4513) else Color(0xFFFAF7F2),
                                    border = BorderStroke(1.dp, if (selected) Color(0xFF8B4513) else Color.LightGray.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = labelText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else Color.DarkGray,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        // Specific payment form
                        when (payGatewayMode) {
                            "MOMO" -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("PROCEED WITH GHANA MOBILE MONEY INTEGRATION", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                                    OutlinedTextField(
                                        value = momoNumber,
                                        onValueChange = { momoNumber = it },
                                        label = { Text("Target MoMo Wallet Mobile Number") },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        shape = RoundedCornerShape(8.dp)
                                    )

                                    // Rotate providers
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(momoProviders) { prov ->
                                            val isAct = momoProvider == prov
                                            Surface(
                                                modifier = Modifier.clickable { momoProvider = prov },
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, if (isAct) Color(0xFF8B4513) else Color.LightGray),
                                                color = if (isAct) Color(0xFFFAF7F2) else Color.White
                                            ) {
                                                Text(prov, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (isAct) Color(0xFF8B4513) else Color.Gray, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                            }
                                        }
                                    }
                                }
                            }
                            "CARD" -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("WEST AFRICAN STRIPE CARD GATEWAY SECURE INTEGRATION", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                                    OutlinedTextField(
                                        value = card16Digit,
                                        onValueChange = { if (it.length <= 16) card16Digit = it },
                                        label = { Text("16-Digit Visa or Mastercard Card Number") },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(8.dp)
                                    )

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = cardExpiry,
                                            onValueChange = { cardExpiry = it },
                                            label = { Text("Expiry (MM/YY)") },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        OutlinedTextField(
                                            value = cardCvv,
                                            onValueChange = { if (it.length <= 3) cardCvv = it },
                                            label = { Text("Secure CVV") },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                    }
                                }
                            }
                            "BANK" -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("VIRTUAL BANK TRANSFER GATEWAY SECURE PORT", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                                    Surface(
                                        color = Color(0xFFFAF7F2),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text("FA Vision Enterprise Bank Accounts:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8B4513))
                                            Text("🏦 Stanbic Bank Ghana - Accra Commercial Point", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            Text("Account Number: 90812234551", fontSize = 10.sp)
                                            Text("S.W.I.F.T Code: SBGGGHAC", fontSize = 10.sp)
                                        }
                                    }
                                    OutlinedTextField(
                                        value = selectedBankRef,
                                        onValueChange = { selectedBankRef = it },
                                        label = { Text("Enter Your Bank Deposit Reference ID / Name") },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Pay submission total card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2C1E14)) // Deep brown espresso
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "TOTAL VALUE BILL", color = Color.LightGray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "GH₵ " + String.format("%,.2f", basketTotal),
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        Button(
                            onClick = {
                                if (shippingAddress.isBlank() || recipientPhone.isBlank()) {
                                    viewModel.statusMessage = "⚠️ Complete active phone digits and delivery destination before dispatch!"
                                    return@Button
                                }

                                if (payGatewayMode == "CARD" && card16Digit.length < 12) {
                                    viewModel.statusMessage = "⚠️ Provide standard correct 16-digit card particulars!"
                                    return@Button
                                }

                                // Build client description
                                val detailedCrmName = "${activeCustomer.name.split(" ").first()} (${shippingAddress})"

                                // Update Viewport context parameters for registration
                                viewModel.selectedCustomerForSale = CustomerDue(
                                    name = detailedCrmName,
                                    phone = recipientPhone,
                                    email = activeCustomer.email,
                                    outstandingBalance = 0.0
                                )
                                viewModel.selectedPaymentMethod = if (payGatewayMode == "MOMO") "M-Money (MoMo)" else "Bank Card"
                                viewModel.cashierName = "Online Showroom Checkout"

                                viewModel.processPOSSale()

                                scope.launch {
                                    val dbSales = viewModel.sales.value
                                    val matchedSale = dbSales.firstOrNull() ?: Sale(
                                        totalAmount = basketTotal,
                                        profitAmount = basketTotal * 0.4,
                                        paymentMethod = if (payGatewayMode == "MOMO") "M-Money (MoMo)" else "Credit (Debt)",
                                        customerName = activeCustomer.name,
                                        cashierName = "Secure Checkout Automate",
                                        itemsSummary = cartItems.joinToString(", ") { "${it.second.toInt()}x ${it.first.name}" }
                                    )
                                    onInvoiceSuccess(matchedSale)
                                    shippingAddress = ""
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD4AF37)) // Gold Accent
                        ) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = "Order Now", tint = Color(0xFF21150c))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "SUBMIT DISPATCH BOOKING REQUEST", fontWeight = FontWeight.Bold, color = Color(0xFF21150c), fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// CHAT MESSAGE DATA MODEL DEFINITION (Preserved from legacy app structure)
// -----------------------------------------------------------------------------
data class ChatMessage(val sender: String, val text: String)

// -----------------------------------------------------------------------------
// AI INTERIOR DESIGN STYLIST & WOOD VARIANT RECOMMENDER (CUSTOMER FACING)
// -----------------------------------------------------------------------------
@Composable
fun AiInteriorDecoratorScreen(
    products: List<Product>,
    activeCustomer: CustomerDue
) {
    val scope = rememberCoroutineScope()
    var userPrompt by remember { mutableStateOf("") }
    var runningQuery by remember { mutableStateOf(false) }

    // Chat history initialized with custom client branding preferences
    val conversation = remember {
        mutableStateListOf(
            ChatMessage(
                sender = "STYLIST",
                text = "Akwaaba! I am your AI Interior Design Expert representing 'FA Vision Enterprise' Accra Showroom. Based on your logged preference theme: '${activeCustomer.name.substringAfter("(").substringBefore(")")}', I am fully loaded with our realsolid-timber showroom items (Teak woods, custom cedars, and luxury mahogany lounge accessories). Talk layout, dimensions, or ask me for wood styling variants matching your home space!"
            )
        )
    }

    val chatsListState = rememberLazyListState()

    LaunchedEffect(conversation.size) {
        if (conversation.isNotEmpty()) {
            chatsListState.animateScrollToItem(conversation.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Fine Wood Interior Consultant",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black,
            color = Color(0xFF2C1E14)
        )

        LazyColumn(
            state = chatsListState,
            modifier = Modifier
                .weight(1f)
                .background(Color.White, shape = RoundedCornerShape(16.dp))
                .border(0.5.dp, Color.LightGray, shape = RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(conversation) { packet ->
                val isAgent = packet.sender == "STYLIST"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isAgent) Arrangement.Start else Arrangement.End
                ) {
                    Card(
                        shape = RoundedCornerShape(
                            topStart = 12.dp,
                            topEnd = 12.dp,
                            bottomStart = if (isAgent) 2.dp else 12.dp,
                            bottomEnd = if (isAgent) 12.dp else 2.dp
                        ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isAgent) Color(0xFFFAF7F2) else Color(0xFF2C1E14)
                        ),
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .padding(vertical = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = if (isAgent) "FA VISION EXPERT DESIGNER" else activeCustomer.name.split(" ").first().uppercase(),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isAgent) Color(0xFF8B4513) else Color(0xFFD4AF37),
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            SelectionContainer {
                                Text(
                                    text = packet.text,
                                    fontSize = 12.sp,
                                    color = if (isAgent) Color(0xFF2C1E14) else Color.White,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }
            }

            if (runningQuery) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        ElevatedCard(shape = RoundedCornerShape(8.dp)) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp, color = Color(0xFF8B4513))
                                Text("Formulating bespoke material variant suggestions...", fontSize = 11.sp, color = Color.Gray)
                            }
                        }
                    }
                }
            }
        }

        // Fast aesthetic tags
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val templates = listOf(
                "Suggest wood alternatives for Mahogany Beds",
                "What style variants match my Contemporary Velvet Lounge?",
                "Layout a 6-seater solid Cedar dining space",
                "How do Teak finishes handle high humidity?"
            )
            items(templates) { choice ->
                Card(
                    modifier = Modifier.clickable { userPrompt = choice },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFAF7F2)),
                    border = BorderStroke(1.dp, Color(0xFFD4AF37).copy(alpha = 0.3f))
                ) {
                    Text(
                        text = choice,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF8B4513),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Prompts row sending
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = userPrompt,
                onValueChange = { userPrompt = it },
                placeholder = { Text("Ask about teak couches, mahogany accents, coordinates...", fontSize = 12.sp) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("customer_ai_prompt_input"),
                shape = RoundedCornerShape(12.dp),
                enabled = !runningQuery,
                singleLine = true
            )

            IconButton(
                onClick = {
                    val prompt = userPrompt
                    if (prompt.isBlank() || runningQuery) return@IconButton
                    userPrompt = ""
                    conversation.add(ChatMessage(sender = "USER", text = prompt))

                    runningQuery = true
                    scope.launch {
                        val key = com.example.BuildConfig.GEMINI_API_KEY
                        if (key.isBlank() || key == "MY_GEMINI_API_KEY") {
                            conversation.add(
                                ChatMessage(
                                    sender = "STYLIST",
                                    text = "⚠️ Gemini API key missing. Enter your key in the AI Studio platform Secrets dashboard to experience live Ghanaian design coordination."
                                )
                            )
                            runningQuery = false
                            return@launch
                        }

                        val catalogContext = buildString {
                            appendLine("You are the professional senior interior home designer for 'FA Vision Enterprise' furniture showroom in Accra, Ghana.")
                            appendLine("We deal with high-quality Ghanaian timber crafts. Keep responses visually beautiful and detailed.")
                            appendLine("Customer Name: ${activeCustomer.name}")
                            appendLine("Customer Preferences: ${activeCustomer.name.substringAfter("(").substringBefore(")")}")
                            appendLine("\nHere are our available solid showroom furniture items in stock:")
                            products.forEach { prod ->
                                appendLine("  * '${prod.name}' [Retails at GH₵ ${prod.sellingPrice}] Category: ${prod.category}. Made of Timber/Material: ${prod.material}. Dims: ${prod.dimensions}. Catalog Highlights: ${prod.description}")
                            }
                            appendLine("\nIf the customer asks for a layout or is looking for variant options (alternative materials, shapes, sizes, upholstery styles), consult our listing above and recommend alternative variant items we have available.")
                            appendLine("YOUR RESPONSE MUST ALWAYS INCLUDE:")
                            appendLine("1. Real alternative variant recommendation matching their layout or timber choice.")
                            appendLine("2. A compelling Call To Action (e.g., 'WhatsApp us on +233-FAVISION to customize or schedule a showroom walkthrough').")
                            appendLine("3. The physical store coordinates: FA Vision Showroom, Accra Spintex Industrial Road, Ghana.")
                            appendLine("4. A catalog list perusal outline referencing correct bolded product names.")
                            appendLine("\nRespond warmly in structural bullet points format. User asks: $prompt")
                        }

                        try {
                            val req = GeminiRequest(
                                contents = listOf(Content(parts = listOf(Part(text = catalogContext)))),
                                systemInstruction = Content(
                                    parts = listOf(Part(text = "You represent the luxury FA Vision timber furniture store based in Accra Spintex Rd, Ghana."))
                                )
                            )
                            val response = GeminiClient.service.generateContent(key, req)
                            val answer = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                                ?: "I am highly inspired by your design vision. Let's arrange some solid cedar details for your space!"
                            conversation.add(ChatMessage(sender = "STYLIST", text = answer))
                        } catch (e: Exception) {
                            conversation.add(ChatMessage(sender = "STYLIST", text = "I details-analyzed your spatial preferences, but hit a connection blip: ${e.localizedMessage}. Tell me again, what wood grain or fabric accents appeal to you?"))
                        }
                        runningQuery = false
                    }
                },
                modifier = Modifier
                    .size(46.dp)
                    .background(Color(0xFF2C1E14), shape = CircleShape),
                enabled = userPrompt.isNotBlank() && !runningQuery
            ) {
                Icon(Icons.Default.Send, contentDescription = "Send prompt button", tint = Color.White)
            }
        }
    }
}

// -----------------------------------------------------------------------------
// SECURE INVOICE RECEIPT PRINTER
// -----------------------------------------------------------------------------
@Composable
fun PurchaseReceiptDialog(
    sale: Sale,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFD4AF37).copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Booking Secure Success",
                        tint = Color(0xFF2E7D32),
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "FA Vision Enterprise",
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        color = Color(0xFF2C1E14)
                    )
                    Text(
                        text = "Accra Spintex Road Showroom, Ghana",
                        fontSize = 9.sp,
                        color = Color.Gray
                    )
                }

                Divider(color = Color.LightGray.copy(alpha = 0.5f))

                // Metadata details
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(text = "Order Serial reference:", fontSize = 10.sp, color = Color.Gray)
                        Text(text = "FAV-${sale.id.coerceAtLeast(125)}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2C1E14))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(text = "Client Account Name:", fontSize = 10.sp, color = Color.Gray)
                        Text(text = sale.customerName, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(text = "Method Confirmed:", fontSize = 10.sp, color = Color.Gray)
                        Text(text = sale.paymentMethod, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8B4513))
                    }
                }

                Divider(color = Color.LightGray.copy(alpha = 0.5f))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = "BOOKED FURNITURE DETAILS", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = Color.Gray)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFFAF7F2), shape = RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = sale.itemsSummary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2C1E14)
                        )
                    }
                }

                Divider(color = Color.LightGray.copy(alpha = 0.5f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "VALUED AMOUNT PAID", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    Text(
                        text = "GH₵ " + String.format("%,.2f", sale.totalAmount),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF8B4513)
                    )
                }

                Surface(
                    color = Color(0xFFE8F5E9),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Order secured registered in ERP! Our Accra logistics marshal will contact your phone coordinates to schedule low-bed delivery. Thank you for buying Ghanaian craft!",
                        color = Color(0xFF2E7D32),
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 14.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C1E14))
                ) {
                    Text("Decline / Close Receipt", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// TAB 3: OWNER OPERATIONS CONTROL SCREEN
// -----------------------------------------------------------------------------
@Composable
fun MerchantDashboardScreen(
    products: List<Product>,
    totalRevenue: Double,
    netProfit: Double,
    totalExpenses: Double,
    lowStockAlertsCount: Int,
    salesHistory: List<Sale>,
    expensesHistory: List<Expense>,
    showUploadForm: Boolean,
    onToggleUploadForm: (Boolean) -> Unit,
    onAddProduct: (name: String, cost: Double, sell: Double, cat: String, stock: Double, material: String, dimensions: String, desc: String) -> Unit,
    onDeleteProduct: (Product) -> Unit
) {
    var assetName by remember { mutableStateOf("") }
    var assetSellPrice by remember { mutableStateOf("") }
    var assetCostPrice by remember { mutableStateOf("") }
    var assetCategory by remember { mutableStateOf("Living Room") }
    var assetStockQuantity by remember { mutableStateOf("4") }
    var assetMaterial by remember { mutableStateOf("Teak Wood") }
    var assetDimensions by remember { mutableStateOf("180x90x75 cm") }
    var assetDescription by remember { mutableStateOf("") }

    val sections = listOf("Living Room", "Bedroom", "Dining", "Office", "Custom Accent")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "FA Merchant Central",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF2C1E14)
                    )
                    Text(
                        text = "Manage products, track finance, and oversee uploads",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }

                Button(
                    onClick = { onToggleUploadForm(!showUploadForm) },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B4513))
                ) {
                    Icon(imageVector = if (showUploadForm) Icons.Default.Close else Icons.Default.Add, contentDescription = "Toggle")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = if (showUploadForm) "Close" else "Upload", fontSize = 12.sp)
                }
            }
        }

        if (showUploadForm) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFB8860B).copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "WOODWORK ASSET CONFIGURATION",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF8B4513),
                            letterSpacing = 1.sp
                        )

                        OutlinedTextField(
                            value = assetName,
                            onValueChange = { assetName = it },
                            label = { Text("Furniture Item Name (e.g. Traditional Teak Sofa)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp)
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = assetCostPrice,
                                onValueChange = { assetCostPrice = it },
                                label = { Text("Material Timber Cost (GH₵)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp)
                            )
                            OutlinedTextField(
                                value = assetSellPrice,
                                onValueChange = { assetSellPrice = it },
                                label = { Text("Retail Catalog Price (GH₵)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = assetMaterial,
                                onValueChange = { assetMaterial = it },
                                label = { Text("Timber Wood Style") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp)
                            )
                            OutlinedTextField(
                                value = assetDimensions,
                                onValueChange = { assetDimensions = it },
                                label = { Text("Size Dimensions") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp)
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = assetStockQuantity,
                                onValueChange = { assetStockQuantity = it },
                                label = { Text("Initial Stock (Pcs)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp)
                            )

                            Box(modifier = Modifier.weight(1.2f)) {
                                OutlinedTextField(
                                    value = assetCategory,
                                    onValueChange = { assetCategory = it },
                                    label = { Text("Section Category") },
                                    readOnly = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    trailingIcon = {
                                        IconButton(onClick = {
                                            val currentIdx = sections.indexOf(assetCategory)
                                            val nextIdx = (currentIdx + 1) % sections.size
                                            assetCategory = sections[nextIdx]
                                        }) {
                                            Icon(Icons.Default.Refresh, contentDescription = "Toggle Section")
                                        }
                                    },
                                    shape = RoundedCornerShape(8.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = assetDescription,
                            onValueChange = { assetDescription = it },
                            label = { Text("Catalog detailed highlights and finish description") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        )

                        Button(
                            onClick = {
                                val cost = assetCostPrice.toDoubleOrNull() ?: 0.0
                                val retail = assetSellPrice.toDoubleOrNull() ?: 0.0
                                val stocks = assetStockQuantity.toDoubleOrNull() ?: 1.0

                                if (assetName.isBlank() || retail <= 0.0) {
                                    return@Button
                                }

                                onAddProduct(
                                    assetName,
                                    cost,
                                    retail,
                                    assetCategory,
                                    stocks,
                                    assetMaterial,
                                    assetDimensions,
                                    if (assetDescription.isBlank()) "Handcrafted seasoned premium luxury Ghanaian timber piece." else assetDescription
                                )

                                assetName = ""
                                assetSellPrice = ""
                                assetCostPrice = ""
                                assetStockQuantity = "4"
                                assetDescription = ""
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C1E14))
                        ) {
                            Text(text = "UPLOAD TIMBER ASSET ON STOREFRONT", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.White)
                        }
                    }
                }
            }
        }

        // Live Financial KPIS
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1F1105)), // Dark Walnut
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "FA Vision Store Analytics (Live ERP)",
                        color = Color(0xFFD4AF37),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "GROSS REVENUE", color = Color.White.copy(alpha = 0.6f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "GH₵ " + String.format("%,.0f", totalRevenue),
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "OPERATION NET PROFIT", color = Color.White.copy(alpha = 0.6f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "GH₵ " + String.format("%,.0f", netProfit),
                                color = Color(0xFF34D399),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "RAW TIMBER INVESTMENT", color = Color.White.copy(alpha = 0.6f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "GH₵ " + String.format("%,.0f", totalExpenses),
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "LOW STOCK HAZARDS", color = Color.White.copy(alpha = 0.6f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "$lowStockAlertsCount Items Alert",
                                color = if (lowStockAlertsCount > 0) Color(0xFFF87171) else Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Showroom Inventory Listings",
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF2C1E14)
            )
        }

        if (products.isEmpty()) {
            item {
                Text(text = "No products loaded. Tap 'Upload' to introduce furniture items.", color = Color.Gray, fontSize = 11.sp)
            }
        } else {
            items(products) { prod ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(0.5.dp, Color.LightGray.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = prod.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF2C1E14))
                            Text(text = "Category: ${prod.category} | Wood: ${prod.material}", fontSize = 10.sp, color = Color.Gray)
                            Text(
                                text = "Unit Price: GH₵ ${prod.sellingPrice} | Material cost: GH₵ ${prod.costPrice}",
                                fontSize = 11.sp,
                                color = Color(0xFF8B4513),
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = if (prod.stockQuantity <= 1.0) Color(0xFFFFEBEE) else Color(0xFFE8F5E9),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "Stock: ${prod.stockQuantity.toInt()}",
                                    color = if (prod.stockQuantity <= 1.0) Color.Red else Color(0xFF2E7D32),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }

                            IconButton(onClick = { onDeleteProduct(prod) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red.copy(alpha = 0.7f))
                            }
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// TAB 4: CRM CLIENTS PROFILES & AUTOMATIC VARIANT TARGET MESSAGE GENERATOR (OWNER SIDE)
// -----------------------------------------------------------------------------
@Composable
fun OwnerCrmCustomerScreen(
    customers: List<CustomerDue>,
    products: List<Product>,
    onRemoveClient: (CustomerDue) -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedClientForAiMarketing by remember { mutableStateOf<CustomerDue?>(null) }
    var runningAiVariantReport by remember { mutableStateOf(false) }
    var aiDraftedSmsOutput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Customer Insights & ERP CRM Contacts",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF2C1E14)
                )
                Text(
                    text = "Analyze signed-in buyer needs and formulate targeted alternative variant items.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }
        }

        if (customers.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(imageVector = Icons.Default.Person, contentDescription = "Nobody", tint = Color.LightGray, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No customer has signed up yet. Go to '🌐 Customer Portal', trigger simulations to register, then check back!",
                            fontSize = 11.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(customers) { client ->
                val designPref = client.name.substringAfter("(").substringBefore(")")

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = client.name,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF2C1E14)
                                )
                                Text(
                                    text = "WhatsApp / Contact: ${client.phone}",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                                Text(
                                    text = "Email coordinates: ${client.email}",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }

                            IconButton(onClick = { onRemoveClient(client) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete customer", tint = Color.Red.copy(alpha = 0.6f))
                            }
                        }

                        // Displaying preference tags
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFFAF7F2),
                            border = BorderStroke(0.5.dp, Color(0xFFD4AF37).copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Star, contentDescription = "Preference Theme", tint = Color(0xFFD4AF37), modifier = Modifier.size(12.dp))
                                Text(
                                    text = "Aesthetic Need: $designPref",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF8B4513)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                selectedClientForAiMarketing = client
                                aiDraftedSmsOutput = ""
                                runningAiVariantReport = true

                                // Call Gemini AI locally to automatically train SMS outreach for other variant options in stock
                                scope.launch {
                                    val key = com.example.BuildConfig.GEMINI_API_KEY
                                    if (key.isBlank() || key == "MY_GEMINI_API_KEY") {
                                        aiDraftedSmsOutput = "Error: Configure GEMINI_API_KEY in the Secrets panel to model targeted alternate products."
                                        runningAiVariantReport = false
                                        return@launch
                                    }

                                    val crmPromptContext = buildString {
                                        appendLine("You are an automated marketing strategist specialized in fine luxury timber crafts for 'FA Vision Enterprise' store centered in Accra Spintex Industrial Road, Ghana.")
                                        appendLine("A customer just signed in on our customer portal:")
                                        appendLine("  * Customer Name: ${client.name}")
                                        appendLine("  * WhatsApp Contact details: ${client.phone}")
                                        appendLine("  * Preference theme and requirements: $designPref")
                                        appendLine("\nHere are alternative products from our real available catalog in stock:")
                                        products.forEach { prod ->
                                            appendLine("  - Item Name: '${prod.name}' Category: ${prod.category}. Made of material/wood: ${prod.material}. Showroom cost: GH₵ ${prod.sellingPrice}. Details: ${prod.description}")
                                        }
                                        appendLine("\nCOMPREHENSIVELY WRITE A DETAILED READY-TO-SEND SMS OUTREACH FOR THE OWNER TO EMAIL/WHATSAPP THIS CLIENT.")
                                        appendLine("The goal is to automatically recommend of an alternative product from high-quality wooden material structures we have online (e.g. if their sign-up is Contemporary Velvet, recommend Teak Couches, or alternate Bedframe options as a variant wood accessory).")
                                        appendLine("THE MESSAGE MUST INCLUDE DIRECTLY:")
                                        appendLine("1. A personalized tone referencing their name and preference theme.")
                                        appendLine("2. A vivid recommendation of an available alternative wood variant item in our stock.")
                                        appendLine("3. A Clear Call To Action (CTA): 'WhatsApp or Call us on +233-FAVISION to customize fabric styles or arrange zero-loading deliveries!'")
                                        appendLine("4. Complete physical showroom coordinates in Ghana: Accra Spintex road opposite East Legon exit.")
                                        appendLine("5. A list of products with priced catalogs.")
                                        appendLine("\nDraft this detailed SMS below cleanly in 2 scannable bulletins. Speak professionally and elegantly.")
                                    }

                                    try {
                                        val req = GeminiRequest(
                                            contents = listOf(Content(parts = listOf(Part(text = crmPromptContext)))),
                                            systemInstruction = Content(
                                                parts = listOf(Part(text = "You represent the luxury FA Vision timber furniture store based in Accra Spintex Rd, Ghana."))
                                            )
                                        )
                                        val resp = GeminiClient.service.generateContent(key, req)
                                        val sms = resp.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                                            ?: "Customer Outreach compiled successfully! Contact ${client.phone}."
                                        aiDraftedSmsOutput = sms
                                    } catch (e: Exception) {
                                        aiDraftedSmsOutput = "Encountered a prompt processing exception: ${e.localizedMessage}. Please retry!"
                                    }
                                    runningAiVariantReport = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C1E14)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Send, contentDescription = "Draft Outreach", modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Model AI Variant Outreach Message", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Expanded visualizer card for modeled marketing sms copy
        if (selectedClientForAiMarketing != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFBF4E7)),
                    border = BorderStroke(1.dp, Color(0xFFD4AF37).copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "MODELED OUTREACH TO: ${selectedClientForAiMarketing?.name?.split(" ")?.first()}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF8B4513),
                                letterSpacing = 0.5.sp
                            )

                            IconButton(onClick = { selectedClientForAiMarketing = null }) {
                                Icon(Icons.Default.Close, contentDescription = "Close box", tint = Color.Gray, modifier = Modifier.size(16.dp))
                            }
                        }

                        if (runningAiVariantReport) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF8B4513))
                                Text("Analyzing CRM preferences via Gemini API...", fontSize = 12.sp, color = Color.Gray)
                            }
                        } else {
                            SelectionContainer {
                                Text(
                                    text = aiDraftedSmsOutput,
                                    fontSize = 11.sp,
                                    color = Color(0xFF2C1E14),
                                    lineHeight = 15.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
