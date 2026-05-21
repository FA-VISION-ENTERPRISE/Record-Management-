package com.example.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.GeminiClient
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BusinessViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = BusinessRepository(db.businessDao())

    // -------------------------------------------------------------
    // Core Flows from Room Database
    // -------------------------------------------------------------
    val products: StateFlow<List<Product>> = repository.allProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sales: StateFlow<List<Sale>> = repository.allSales
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenses: StateFlow<List<Expense>> = repository.allExpenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customers: StateFlow<List<CustomerDue>> = repository.allCustomers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // -------------------------------------------------------------
    // Active UI / Interaction States
    // -------------------------------------------------------------
    // POS Cart
    val cart = mutableStateMapOf<Product, Double>() // Map of Product to purchase quantity
    var selectedCustomerForSale by mutableStateOf<CustomerDue?>(null)
    var selectedPaymentMethod by mutableStateOf("Cash")
    var cashierName by mutableStateOf("Ama (Cashier 1)")

    // AI Insight states
    var aiInsightText by mutableStateOf("")
        private set
    var isAiLoading by mutableStateOf(false)
        private set

    // Simple toast status messenger
    var statusMessage by mutableStateOf("")

    // Initialize with demo data if empty so the app has high initial aesthetic quality
    init {
        viewModelScope.launch {
            // Wait for Room database flow to emit the actual list (bypassing stateIn initial value)
            val dbProducts = repository.allProducts.first()
            if (dbProducts.isEmpty()) {
                prepopulateDemoData()
            }
        }
    }

    fun dismissStatus() {
        statusMessage = ""
    }

    // -------------------------------------------------------------
    // Dynamic KPI Computations (State Flows)
    // -------------------------------------------------------------
    val totalRevenue: StateFlow<Double> = sales.map { list ->
        list.sumOf { it.totalAmount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val itemProfit: StateFlow<Double> = sales.map { list ->
        list.sumOf { it.profitAmount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalExpenses: StateFlow<Double> = expenses.map { list ->
        list.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val netOperatingProfit: StateFlow<Double> = combine(itemProfit, totalExpenses) { profit, expenses ->
        profit - expenses
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val lowStockAlertsCount: StateFlow<Int> = products.map { list ->
        list.count { it.stockQuantity <= it.lowStockThreshold }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val expiringProductsCount: StateFlow<Int> = products.map { list ->
        val safeWindow = System.currentTimeMillis() + (60L * 24 * 60 * 60 * 1000) // 2 months
        list.count { it.expiryDate != null && it.expiryDate <= safeWindow }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalReceivablesOutstanding: StateFlow<Double> = customers.map { list ->
        list.sumOf { it.outstandingBalance }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // -------------------------------------------------------------
    // DB Actions & Modifiers
    // -------------------------------------------------------------
    fun addProduct(
        name: String,
        cost: Double,
        selling: Double,
        category: String,
        stock: Double,
        unit: String,
        expiryDateLong: Long?,
        lowStockLimit: Double,
        material: String = "Teak Wood",
        dimensions: String = "Standard Dimensions",
        description: String = "Premium handcrafted local furniture piece."
    ) {
        viewModelScope.launch {
            val product = Product(
                name = name,
                costPrice = cost,
                sellingPrice = selling,
                category = category,
                stockQuantity = stock,
                unitType = unit,
                expiryDate = expiryDateLong,
                lowStockThreshold = lowStockLimit,
                material = material,
                dimensions = dimensions,
                description = description
            )
            repository.insertProduct(product)
            statusMessage = "Added inventory: $name ($stock $unit)"
        }
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            repository.deleteProductById(product.id)
            statusMessage = "Removed ${product.name} from directory"
        }
    }

    fun addExpense(category: String, amount: Double, desc: String) {
        viewModelScope.launch {
            repository.insertExpense(
                Expense(category = category, amount = amount, description = desc)
            )
            statusMessage = "Recorded operating expense: ₵$amount on $category"
        }
    }

    fun addCustomer(name: String, phone: String, email: String, startingDebt: Double) {
        viewModelScope.launch {
            repository.insertCustomer(
                CustomerDue(name = name, phone = phone, email = email, outstandingBalance = startingDebt)
            )
            statusMessage = "Registered customer: $name"
        }
    }

    fun removeCustomer(id: Int) {
        viewModelScope.launch {
            repository.deleteCustomerById(id)
            statusMessage = "Deleted customer profile"
        }
    }

    // -------------------------------------------------------------
    // POS Cart Operations
    // -------------------------------------------------------------
    fun addToCart(product: Product, qty: Double = 1.0) {
        val currentQty = cart[product] ?: 0.0
        val finalQty = currentQty + qty
        if (finalQty > product.stockQuantity) {
            statusMessage = "⚠️ Alert: Only ${product.stockQuantity} elements left in stock for ${product.name}!"
            cart[product] = product.stockQuantity
        } else {
            cart[product] = finalQty
        }
    }

    fun updateCartQuantity(product: Product, qty: Double) {
        if (qty <= 0.0) {
            cart.remove(product)
        } else if (qty > product.stockQuantity) {
            statusMessage = "⚠️ Maximum available is ${product.stockQuantity}!"
            cart[product] = product.stockQuantity
        } else {
            cart[product] = qty
        }
    }

    fun removeFromCart(product: Product) {
        cart.remove(product)
    }

    fun clearCart() {
        cart.clear()
        selectedCustomerForSale = null
    }

    fun processPOSSale() {
        if (cart.isEmpty()) {
            statusMessage = "Cannot record sale: Cart is currently empty"
            return
        }

        viewModelScope.launch {
            var totalBill = 0.0
            var cumulativeProfit = 0.0
            val summaryParts = mutableListOf<String>()

            // 1. Process and decrement stock for all items
            cart.forEach { (product, quantity) ->
                val lineTotal = product.sellingPrice * quantity
                val lineCost = product.costPrice * quantity
                val lineProfit = lineTotal - lineCost

                totalBill += lineTotal
                cumulativeProfit += lineProfit
                summaryParts.add("${quantity.toInt()}x ${product.name}")

                // Decrement stock in database
                val updatedProduct = product.copy(
                    stockQuantity = maxOf(0.0, product.stockQuantity - quantity)
                )
                repository.insertProduct(updatedProduct)
            }

            val summaryText = summaryParts.joinToString(", ")

            // 2. Insert Sale transaction record
            val receiptCustomerName = selectedCustomerForSale?.name ?: "Walk-in Customer"
            val sale = Sale(
                totalAmount = totalBill,
                profitAmount = cumulativeProfit,
                paymentMethod = selectedPaymentMethod,
                customerName = receiptCustomerName,
                cashierName = cashierName,
                itemsSummary = summaryText
            )
            repository.insertSale(sale)

            // 3. Handle Outstanding Balance update if sold on CRM credit
            if (selectedPaymentMethod == "Credit (Debt)" && selectedCustomerForSale != null) {
                val customer = selectedCustomerForSale!!
                val updatedCustomer = customer.copy(
                    outstandingBalance = customer.outstandingBalance + totalBill,
                    lastPaidDate = System.currentTimeMillis()
                )
                repository.insertCustomer(updatedCustomer)
            }

            // 4. Reset checkout cart
            cart.clear()
            selectedCustomerForSale = null
            statusMessage = "🟢 Sale recorded successfully: ₵$totalBill ($summaryText)"
        }
    }

    // -------------------------------------------------------------
    // Gemini AI Analysis Engine
    // -------------------------------------------------------------
    fun triggerAiInsightAnalysis() {
        viewModelScope.launch {
            isAiLoading = true
            aiInsightText = "Formulating direct report parameters and invoking Prokip AI Consultant..."

            // Compile the current state summary to inform Gemini of actual performance KPIs
            val contextReport = buildString {
                appendLine("Current Operational Financial metrics for 'FA Vision Enterprise':")
                appendLine("- Current Cumulative Sales Revenue: GH₵ ${totalRevenue.value}")
                appendLine("- Total Estimated Stock Unit Margin Profit: GH₵ ${itemProfit.value}")
                appendLine("- Total Shop Operating Expenses Recorded: GH₵ ${totalExpenses.value}")
                appendLine("- Net Business Operating Income (Profit): GH₵ ${netOperatingProfit.value}")
                appendLine("\nInventory Analytics:")
                appendLine("- Unique product ranges: ${products.value.size}")
                appendLine("- Total physical items count: ${products.value.sumOf { it.stockQuantity }} units")
                appendLine("- Low stock critical warnings: ${lowStockAlertsCount.value} items")
                appendLine("- Expiring/Perished in under 60 days: ${expiringProductsCount.value} items")
                appendLine("\nCRM and Receivables:")
                appendLine("- Registered Accounts: ${customers.value.size}")
                appendLine("- Total outstanding credit debt (Receivables): GH₵ ${totalReceivablesOutstanding.value}")

                appendLine("\nRecent Transactions recorded in POS:")
                sales.value.take(5).forEach { sale ->
                    appendLine("  * Sale of GH₵ ${sale.totalAmount} (Profit GH₵ ${sale.profitAmount}) on ${formatTime(sale.timestamp)} via ${sale.paymentMethod}. Customer: ${sale.customerName}, Items: ${sale.itemsSummary}")
                }

                appendLine("\nRecent Business Expenses details:")
                expenses.value.take(5).forEach { exp ->
                    appendLine("  * Expense of GH₵ ${exp.amount} category ${exp.category} on ${formatTime(exp.timestamp)}. Desc: ${exp.description}")
                }
            }

            aiInsightText = GeminiClient.getBusinessAdvice(contextReport)
            isAiLoading = false
        }
    }

    private fun formatTime(millis: Long): String {
        return try {
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(millis))
        } catch (e: Exception) {
            "just now"
        }
    }

    // -------------------------------------------------------------
    // Prepopulation of Demo Data for Exceptional First-Launch UX
    // -------------------------------------------------------------
    private suspend fun prepopulateDemoData() {
        // Sample standard furniture items for FA Vision Enterprise
        val sampleProducts = listOf(
            Product(
                name = "Royal Mahogany Sofa Set",
                costPrice = 2800.00,
                sellingPrice = 4500.00,
                category = "Living Room",
                stockQuantity = 4.0,
                unitType = "Sets",
                expiryDate = null,
                lowStockThreshold = 1.0,
                material = "Mahogany & Linen",
                dimensions = "3-Seater: 210x90x85 cm",
                description = "Magnificent solid mahogany frame upholstered in pristine, stain-resistant cream ivory linen. Features double-padded feather cushions."
            ),
            Product(
                name = "Arched Teak Bedframe",
                costPrice = 1800.00,
                sellingPrice = 2900.00,
                category = "Bedroom",
                stockQuantity = 5.0,
                unitType = "Sets",
                expiryDate = null,
                lowStockThreshold = 1.0,
                material = "Teak Wood",
                dimensions = "King: 200x180x110 cm",
                description = "Modern organic arching headboard hand-planed from mature Ghanaian teakwood. Silent slats design, finished in organic wood wax."
            ),
            Product(
                name = "Lydia Live-Edge Dining Table",
                costPrice = 2200.00,
                sellingPrice = 3600.00,
                category = "Dining",
                stockQuantity = 3.0,
                unitType = "Pcs",
                expiryDate = null,
                lowStockThreshold = 1.0,
                material = "Teak & Black Steel",
                dimensions = "6-Seater: 180x90x76 cm",
                description = "Spectacular rustic teak center dining slab keeping original tree-edge lines, balanced atop industrial-grade matte black steel base legs."
            ),
            Product(
                name = "Executive Sese Carved Desk",
                costPrice = 1200.00,
                sellingPrice = 2100.00,
                category = "Office",
                stockQuantity = 1.0,
                unitType = "Pcs",
                expiryDate = null,
                lowStockThreshold = 2.0, // This will trigger a low stock warning for demo purposes
                material = "Ebony-stained Sese",
                dimensions = "145x70x75 cm",
                description = "Beautiful modern study executive desk carved with traditional Ghanaian geometric prosperity relief patterns. Includes 3 integrated drawers."
            ),
            Product(
                name = "Kente Velvet Accent Ottoman",
                costPrice = 250.00,
                sellingPrice = 480.00,
                category = "Custom Accent",
                stockQuantity = 15.0,
                unitType = "Pcs",
                expiryDate = null,
                lowStockThreshold = 3.0,
                material = "Cedarwood & Velvet",
                dimensions = "Diameter: 55cm, H: 45cm",
                description = "Vibrant handwoven traditional Kente geometric pattern luxury velvet cushion sitting on a sturdy solid cedar cedarwood core."
            )
        )

        sampleProducts.forEach { repository.insertProduct(it) }

        // Sample customers
        val sampleCustomers = listOf(
            CustomerDue(name = "Kofi Mensah (Accra)", phone = "+233 24 345 6789", email = "kofimensah@yahoo.com", outstandingBalance = 1500.00),
            CustomerDue(name = "Dr. Serwaa Boateng", phone = "+233 55 987 6543", email = "dr.boateng@gmail.com", outstandingBalance = 2900.00),
            CustomerDue(name = "Abiba Ofori", phone = "+233 27 112 2334", email = "abiba.ofori@outlook.com", outstandingBalance = 0.00)
        )

        sampleCustomers.forEach { repository.insertCustomer(it) }

        // Sample operating expenses
        val sampleExpenses = listOf(
            Expense(category = "Raw Materials", amount = 1200.00, description = "Premium seasoned Teak and Mahogany wood plank boards from sawing mill"),
            Expense(category = "Salaries", amount = 850.00, description = "Weekly labor disbursement for master carpenters & upholstery polishers"),
            Expense(category = "Transport", amount = 300.00, description = "Delivery of Sovereign Teak Bed group to East Legon residence customer")
        )

        sampleExpenses.forEach { repository.insertExpense(it) }

        // Sample Sales history to populate KPIs initially
        val sampleSales = listOf(
            Sale(totalAmount = 4500.00, profitAmount = 1700.00, paymentMethod = "M-Money (MoMo)", customerName = "Abiba Ofori", cashierName = "FA Shop Mgr", itemsSummary = "1x Royal Mahogany Sofa Set"),
            Sale(totalAmount = 960.00, profitAmount = 460.00, paymentMethod = "Cash", customerName = "Walk-in Customer", cashierName = "Teller Ama", itemsSummary = "2x Kente Velvet Accent Ottoman"),
            Sale(totalAmount = 2900.00, profitAmount = 1100.00, paymentMethod = "Credit (Debt)", customerName = "Dr. Serwaa Boateng", cashierName = "FA Shop Mgr", itemsSummary = "1x Arched Teak Bedframe (Delivered)")
        )

        sampleSales.forEach { repository.insertSale(it) }
    }

    fun clearAllDatabase() {
        viewModelScope.launch {
            // Delete standard mock logs to restart from clean slate
            products.value.forEach { repository.deleteProductById(it.id) }
            customers.value.forEach { repository.deleteCustomerById(it.id) }
            // Drop database recreated with fresh content
            statusMessage = "Cleared Database directories. Reinjected local default categories."
            prepopulateDemoData()
        }
    }
}
