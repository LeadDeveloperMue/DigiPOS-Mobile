package com.example.data

import android.content.Context
import androidx.room.*
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        User::class,
        Product::class,
        SalesTransaction::class,
        TransactionItem::class,
        AuditLog::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun productDao(): ProductDao
    abstract fun salesTransactionDao(): SalesTransactionDao
    abstract fun auditLogDao(): AuditLogDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "digipos_database"
                )
                .addCallback(DatabaseCallback(scope))
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateInitialData(database)
                }
            }
        }
    }
}

class Converters {
    @TypeConverter
    fun fromUserRole(role: UserRole): String {
        return role.name
    }

    @TypeConverter
    fun toUserRole(role: String): UserRole {
        return UserRole.valueOf(role)
    }
}

// Global data seeder to guarantee working user login and initial products demo
suspend fun populateInitialData(db: AppDatabase) {
    val userDao = db.userDao()
    val productDao = db.productDao()
    val auditLogDao = db.auditLogDao()

    if (userDao.getUserCount() == 0) {
        // Seed Manager
        userDao.insertUser(
            User(
                username = "admin",
                passwordHash = User.hashPassword("1234"), // Defaults to 1234
                role = UserRole.MANAGER
            )
        )
        // Seed Cashier
        userDao.insertUser(
            User(
                username = "cashier",
                passwordHash = User.hashPassword("0000"), // Defaults to 0000
                role = UserRole.CASHIER
            )
        )

        auditLogDao.insertLog(
            AuditLog(
                actionName = "SYSTEM_SEED",
                details = "Seeded default users: Manager (admin/1234), Cashier (cashier/0000)",
                userOperator = "SYSTEM"
            )
        )
    }

    // Seed some general dealer products typical for small shops in Zimbabwe
    val existingProdDirect = productDao.getAllProductsDirect()
    if (existingProdDirect.isEmpty()) {
        val sampleProducts = listOf(
            Product("6001234567001", "MAZ-2L", "Mazoe Blackberry Cordial 2L", "Beverages", 3.20, 4.50, 25, 5),
            Product("6001234567002", "MAZ-2LO", "Mazoe Orange Cordial 2L", "Beverages", 3.20, 4.50, 40, 8),
            Product("6001234567003", "SUG-2K", "Huletts White Sugar 2kg", "Pantry", 2.10, 2.80, 50, 10),
            Product("6001234567004", "FLO-2K", "Gloria Self Raising Flour 2kg", "Pantry", 2.20, 3.10, 15, 5),
            Product("6001234567005", "OIL-2L", "Zimgold Cooking Oil 2L", "Pantry", 3.40, 4.20, 30, 6),
            Product("6001234567006", "SOAP-CR", "Geisha Green Soap Bar", "Hygiene", 0.90, 1.40, 60, 12),
            Product("6001234567007", "TEA-BL", "Tanganda Tea Bags 100s", "Beverages", 1.50, 2.30, 20, 4),
            Product("6001234567008", "MEAL-10", "Red Seal Roller Meal 10kg", "Pantry", 5.00, 6.50, 8, 3),
            Product("6001234567009", "MILK-500", "Dairibord Chimombe Milk 500ml", "Dairy", 0.65, 0.95, 2, 5), // Already triggers low stock alert!
            Product("6001234567010", "SALT-1K", "Royal Fine Salt 1kg", "Pantry", 0.40, 0.70, 45, 10)
        )
        for (prod in sampleProducts) {
            productDao.insertProduct(prod)
        }

        auditLogDao.insertLog(
            AuditLog(
                actionName = "SYSTEM_SEED",
                details = "Seeded 10 standard Zimbabwean retail products",
                userOperator = "SYSTEM"
            )
        )
    }
}
