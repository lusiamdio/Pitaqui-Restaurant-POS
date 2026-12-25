package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cached_products")
data class CachedProductEntity(
    @PrimaryKey val id: String,
    val userId: String = "",
    val name: String,
    val sku: String,
    val category: String,
    val price: Double,
    val costPrice: Double,
    val taxRate: Double,
    val station: String,
    val available: Boolean,
    val favorite: Boolean,
    val imageKey: String,
    val description: String,
    val recipeSummary: String,
    val marketplacePublished: Boolean,
    val cachedAtMillis: Long,
)

@Entity(tableName = "pending_transactions")
data class PendingTransactionEntity(
    @PrimaryKey val idempotencyKey: String,
    val userId: String = "",
    val orderNumber: String,
    val orderType: String,
    val paymentMethod: String,
    val tableId: String,
    val tableName: String,
    val customerName: String,
    val customerPhone: String,
    val branchId: String,
    val cashierName: String,
    val station: String,
    val itemsSummary: String,
    val itemCount: Long,
    val subtotal: Double,
    val discount: Double,
    val tax: Double,
    val serviceCharge: Double,
    val deliveryFee: Double,
    val costTotal: Double,
    val total: Double,
    val amountPaid: Double,
    val changeDue: Double,
    val notes: String,
    val syncStatus: String, // PENDING, SYNCED, CONFLICT
    val billable: Boolean = true,
    val createdAtMillis: Long,
)

@Dao
interface OfflineDao {
    @Query("SELECT * FROM cached_products WHERE userId = :userId ORDER BY name ASC")
    fun observeCachedProducts(userId: String): Flow<List<CachedProductEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProducts(items: List<CachedProductEntity>)

    @Query("DELETE FROM cached_products WHERE userId = :userId")
    suspend fun clearProducts(userId: String)

    @Query("SELECT * FROM pending_transactions WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observePendingTransactions(userId: String): Flow<List<PendingTransactionEntity>>

    @Query("SELECT * FROM pending_transactions WHERE userId = :userId AND syncStatus = 'PENDING' ORDER BY createdAtMillis ASC")
    suspend fun getUnsyncedTransactions(userId: String): List<PendingTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPendingTransaction(tx: PendingTransactionEntity): Long

    @Query("UPDATE pending_transactions SET syncStatus = :status WHERE idempotencyKey = :key")
    suspend fun updateTransactionStatus(key: String, status: String)

    @Query("DELETE FROM pending_transactions WHERE userId = :userId AND syncStatus = 'SYNCED'")
    suspend fun purgeSyncedTransactions(userId: String)
}

@Database(
    entities = [CachedProductEntity::class, PendingTransactionEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class PitaquiLocalDatabase : RoomDatabase() {
    abstract fun offlineDao(): OfflineDao

    companion object {
        @Volatile
        private var INSTANCE: PitaquiLocalDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cached_products ADD COLUMN userId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE pending_transactions ADD COLUMN userId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE pending_transactions ADD COLUMN billable INTEGER NOT NULL DEFAULT 1")
            }
        }

        fun getInstance(context: Context): PitaquiLocalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PitaquiLocalDatabase::class.java,
                    "pitaqui_offline.db",
                ).addMigrations(MIGRATION_1_2).build().also { INSTANCE = it }
            }
        }
    }
}
