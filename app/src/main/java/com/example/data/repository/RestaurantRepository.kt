package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.local.CachedProductEntity
import com.example.data.local.OfflineDao
import com.example.data.local.PendingTransactionEntity
import com.example.data.model.AuditLog
import com.example.data.model.Branch
import com.example.data.model.CashShift
import com.example.data.model.Customer
import com.example.data.model.DiningTable
import com.example.data.model.Employee
import com.example.data.model.Expense
import com.example.data.model.InventoryItem
import com.example.data.model.OnboardingSubmission
import com.example.data.model.OrderRecord
import com.example.data.model.Product
import com.example.data.model.PurchaseOrder
import com.example.data.model.RestaurantProfile
import com.example.data.model.StockMovement
import com.example.data.model.Supplier
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class RestaurantRepository(
    private val db: FirebaseFirestore,
    private val offlineDao: OfflineDao,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context, offlineDao: OfflineDao) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
        offlineDao = offlineDao,
    )

    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userCol(uid: String, name: String) =
        db.collection("users").document(uid).collection(name)

    private fun cleanMap(pairs: Map<String, Any?>): Map<String, Any> {
        val result = mutableMapOf<String, Any>()
        pairs.forEach { (k, v) -> if (v != null) result[k] = v }
        return result
    }

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, path: String): Flow<T> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, OperationType.LIST, path)
            }
            throw error
        }

    // --- Real-time Firestore observers ---
    fun observeProfile(uid: String): Flow<RestaurantProfile?> = flow {
        val path = "users/$uid/settings/profile"
        emitAll(
            userCol(uid, "settings").document("profile")
                .snapshots()
                .map { snap -> snap.toObject(RestaurantProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, path),
        )
    }

    fun observeBranches(uid: String): Flow<List<Branch>> = flow {
        val path = "users/$uid/branches"
        emitAll(
            userCol(uid, "branches").snapshots()
                .map { it.toObjects(Branch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, path),
        )
    }

    fun observeProducts(uid: String): Flow<List<Product>> = flow {
        val path = "users/$uid/products"
        emitAll(
            userCol(uid, "products").snapshots()
                .map { snap ->
                    val list = snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    offlineDao.upsertProducts(
                        list.map { p ->
                            CachedProductEntity(
                                id = p.id,
                                userId = uid,
                                name = p.name,
                                sku = p.sku,
                                category = p.category,
                                price = p.price,
                                costPrice = p.costPrice,
                                taxRate = p.taxRate,
                                station = p.station,
                                available = p.available,
                                favorite = p.favorite,
                                imageKey = p.imageKey,
                                description = p.description,
                                recipeSummary = p.recipeSummary,
                                marketplacePublished = p.marketplacePublished,
                                cachedAtMillis = System.currentTimeMillis(),
                            )
                        },
                    )
                    list.sortedBy { it.name }
                }
                .logFirestoreErrors(uid, path),
        )
    }

    fun observeCachedProducts(uid: String): Flow<List<Product>> =
        offlineDao.observeCachedProducts(uid).map { rows ->
            rows.map { r ->
                Product(
                    id = r.id,
                    sku = r.sku,
                    name = r.name,
                    category = r.category,
                    price = r.price,
                    costPrice = r.costPrice,
                    taxRate = r.taxRate,
                    station = r.station,
                    available = r.available,
                    favorite = r.favorite,
                    imageKey = r.imageKey,
                    description = r.description,
                    recipeSummary = r.recipeSummary,
                    marketplacePublished = r.marketplacePublished,
                )
            }
        }

    fun observePendingTransactions(uid: String): Flow<List<PendingTransactionEntity>> =
        offlineDao.observePendingTransactions(uid)

    fun observeOrders(uid: String): Flow<List<OrderRecord>> = flow {
        val path = "users/$uid/orders"
        emitAll(
            userCol(uid, "orders").snapshots()
                .map { snap ->
                    snap.toObjects(OrderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, path),
        )
    }

    fun observeTables(uid: String): Flow<List<DiningTable>> = flow {
        val path = "users/$uid/tables"
        emitAll(
            userCol(uid, "tables").snapshots()
                .map { snap ->
                    snap.toObjects(DiningTable::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.number }
                }
                .logFirestoreErrors(uid, path),
        )
    }

    fun observeInventory(uid: String): Flow<List<InventoryItem>> = flow {
        val path = "users/$uid/inventory"
        emitAll(
            userCol(uid, "inventory").snapshots()
                .map { snap ->
                    snap.toObjects(InventoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name }
                }
                .logFirestoreErrors(uid, path),
        )
    }

    fun observeStockMovements(uid: String): Flow<List<StockMovement>> = flow {
        val path = "users/$uid/stock_movements"
        emitAll(
            userCol(uid, "stock_movements").snapshots()
                .map { snap ->
                    snap.toObjects(StockMovement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, path),
        )
    }

    fun observeSuppliers(uid: String): Flow<List<Supplier>> = flow {
        val path = "users/$uid/suppliers"
        emitAll(
            userCol(uid, "suppliers").snapshots()
                .map { snap ->
                    snap.toObjects(Supplier::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name }
                }
                .logFirestoreErrors(uid, path),
        )
    }

    fun observePurchaseOrders(uid: String): Flow<List<PurchaseOrder>> = flow {
        val path = "users/$uid/purchase_orders"
        emitAll(
            userCol(uid, "purchase_orders").snapshots()
                .map { snap ->
                    snap.toObjects(PurchaseOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, path),
        )
    }

    fun observeCustomers(uid: String): Flow<List<Customer>> = flow {
        val path = "users/$uid/customers"
        emitAll(
            userCol(uid, "customers").snapshots()
                .map { snap ->
                    snap.toObjects(Customer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.lifetimeValue }
                }
                .logFirestoreErrors(uid, path),
        )
    }

    fun observeEmployees(uid: String): Flow<List<Employee>> = flow {
        val path = "users/$uid/employees"
        emitAll(
            userCol(uid, "employees").snapshots()
                .map { snap ->
                    snap.toObjects(Employee::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name }
                }
                .logFirestoreErrors(uid, path),
        )
    }

    fun observeShifts(uid: String): Flow<List<CashShift>> = flow {
        val path = "users/$uid/shifts"
        emitAll(
            userCol(uid, "shifts").snapshots()
                .map { snap ->
                    snap.toObjects(CashShift::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.openedAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, path),
        )
    }

    fun observeExpenses(uid: String): Flow<List<Expense>> = flow {
        val path = "users/$uid/expenses"
        emitAll(
            userCol(uid, "expenses").snapshots()
                .map { snap ->
                    snap.toObjects(Expense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, path),
        )
    }

    fun observeAuditLogs(uid: String): Flow<List<AuditLog>> = flow {
        val path = "users/$uid/audit_logs"
        emitAll(
            userCol(uid, "audit_logs").snapshots()
                .map { snap ->
                    snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, path),
        )
    }

    // --- Profile & Settings ---
    suspend fun ensureProfileExists(uid: String, displayName: String?): Result<Unit> {
        val docRef = userCol(uid, "settings").document("profile")
        return try {
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = cleanMap(
                    mapOf(
                        "userId" to uid,
                        "businessName" to displayName?.trim().orEmpty(),
                        "nif" to "",
                        "phone" to "",
                        "address" to "",
                        "currency" to "AOA",
                        "language" to "pt-AO",
                        "timezone" to "Africa/Luanda",
                        "plan" to "ENTERPRISE",
                        "marketplaceEnabled" to true,
                        "seeded" to false,
                        "taxRate" to 14.0,
                        "serviceChargeRate" to 5.0,
                        "deliveryFee" to 1500.0,
                        "promoCodes" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Onboarding (atomic batch commit aligned with firestore.rules) ---
    suspend fun completeOnboarding(
        submission: OnboardingSubmission,
        actorName: String,
    ): Result<String> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val cleanName = submission.businessName.trim().take(120)
        val cleanBranchName = submission.branchName.trim().take(100)
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Restaurant name is required."))
        }
        if (cleanBranchName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Primary branch name is required."))
        }
        val safeCountry = if (submission.countryCode in listOf("AO", "ZA", "MZ")) submission.countryCode else "AO"
        val safeCurrency = if (submission.currency in listOf("AOA", "MZN", "USD", "ZAR", "EUR")) submission.currency else "AOA"
        val safeLang = if (submission.language in listOf("pt-AO", "pt-MZ", "en")) submission.language else "pt-AO"
        val safePlan = if (submission.plan in listOf("STARTER", "PROFESSIONAL", "ENTERPRISE")) submission.plan else "ENTERPRISE"
        val safeTax = submission.taxRate.coerceIn(0.0, 50.0)
        val safeService = submission.serviceChargeRate.coerceIn(0.0, 30.0)
        val safeDelivery = submission.deliveryFee.coerceAtLeast(0.0)

        val profileRef = userCol(uid, "settings").document("profile")
        val branchRef = userCol(uid, "branches").document()
        val auditRef = userCol(uid, "audit_logs").document()

        return try {
            val existingProfile = profileRef.get().await()
            val batch = db.batch()

            if (existingProfile.exists()) {
                batch.update(
                    profileRef,
                    cleanMap(
                        mapOf(
                            "businessName" to cleanName,
                            "businessType" to submission.businessType.trim().take(60),
                            "nif" to submission.nif.trim().take(40),
                            "phone" to submission.phone.trim().take(40),
                            "address" to submission.address.trim().take(240),
                            "countryCode" to safeCountry,
                            "currency" to safeCurrency,
                            "language" to safeLang,
                            "timezone" to submission.timezone.trim().take(60).ifBlank { "Africa/Luanda" },
                            "plan" to safePlan,
                            "marketplaceEnabled" to submission.marketplaceEnabled,
                            "seeded" to false,
                            "onboardingCompleted" to true,
                            "taxRate" to safeTax,
                            "serviceChargeRate" to safeService,
                            "deliveryFee" to safeDelivery,
                            "promoCodes" to submission.promoCodes.trim().take(400),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    ),
                )
            } else {
                batch.set(
                    profileRef,
                    cleanMap(
                        mapOf(
                            "userId" to uid,
                            "businessName" to cleanName,
                            "businessType" to submission.businessType.trim().take(60),
                            "nif" to submission.nif.trim().take(40),
                            "phone" to submission.phone.trim().take(40),
                            "address" to submission.address.trim().take(240),
                            "countryCode" to safeCountry,
                            "currency" to safeCurrency,
                            "language" to safeLang,
                            "timezone" to submission.timezone.trim().take(60).ifBlank { "Africa/Luanda" },
                            "plan" to safePlan,
                            "marketplaceEnabled" to submission.marketplaceEnabled,
                            "seeded" to false,
                            "onboardingCompleted" to true,
                            "taxRate" to safeTax,
                            "serviceChargeRate" to safeService,
                            "deliveryFee" to safeDelivery,
                            "promoCodes" to submission.promoCodes.trim().take(400),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    ),
                )
            }

            batch.set(
                branchRef,
                cleanMap(
                    mapOf(
                        "userId" to uid,
                        "name" to cleanBranchName,
                        "address" to submission.branchAddress.trim().take(240),
                        "phone" to submission.branchPhone.trim().take(40),
                        "taxRate" to safeTax,
                        "serviceChargeRate" to safeService,
                        "openingHours" to submission.branchHours.trim().take(80),
                        "status" to "ACTIVE",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ),
            )

            submission.starterTables.forEach { t ->
                val num = t.number.trim().take(20)
                val area = t.area.trim().take(60)
                if (num.isNotEmpty() && area.isNotEmpty()) {
                    val tableRef = userCol(uid, "tables").document()
                    batch.set(
                        tableRef,
                        cleanMap(
                            mapOf(
                                "userId" to uid,
                                "number" to num,
                                "area" to area,
                                "capacity" to t.capacity.coerceIn(1L, 40L),
                                "status" to "AVAILABLE",
                                "waiterName" to "",
                                "activeOrderId" to "",
                                "activeTotal" to 0.0,
                                "guestCount" to 0L,
                                "branchId" to branchRef.id,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            ),
                        ),
                    )
                }
            }

            submission.starterProducts.forEachIndexed { idx, p ->
                val pName = p.name.trim().take(120)
                val pCat = p.category.trim().take(60)
                val safeStation = if (p.station in listOf("MAIN", "GRILL", "DRINKS", "BAKERY", "DESSERTS")) p.station else "MAIN"
                if (pName.isNotEmpty() && pCat.isNotEmpty()) {
                    val prodRef = userCol(uid, "products").document()
                    batch.set(
                        prodRef,
                        cleanMap(
                            mapOf(
                                "userId" to uid,
                                "sku" to "SKU-${(System.currentTimeMillis() + idx) % 10000}",
                                "barcode" to "",
                                "name" to pName,
                                "description" to "",
                                "category" to pCat,
                                "price" to p.price.coerceAtLeast(0.0),
                                "costPrice" to p.costPrice.coerceAtLeast(0.0),
                                "taxRate" to safeTax,
                                "station" to safeStation,
                                "available" to true,
                                "favorite" to false,
                                "stockTracked" to true,
                                "marketplacePublished" to submission.marketplaceEnabled,
                                "imageKey" to when (safeStation) {
                                    "DRINKS" -> "drink"
                                    "GRILL" -> "grill"
                                    else -> "moamba"
                                },
                                "recipeSummary" to "",
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            ),
                        ),
                    )
                }
            }

            batch.set(
                auditRef,
                cleanMap(
                    mapOf(
                        "userId" to uid,
                        "actorName" to actorName.trim().take(100).ifBlank { "Owner" },
                        "role" to "OWNER",
                        "action" to "ONBOARDING_COMPLETED",
                        "entity" to "RESTAURANT",
                        "details" to "Market=$safeCountry | Business=$cleanName | Branch=$cleanBranchName | Tables=${submission.starterTables.size} | Menu=${submission.starterProducts.size}".take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                ),
            )

            batch.commit().await()
            Result.success(branchRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, profileRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileSettings(
        businessName: String? = null,
        businessType: String? = null,
        nif: String? = null,
        phone: String? = null,
        address: String? = null,
        countryCode: String? = null,
        currency: String? = null,
        language: String? = null,
        timezone: String? = null,
        plan: String? = null,
        marketplaceEnabled: Boolean? = null,
        onboardingCompleted: Boolean? = null,
        taxRate: Double? = null,
        serviceChargeRate: Double? = null,
        deliveryFee: Double? = null,
        promoCodes: String? = null,
    ): Result<Unit> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val docRef = userCol(uid, "settings").document("profile")
        return try {
            val updates = cleanMap(
                mapOf(
                    "businessName" to businessName?.trim()?.take(120)?.takeIf { it.isNotEmpty() },
                    "businessType" to businessType?.trim()?.take(60),
                    "nif" to nif?.trim()?.take(40),
                    "phone" to phone?.trim()?.take(40),
                    "address" to address?.trim()?.take(240),
                    "countryCode" to countryCode?.takeIf { it in listOf("AO", "ZA", "MZ") },
                    "currency" to currency,
                    "language" to language,
                    "timezone" to timezone?.trim()?.take(60)?.takeIf { it.isNotEmpty() },
                    "plan" to plan,
                    "marketplaceEnabled" to marketplaceEnabled,
                    "onboardingCompleted" to onboardingCompleted,
                    "taxRate" to taxRate?.coerceIn(0.0, 50.0),
                    "serviceChargeRate" to serviceChargeRate?.coerceIn(0.0, 30.0),
                    "deliveryFee" to deliveryFee?.coerceAtLeast(0.0),
                    "promoCodes" to promoCodes?.trim()?.take(400),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Audit Log ---
    suspend fun logAudit(actorName: String, role: String, action: String, entity: String, details: String): Result<Unit> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val docRef = userCol(uid, "audit_logs").document()
        return try {
            docRef.set(
                cleanMap(
                    mapOf(
                        "userId" to uid,
                        "actorName" to actorName.trim().take(100).ifBlank { "System" },
                        "role" to role.take(40),
                        "action" to action.trim().take(100),
                        "entity" to entity.trim().take(80),
                        "details" to details.trim().take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Products ---
    suspend fun saveProduct(product: Product): Result<Unit> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val docRef = if (product.id.isNotBlank()) {
            userCol(uid, "products").document(product.id)
        } else {
            userCol(uid, "products").document()
        }
        return try {
            if (product.id.isNotBlank()) {
                docRef.update(
                    cleanMap(
                        mapOf(
                            "sku" to product.sku.take(40),
                            "name" to product.name.trim().take(120),
                            "description" to product.description.trim().take(300),
                            "category" to product.category.trim().take(60),
                            "price" to product.price.coerceAtLeast(0.0),
                            "costPrice" to product.costPrice.coerceAtLeast(0.0),
                            "taxRate" to product.taxRate.coerceAtLeast(0.0),
                            "station" to product.station,
                            "available" to product.available,
                            "favorite" to product.favorite,
                            "stockTracked" to product.stockTracked,
                            "marketplacePublished" to product.marketplacePublished,
                            "imageKey" to product.imageKey.take(60),
                            "recipeSummary" to product.recipeSummary.take(300),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    ),
                ).await()
            } else {
                docRef.set(
                    cleanMap(
                        mapOf(
                            "userId" to uid,
                            "sku" to product.sku.take(40).ifBlank { "SKU-${System.currentTimeMillis() % 10000}" },
                            "barcode" to product.barcode.take(60),
                            "name" to product.name.trim().take(120),
                            "description" to product.description.trim().take(300),
                            "category" to product.category.trim().take(60),
                            "price" to product.price.coerceAtLeast(0.0),
                            "costPrice" to product.costPrice.coerceAtLeast(0.0),
                            "taxRate" to product.taxRate.coerceAtLeast(0.0),
                            "station" to product.station,
                            "available" to product.available,
                            "favorite" to product.favorite,
                            "stockTracked" to product.stockTracked,
                            "marketplacePublished" to product.marketplacePublished,
                            "imageKey" to product.imageKey.take(60),
                            "recipeSummary" to product.recipeSummary.take(300),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleProductAvailability(productId: String, available: Boolean): Result<Unit> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val docRef = userCol(uid, "products").document(productId)
        return try {
            docRef.update(mapOf("available" to available, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleProductMarketplace(productId: String, published: Boolean): Result<Unit> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val docRef = userCol(uid, "products").document(productId)
        return try {
            docRef.update(mapOf("marketplacePublished" to published, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Orders & Offline Queue ---
    suspend fun createOrderOnline(
        order: OrderRecord,
        syncState: String = "SYNCED",
    ): Result<String> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        // Use idempotencyKey as deterministic doc ID to prevent duplicate transactions on retry/sync!
        val docId = order.idempotencyKey.takeIf { it.isNotBlank() && it.matches(Regex("^[a-zA-Z0-9_\\-]+$")) }
            ?: UUID.randomUUID().toString()
        val docRef = userCol(uid, "orders").document(docId)
        return try {
            docRef.set(
                cleanMap(
                    mapOf(
                        "userId" to uid,
                        "orderNumber" to order.orderNumber.take(40),
                        "idempotencyKey" to docId,
                        "orderType" to order.orderType,
                        "status" to order.status,
                        "paymentStatus" to order.paymentStatus,
                        "paymentMethod" to order.paymentMethod,
                        "tableId" to order.tableId.take(80),
                        "tableName" to order.tableName.take(40),
                        "customerName" to order.customerName.take(100),
                        "customerPhone" to order.customerPhone.take(40),
                        "branchId" to order.branchId.take(80),
                        "cashierName" to order.cashierName.take(100),
                        "station" to order.station,
                        "priority" to order.priority,
                        "itemsSummary" to order.itemsSummary.take(600),
                        "itemCount" to order.itemCount.coerceAtLeast(0L),
                        "subtotal" to order.subtotal.coerceAtLeast(0.0),
                        "discount" to order.discount.coerceAtLeast(0.0),
                        "tax" to order.tax.coerceAtLeast(0.0),
                        "serviceCharge" to order.serviceCharge.coerceAtLeast(0.0),
                        "deliveryFee" to order.deliveryFee.coerceAtLeast(0.0),
                        "costTotal" to order.costTotal.coerceAtLeast(0.0),
                        "total" to order.total.coerceAtLeast(0.0),
                        "amountPaid" to order.amountPaid.coerceAtLeast(0.0),
                        "changeDue" to order.changeDue.coerceAtLeast(0.0),
                        "notes" to order.notes.take(300),
                        "syncState" to syncState,
                        "billable" to order.billable,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ),
            ).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun queueOrderOffline(tx: PendingTransactionEntity): Result<Unit> =
        try {
            offlineDao.insertPendingTransaction(tx)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    suspend fun syncPendingOrders(uid: String): Result<Int> {
        val pending = offlineDao.getUnsyncedTransactions(uid)
        var syncedCount = 0
        for (tx in pending) {
            val res = createOrderOnline(
                order = OrderRecord(
                    orderNumber = tx.orderNumber,
                    idempotencyKey = tx.idempotencyKey,
                    orderType = tx.orderType,
                    status = "NEW",
                    paymentStatus = if (tx.paymentMethod == "CASH") "PAID" else "PENDING",
                    paymentMethod = tx.paymentMethod,
                    tableId = tx.tableId,
                    tableName = tx.tableName,
                    customerName = tx.customerName,
                    customerPhone = tx.customerPhone,
                    branchId = tx.branchId,
                    cashierName = tx.cashierName,
                    station = tx.station,
                    priority = "NORMAL",
                    itemsSummary = tx.itemsSummary,
                    itemCount = tx.itemCount,
                    subtotal = tx.subtotal,
                    discount = tx.discount,
                    tax = tx.tax,
                    serviceCharge = tx.serviceCharge,
                    deliveryFee = tx.deliveryFee,
                    costTotal = tx.costTotal,
                    total = tx.total,
                    amountPaid = tx.amountPaid,
                    changeDue = tx.changeDue,
                    notes = tx.notes,
                    syncState = "OFFLINE_SYNCED",
                    billable = tx.billable,
                ),
                syncState = "OFFLINE_SYNCED",
            )
            if (res.isSuccess) {
                offlineDao.updateTransactionStatus(tx.idempotencyKey, "SYNCED")
                syncedCount++
            }
        }
        return Result.success(syncedCount)
    }

    suspend fun updateOrderStatus(orderId: String, newStatus: String): Result<Unit> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val docRef = userCol(uid, "orders").document(orderId)
        return try {
            docRef.update(mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun refundOrder(orderId: String): Result<Unit> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val docRef = userCol(uid, "orders").document(orderId)
        return try {
            docRef.update(
                mapOf(
                    "status" to "CANCELLED",
                    "paymentStatus" to "REFUNDED",
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Floor Plan Tables ---
    suspend fun saveTable(table: DiningTable): Result<Unit> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val docRef = if (table.id.isNotBlank()) userCol(uid, "tables").document(table.id) else userCol(uid, "tables").document()
        return try {
            if (table.id.isNotBlank()) {
                docRef.update(
                    cleanMap(
                        mapOf(
                            "number" to table.number.trim().take(20),
                            "area" to table.area.trim().take(60),
                            "capacity" to table.capacity.coerceIn(1L, 40L),
                            "status" to table.status,
                            "waiterName" to table.waiterName.take(100),
                            "activeOrderId" to table.activeOrderId.take(80),
                            "activeTotal" to table.activeTotal.coerceAtLeast(0.0),
                            "guestCount" to table.guestCount.coerceAtLeast(0L),
                            "branchId" to table.branchId.take(80),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    ),
                ).await()
            } else {
                docRef.set(
                    cleanMap(
                        mapOf(
                            "userId" to uid,
                            "number" to table.number.trim().take(20),
                            "area" to table.area.trim().take(60),
                            "capacity" to table.capacity.coerceIn(1L, 40L),
                            "status" to table.status,
                            "waiterName" to table.waiterName.take(100),
                            "activeOrderId" to table.activeOrderId.take(80),
                            "activeTotal" to table.activeTotal.coerceAtLeast(0.0),
                            "guestCount" to table.guestCount.coerceAtLeast(0L),
                            "branchId" to table.branchId.take(80),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateTableStatus(
        tableId: String,
        status: String,
        waiterName: String? = null,
        activeTotal: Double? = null,
        guestCount: Long? = null,
    ): Result<Unit> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val docRef = userCol(uid, "tables").document(tableId)
        return try {
            val updates = cleanMap(
                mapOf(
                    "status" to status,
                    "waiterName" to waiterName,
                    "activeTotal" to activeTotal,
                    "guestCount" to guestCount,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Inventory & Stock Movements ---
    suspend fun adjustInventory(
        item: InventoryItem,
        delta: Double,
        movementType: String,
        reason: String,
        actorName: String,
    ): Result<Unit> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val itemRef = userCol(uid, "inventory").document(item.id)
        val movRef = userCol(uid, "stock_movements").document()
        return try {
            val newQty = (item.currentQty + delta).coerceAtLeast(0.0)
            itemRef.update(
                mapOf(
                    "currentQty" to newQty,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            movRef.set(
                cleanMap(
                    mapOf(
                        "userId" to uid,
                        "itemId" to item.id.take(80),
                        "itemName" to item.name.take(120),
                        "movementType" to movementType,
                        "qtyDelta" to delta,
                        "reason" to reason.take(200),
                        "actorName" to actorName.take(100),
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, itemRef.path)
            Result.failure(e)
        }
    }

    suspend fun addInventoryItem(item: InventoryItem): Result<Unit> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val docRef = userCol(uid, "inventory").document()
        return try {
            docRef.set(
                cleanMap(
                    mapOf(
                        "userId" to uid,
                        "sku" to item.sku.take(40).ifBlank { "ING-${System.currentTimeMillis() % 10000}" },
                        "name" to item.name.trim().take(120),
                        "category" to item.category.trim().take(60),
                        "unit" to item.unit.trim().take(20),
                        "currentQty" to item.currentQty.coerceAtLeast(0.0),
                        "minQty" to item.minQty.coerceAtLeast(0.0),
                        "maxQty" to item.maxQty.coerceAtLeast(0.0),
                        "unitCost" to item.unitCost.coerceAtLeast(0.0),
                        "expiryDate" to item.expiryDate.take(40),
                        "supplierName" to item.supplierName.take(100),
                        "branchId" to item.branchId.take(80),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Suppliers & Purchase Orders ---
    suspend fun addSupplier(supplier: Supplier): Result<Unit> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val docRef = userCol(uid, "suppliers").document()
        return try {
            docRef.set(
                cleanMap(
                    mapOf(
                        "userId" to uid,
                        "name" to supplier.name.trim().take(120),
                        "contactName" to supplier.contactName.trim().take(100),
                        "phone" to supplier.phone.trim().take(40),
                        "email" to supplier.email.trim().take(120),
                        "category" to supplier.category.trim().take(60),
                        "balance" to supplier.balance.coerceAtLeast(0.0),
                        "status" to "ACTIVE",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createPurchaseOrder(po: PurchaseOrder): Result<Unit> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val docRef = userCol(uid, "purchase_orders").document()
        return try {
            docRef.set(
                cleanMap(
                    mapOf(
                        "userId" to uid,
                        "poNumber" to po.poNumber.take(40),
                        "supplierName" to po.supplierName.trim().take(120),
                        "itemsSummary" to po.itemsSummary.trim().take(500),
                        "totalAmount" to po.totalAmount.coerceAtLeast(0.0),
                        "status" to po.status,
                        "branchId" to po.branchId.take(80),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updatePurchaseOrderStatus(poId: String, status: String): Result<Unit> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val docRef = userCol(uid, "purchase_orders").document(poId)
        return try {
            docRef.update(mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- CRM Customers ---
    suspend fun addCustomer(customer: Customer): Result<Unit> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val docRef = userCol(uid, "customers").document()
        return try {
            docRef.set(
                cleanMap(
                    mapOf(
                        "userId" to uid,
                        "name" to customer.name.trim().take(120),
                        "phone" to customer.phone.trim().take(40),
                        "email" to customer.email.trim().take(120),
                        "loyaltyPoints" to customer.loyaltyPoints.coerceAtLeast(0L),
                        "lifetimeValue" to customer.lifetimeValue.coerceAtLeast(0.0),
                        "ordersCount" to customer.ordersCount.coerceAtLeast(0L),
                        "segment" to customer.segment,
                        "favoriteItem" to customer.favoriteItem.take(100),
                        "notes" to customer.notes.take(240),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun recordCustomerOrder(
        customerId: String,
        amount: Double,
        pointsEarned: Long,
    ): Result<Unit> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        if (customerId.isBlank()) return Result.success(Unit)
        val docRef = userCol(uid, "customers").document(customerId)
        return try {
            docRef.update(
                mapOf(
                    "ordersCount" to FieldValue.increment(1L),
                    "lifetimeValue" to FieldValue.increment(amount.coerceAtLeast(0.0)),
                    "loyaltyPoints" to FieldValue.increment(pointsEarned.coerceAtLeast(0L)),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Employees & Shifts ---
    suspend fun addEmployee(employee: Employee): Result<Unit> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val docRef = userCol(uid, "employees").document()
        return try {
            docRef.set(
                cleanMap(
                    mapOf(
                        "userId" to uid,
                        "name" to employee.name.trim().take(120),
                        "role" to employee.role,
                        "branchId" to employee.branchId.take(80),
                        "phone" to employee.phone.trim().take(40),
                        "active" to true,
                        "clockedIn" to employee.clockedIn,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleEmployeeClock(empId: String, clockedIn: Boolean): Result<Unit> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val docRef = userCol(uid, "employees").document(empId)
        return try {
            docRef.update(mapOf("clockedIn" to clockedIn, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun openShift(cashierName: String, branchId: String, openingCash: Double): Result<Unit> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val docRef = userCol(uid, "shifts").document()
        return try {
            docRef.set(
                cleanMap(
                    mapOf(
                        "userId" to uid,
                        "cashierName" to cashierName.trim().take(120),
                        "branchId" to branchId.take(80),
                        "openingCash" to openingCash.coerceAtLeast(0.0),
                        "expectedCash" to openingCash.coerceAtLeast(0.0),
                        "declaredCash" to 0.0,
                        "discrepancy" to 0.0,
                        "status" to "OPEN",
                        "notes" to "",
                        "openedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun closeShift(
        shiftId: String,
        expectedCash: Double,
        declaredCash: Double,
        notes: String,
    ): Result<Unit> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val docRef = userCol(uid, "shifts").document(shiftId)
        return try {
            val discrepancy = declaredCash - expectedCash
            docRef.update(
                cleanMap(
                    mapOf(
                        "expectedCash" to expectedCash.coerceAtLeast(0.0),
                        "declaredCash" to declaredCash.coerceAtLeast(0.0),
                        "discrepancy" to discrepancy,
                        "status" to "RECONCILED",
                        "notes" to notes.trim().take(240),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Branches & Expenses ---
    suspend fun addBranch(branch: Branch): Result<Unit> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val docRef = userCol(uid, "branches").document()
        return try {
            docRef.set(
                cleanMap(
                    mapOf(
                        "userId" to uid,
                        "name" to branch.name.trim().take(100),
                        "address" to branch.address.trim().take(240),
                        "phone" to branch.phone.trim().take(40),
                        "taxRate" to branch.taxRate.coerceAtLeast(0.0),
                        "serviceChargeRate" to branch.serviceChargeRate.coerceAtLeast(0.0),
                        "openingHours" to branch.openingHours.trim().take(80),
                        "status" to "ACTIVE",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun addExpense(expense: Expense): Result<Unit> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val docRef = userCol(uid, "expenses").document()
        return try {
            docRef.set(
                cleanMap(
                    mapOf(
                        "userId" to uid,
                        "title" to expense.title.trim().take(140),
                        "category" to expense.category.trim().take(60),
                        "amount" to expense.amount.coerceAtLeast(0.0),
                        "branchId" to expense.branchId.take(80),
                        "recordedBy" to expense.recordedBy.take(100),
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }
}

