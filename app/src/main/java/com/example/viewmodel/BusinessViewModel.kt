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
            products.first { true } // Wait for flow emission
            // If database is completely vacant, prepopulate with realistic Ghanaian business entries
            if (products.value.isEmpty()) {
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
        lowStockLimit: Double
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
                lowStockThreshold = lowStockLimit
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
        // Sample standard products for Ghanaian merchants
        val sampleProducts = listOf(
            Product(name = "Verna Premium Water 500ml", costPrice = 1.20, sellingPrice = 2.00, category = "Groceries", stockQuantity = 64.0, unitType = "Pieces", expiryDate = System.currentTimeMillis() + (120L * 24 * 60 * 60 * 1000), lowStockThreshold = 10.0),
            Product(name = "Alvaro Malt Drink - Can", costPrice = 4.50, sellingPrice = 7.00, category = "Groceries", stockQuantity = 32.0, unitType = "Pieces", expiryDate = System.currentTimeMillis() + (90L * 24 * 60 * 60 * 1000), lowStockThreshold = 5.0),
            Product(name = "Blue Gate 650VA UPS", costPrice = 320.00, sellingPrice = 450.00, category = "Electronics", stockQuantity = 3.0, unitType = "Pieces", expiryDate = null, lowStockThreshold = 4.0), // Low stock alert trigger
            Product(name = "Sunlight Detergent Powder", costPrice = 4.10, sellingPrice = 6.00, category = "Cosmetics", stockQuantity = 22.0, unitType = "Packs", expiryDate = null, lowStockThreshold = 5.0),
            Product(name = "Ghana Kings Rice 5Kg", costPrice = 85.00, sellingPrice = 110.00, category = "Groceries", stockQuantity = 8.0, unitType = "Packs", expiryDate = System.currentTimeMillis() + (15L * 24 * 60 * 60 * 1000), lowStockThreshold = 3.0), // Expiring soon warning
            Product(name = "Cerelac Millet 400g", costPrice = 28.00, sellingPrice = 38.00, category = "Groceries", stockQuantity = 1.0, unitType = "Pieces", expiryDate = System.currentTimeMillis() + (45L * 24 * 60 * 60 * 1000), lowStockThreshold = 5.0) // Low stock AND expiring soon
        )

        sampleProducts.forEach { repository.insertProduct(it) }

        // Sample customers
        val sampleCustomers = listOf(
            CustomerDue(name = "Kwame Mensah Enterprise", phone = "0243456789", email = "kwame@mensah.com", outstandingBalance = 480.00),
            CustomerDue(name = "Ama Serwah Shop", phone = "0559876543", email = "ama.serwah@gmail.com", outstandingBalance = 150.00),
            CustomerDue(name = "Kofi Asante", phone = "0271122334", email = "kofi.asante@yahoo.com", outstandingBalance = 0.00)
        )

        sampleCustomers.forEach { repository.insertCustomer(it) }

        // Sample operating expenses
        val sampleExpenses = listOf(
            Expense(category = "Transport", amount = 120.00, description = "Diesel fuel transport to Accra Wholesale Market"),
            Expense(category = "Salaries", amount = 350.00, description = "Weekly part-time helper salary disbursement"),
            Expense(category = "Electricity", amount = 180.00, description = "Prepaid ECG meter voucher recharge")
        )

        sampleExpenses.forEach { repository.insertExpense(it) }

        // Sample Sales history to populate KPIs initially
        val sampleSales = listOf(
            Sale(totalAmount = 220.00, profitAmount = 50.00, paymentMethod = "Cash", customerName = "Walk-in Customer", cashierName = "Ama (Cashier 1)", itemsSummary = "2x Ghana Kings Rice"),
            Sale(totalAmount = 140.00, profitAmount = 40.00, paymentMethod = "M-Money (MoMo)", customerName = "Kofi Asante", cashierName = "Ama (Cashier 1)", itemsSummary = "20x Alvaro Malt Drink, 1x Sunlight"),
            Sale(totalAmount = 450.00, profitAmount = 130.00, paymentMethod = "Credit (Debt)", customerName = "Kwame Mensah Enterprise", cashierName = "Yaw (Manager)", itemsSummary = "1x Blue Gate 650VA UPS"),
            Sale(totalAmount = 16.00, profitAmount = 6.40, paymentMethod = "Cash", customerName = "Walk-in Customer", cashierName = "Ama (Cashier 1)", itemsSummary = "8x Verna Premium Water")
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
