package com.digitaltechdynamics.digiposmobile.data

import android.content.Context
import androidx.room.*
import androidx.sqlite.db.SupportSQLiteDatabase
import com.digitaltechdynamics.digiposmobile.security.PinHasher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        User::class,
        Product::class,
        SalesTransaction::class,
        TransactionItem::class,
        AuditLog::class,
        StoreSettings::class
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
    abstract fun storeSettingsDao(): StoreSettingsDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "digipos_database_v2" // Updated name to trigger fresh seeding with new schema seamlessly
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

suspend fun populateInitialData(db: AppDatabase) {
    val userDao = db.userDao()
    val productDao = db.productDao()
    val auditLogDao = db.auditLogDao()

    if (userDao.getUserCount() == 0) {
        // Seed Manager John
        userDao.insertUser(
            User(
                employeeCode = "MGR001",
                fullName = "John",
                role = UserRole.MANAGER,
                pinHash = PinHasher.hashPin("123456")
            )
        )
        // Seed Cashier Mary
        userDao.insertUser(
            User(
                employeeCode = "CSH001",
                fullName = "Mary",
                role = UserRole.CASHIER,
                pinHash = PinHasher.hashPin("0000")
            )
        )
        // Seed Cashier Peter
        userDao.insertUser(
            User(
                employeeCode = "CSH002",
                fullName = "Peter",
                role = UserRole.CASHIER,
                pinHash = PinHasher.hashPin("1111")
            )
        )

        auditLogDao.insertLog(
            AuditLog(
                actionName = "SYSTEM_SEED",
                userEmployeeCode = "SYSTEM",
                userFullName = "SYSTEM SEEDER",
                details = "Seeded core POS users (John [MGR001], Mary [CSH001], Peter [CSH002]) with PBKDF2 hashed PIN protection."
            )
        )
    }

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
            Product("6001234567009", "MILK-500", "Dairibord Chimombe Milk 500ml", "Dairy", 0.65, 0.95, 2, 5),
            Product("6001234567010", "SALT-1K", "Royal Fine Salt 1kg", "Pantry", 0.40, 0.70, 45, 10)
        )
        for (prod in sampleProducts) {
            productDao.insertProduct(prod)
        }

        auditLogDao.insertLog(
            AuditLog(
                actionName = "SYSTEM_SEED",
                userEmployeeCode = "SYSTEM",
                userFullName = "SYSTEM SEEDER",
                details = "Seeded 10 standard Zimbabwean retail products."
            )
        )
    }
}
