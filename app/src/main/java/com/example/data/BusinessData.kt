package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

// ==========================================
// 1. Entities
// ==========================================

@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val costPrice: Double,      // Cost to purchase/produce
    val sellingPrice: Double,   // Retail Furniture catalog price
    val category: String,       // e.g. "Living Room", "Bedroom", "Dining", "Office", "Custom"
    val stockQuantity: Double,  // Total units available
    val unitType: String = "Pcs", // Unit of scale
    val expiryDate: Long? = null, // Optional/Unused for furniture
    val lowStockThreshold: Double = 2.0,
    val material: String = "Sese Wood", // e.g. Solid Mahogany, Teak, Leather, Linen, Sese Wood
    val dimensions: String = "Standard Dimensions",
    val description: String = "Premium handcrafted Ghanaian furniture piece styled with absolute ergonomic comfort and lifetime durability in mind."
)

@Entity(tableName = "sales")
data class Sale(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val totalAmount: Double,
    val profitAmount: Double,
    val paymentMethod: String,  // "Cash", "M-Money (MoMo)", "Credit (Debt)", "Bank Card"
    val customerName: String,
    val cashierName: String,
    val itemsSummary: String   // Semicolon/comma separated string: e.g. "2x Malt, 3x Milk"
)

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val category: String,       // "Salaries", "Rent", "Electricity", "Transport", "Taxes", "Other"
    val amount: Double,
    val description: String
)

@Entity(tableName = "customers")
data class CustomerDue(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val phone: String,
    val email: String,
    val outstandingBalance: Double, // Receivables to be recovered
    val lastPaidDate: Long = System.currentTimeMillis()
)

// ==========================================
// 2. Data Access Object (DAO)
// ==========================================

@Dao
interface BusinessDao {
    // Products
    @Query("SELECT * FROM products ORDER BY name ASC")
    fun getAllProducts(): Flow<List<Product>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: Product)

    @Update
    suspend fun updateProduct(product: Product)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteProductById(id: Int)

    // Sales
    @Query("SELECT * FROM sales ORDER BY timestamp DESC")
    fun getAllSales(): Flow<List<Sale>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSale(sale: Sale)

    // Expenses
    @Query("SELECT * FROM expenses ORDER BY timestamp DESC")
    fun getAllExpenses(): Flow<List<Expense>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: Expense)

    // Customers (CRM)
    @Query("SELECT * FROM customers ORDER BY outstandingBalance DESC")
    fun getAllCustomers(): Flow<List<CustomerDue>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerDue)

    @Update
    suspend fun updateCustomer(customer: CustomerDue)

    @Query("DELETE FROM customers WHERE id = :id")
    suspend fun deleteCustomerById(id: Int)
}

// ==========================================
// 3. Database
// ==========================================

@Database(entities = [Product::class, Sale::class, Expense::class, CustomerDue::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun businessDao(): BusinessDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "favision_business_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

// ==========================================
// 4. Repository Pattern
// ==========================================

class BusinessRepository(private val dao: BusinessDao) {
    val allProducts: Flow<List<Product>> = dao.getAllProducts()
    val allSales: Flow<List<Sale>> = dao.getAllSales()
    val allExpenses: Flow<List<Expense>> = dao.getAllExpenses()
    val allCustomers: Flow<List<CustomerDue>> = dao.getAllCustomers()

    suspend fun insertProduct(product: Product) = dao.insertProduct(product)
    suspend fun updateProduct(product: Product) = dao.updateProduct(product)
    suspend fun deleteProductById(id: Int) = dao.deleteProductById(id)

    suspend fun insertSale(sale: Sale) = dao.insertSale(sale)
    suspend fun insertExpense(expense: Expense) = dao.insertExpense(expense)

    suspend fun insertCustomer(customer: CustomerDue) = dao.insertCustomer(customer)
    suspend fun updateCustomer(customer: CustomerDue) = dao.updateCustomer(customer)
    suspend fun deleteCustomerById(id: Int) = dao.deleteCustomerById(id)
}
