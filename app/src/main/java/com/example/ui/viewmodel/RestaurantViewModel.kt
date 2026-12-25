package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLanguage
import com.example.core.DEFAULT_DELIVERY_FEE
import com.example.core.DEFAULT_PROMO_CODES
import com.example.core.DEFAULT_SERVICE_CHARGE_RATE
import com.example.core.DEFAULT_TAX_RATE
import com.example.core.NetworkMonitor
import com.example.core.PricingConfig
import com.example.core.StaffRole
import com.example.core.buildStationSplits
import com.example.core.calculateCartTotals
import com.example.core.calculateExpectedShiftCash
import com.example.core.formatCurrency
import com.example.core.formatLinesSummary
import com.example.core.loyaltyPointsForTotal
import com.example.data.ai.PitaquiAiService
import com.example.data.local.PendingTransactionEntity
import com.example.data.model.AuditLog
import com.example.data.model.Branch
import com.example.data.model.CartLine
import com.example.data.model.CashShift
import com.example.data.model.Customer
import com.example.data.model.DiningTable
import com.example.data.model.Employee
import com.example.data.model.Expense
import com.example.data.model.InventoryItem
import com.example.data.model.OrderRecord
import com.example.data.model.Product
import com.example.data.model.PurchaseOrder
import com.example.data.model.ReceiptData
import com.example.data.model.RestaurantProfile
import com.example.data.model.StockMovement
import com.example.data.model.Supplier
import com.example.data.model.SuspendedCart
import com.example.data.repository.RestaurantRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

sealed interface AiInsightState {
    data object Idle : AiInsightState
    data object Loading : AiInsightState
    data class Streaming(val text: String) : AiInsightState
    data class Success(val text: String) : AiInsightState
    data class Error(val message: String) : AiInsightState
}

data class PosCartState(
    val lines: List<CartLine> = emptyList(),
    val orderType: String = "DINE_IN",
    val selectedTableId: String = "",
    val selectedTableName: String = "",
    val selectedCustomerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val discountPercent: Double = 0.0,
    val promoCode: String = "",
    val notes: String = "",
    val taxRate: Double = DEFAULT_TAX_RATE,
    val serviceChargeRate: Double = DEFAULT_SERVICE_CHARGE_RATE,
    val deliveryFeeRate: Double = DEFAULT_DELIVERY_FEE,
    val suspendedCarts: List<SuspendedCart> = emptyList(),
) {
    private val totals
        get() = calculateCartTotals(
            lines = lines,
            orderType = orderType,
            discountPercent = discountPercent,
            taxRatePercent = taxRate,
            serviceChargeRatePercent = serviceChargeRate,
            deliveryFeeAmount = deliveryFeeRate,
        )

    val subtotal: Double get() = totals.subtotal
    val costTotal: Double get() = totals.costTotal
    val discountAmount: Double get() = totals.discountAmount
    val taxableBase: Double get() = totals.taxableBase
    val taxAmount: Double get() = totals.taxAmount
    val serviceCharge: Double get() = totals.serviceCharge
    val deliveryFee: Double get() = totals.deliveryFee
    val total: Double get() = totals.total
    val totalQty: Int get() = lines.sumOf { it.quantity }
}

data class FinancialSummary(
    val grossSales: Double = 0.0,
    val discounts: Double = 0.0,
    val refunds: Double = 0.0,
    val taxCollected: Double = 0.0,
    val netSales: Double = 0.0,
    val cogs: Double = 0.0,
    val expenses: Double = 0.0,
    val grossProfit: Double = 0.0,
    val netProfit: Double = 0.0,
    val orderCount: Int = 0,
    val averageOrderValue: Double = 0.0,
)

class RestaurantViewModel(
    private val repository: RestaurantRepository,
    private val networkMonitor: NetworkMonitor,
    private val aiService: PitaquiAiService,
    val currentUserId: String,
    private val userDisplayName: String?,
) : ViewModel() {

    private companion object {
        const val TAG = "RestaurantVM"
        const val STOP_MS = 5000L
    }

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private val _language = MutableStateFlow(AppLanguage.PT_AO)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _activeRole = MutableStateFlow(StaffRole.OWNER)
    val activeRole: StateFlow<StaffRole> = _activeRole.asStateFlow()

    private val _activeBranchId = MutableStateFlow("")
    val activeBranchId: StateFlow<String> = _activeBranchId.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _isSeeding = MutableStateFlow(false)
    val isSeeding: StateFlow<Boolean> = _isSeeding.asStateFlow()

    private val _cart = MutableStateFlow(PosCartState())
    val cart: StateFlow<PosCartState> = _cart.asStateFlow()

    private val _lastReceipt = MutableStateFlow<ReceiptData?>(null)
    val lastReceipt: StateFlow<ReceiptData?> = _lastReceipt.asStateFlow()

    private val _aiState = MutableStateFlow<AiInsightState>(AiInsightState.Idle)
    val aiState: StateFlow<AiInsightState> = _aiState.asStateFlow()

    private val _aiHistory = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val aiHistory: StateFlow<List<Pair<String, String>>> = _aiHistory.asStateFlow()

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnlineFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), true)

    private fun <T> observeSafe(flow: kotlinx.coroutines.flow.Flow<T>, initial: T, label: String): StateFlow<T> =
        flow.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Stream error [$label]", root)
            _errorBanner.value = root.localizedMessage ?: "Failed to sync $label"
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), initial)

    val profile: StateFlow<RestaurantProfile?> =
        observeSafe(repository.observeProfile(currentUserId), null, "profile")

    val branches: StateFlow<List<Branch>> =
        observeSafe(repository.observeBranches(currentUserId), emptyList(), "branches")

    val onlineProducts: StateFlow<List<Product>> =
        observeSafe(repository.observeProducts(currentUserId), emptyList(), "products")

    val cachedProducts: StateFlow<List<Product>> =
        repository.observeCachedProducts(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    val products: StateFlow<List<Product>> = combine(onlineProducts, cachedProducts) { online, cached ->
        online.ifEmpty { cached }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    val pendingTransactions: StateFlow<List<PendingTransactionEntity>> =
        repository.observePendingTransactions(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    val orders: StateFlow<List<OrderRecord>> =
        observeSafe(repository.observeOrders(currentUserId), emptyList(), "orders")

    val tables: StateFlow<List<DiningTable>> =
        observeSafe(repository.observeTables(currentUserId), emptyList(), "tables")

    val inventory: StateFlow<List<InventoryItem>> =
        observeSafe(repository.observeInventory(currentUserId), emptyList(), "inventory")

    val stockMovements: StateFlow<List<StockMovement>> =
        observeSafe(repository.observeStockMovements(currentUserId), emptyList(), "stock_movements")

    val suppliers: StateFlow<List<Supplier>> =
        observeSafe(repository.observeSuppliers(currentUserId), emptyList(), "suppliers")

    val purchaseOrders: StateFlow<List<PurchaseOrder>> =
        observeSafe(repository.observePurchaseOrders(currentUserId), emptyList(), "purchase_orders")

    val customers: StateFlow<List<Customer>> =
        observeSafe(repository.observeCustomers(currentUserId), emptyList(), "customers")

    val employees: StateFlow<List<Employee>> =
        observeSafe(repository.observeEmployees(currentUserId), emptyList(), "employees")

    val shifts: StateFlow<List<CashShift>> =
        observeSafe(repository.observeShifts(currentUserId), emptyList(), "shifts")

    val expenses: StateFlow<List<Expense>> =
        observeSafe(repository.observeExpenses(currentUserId), emptyList(), "expenses")

    val auditLogs: StateFlow<List<AuditLog>> =
        observeSafe(repository.observeAuditLogs(currentUserId), emptyList(), "audit_logs")

    // Active-branch scoped flows (empty activeBranchId = All Branches)
    val pricingConfig: StateFlow<PricingConfig> = combine(profile, branches, activeBranchId) { prof, branchList, branchId ->
        val activeBranch = branchList.firstOrNull { it.id == branchId }
        PricingConfig.from(prof, activeBranch)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), PricingConfig())

    val filteredOrders: StateFlow<List<OrderRecord>> = combine(orders, activeBranchId) { list, branchId ->
        if (branchId.isBlank()) list else list.filter { it.branchId.isBlank() || it.branchId == branchId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    val filteredTables: StateFlow<List<DiningTable>> = combine(tables, activeBranchId) { list, branchId ->
        if (branchId.isBlank()) list else list.filter { it.branchId.isBlank() || it.branchId == branchId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    val filteredInventory: StateFlow<List<InventoryItem>> = combine(inventory, activeBranchId) { list, branchId ->
        if (branchId.isBlank()) list else list.filter { it.branchId.isBlank() || it.branchId == branchId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    val filteredShifts: StateFlow<List<CashShift>> = combine(shifts, activeBranchId) { list, branchId ->
        if (branchId.isBlank()) list else list.filter { it.branchId.isBlank() || it.branchId == branchId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    val filteredExpenses: StateFlow<List<Expense>> = combine(expenses, activeBranchId) { list, branchId ->
        if (branchId.isBlank()) list else list.filter { it.branchId.isBlank() || it.branchId == branchId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    val financialSummary: StateFlow<FinancialSummary> = combine(filteredOrders, filteredExpenses) { orderList, expenseList ->
        val billableOrders = orderList.filter { it.billable }
        val validOrders = billableOrders.filter { it.paymentStatus != "REFUNDED" && it.status != "CANCELLED" }
        val refundedOrders = billableOrders.filter { it.paymentStatus == "REFUNDED" }
        val gross = validOrders.sumOf { it.subtotal + it.serviceCharge + it.deliveryFee }
        val discounts = validOrders.sumOf { it.discount }
        val refunds = refundedOrders.sumOf { it.total }
        val taxes = validOrders.sumOf { it.tax }
        val netSales = (gross - discounts).coerceAtLeast(0.0)
        val cogs = validOrders.sumOf { it.costTotal }
        val expTotal = expenseList.sumOf { it.amount }
        val grossProfit = netSales - cogs
        val netProfit = grossProfit - expTotal
        val count = validOrders.size
        FinancialSummary(
            grossSales = gross,
            discounts = discounts,
            refunds = refunds,
            taxCollected = taxes,
            netSales = netSales,
            cogs = cogs,
            expenses = expTotal,
            grossProfit = grossProfit,
            netProfit = netProfit,
            orderCount = count,
            averageOrderValue = if (count > 0) netSales / count else 0.0,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), FinancialSummary())

    init {
        viewModelScope.launch {
            repository.ensureProfileExists(currentUserId, userDisplayName)
        }
        viewModelScope.launch {
            profile.collect { p ->
                if (p != null) {
                    _language.value = if (p.language == "en") AppLanguage.EN else AppLanguage.PT_AO
                }
            }
        }
        viewModelScope.launch {
            pricingConfig.collect { cfg ->
                _cart.update {
                    it.copy(
                        taxRate = cfg.taxRate,
                        serviceChargeRate = cfg.serviceChargeRate,
                        deliveryFeeRate = cfg.deliveryFee,
                    )
                }
            }
        }
    }

    fun clearToast() { _toastMessage.value = null }
    fun clearError() { _errorBanner.value = null }
    fun dismissReceipt() { _lastReceipt.value = null }

    fun setLanguage(lang: AppLanguage) {
        _language.value = lang
        viewModelScope.launch {
            repository.updateProfileSettings(language = lang.code)
        }
    }

    fun setCurrency(code: String) {
        viewModelScope.launch {
            val res = repository.updateProfileSettings(currency = code)
            if (res.isSuccess) _toastMessage.value = "Moeda / Currency: $code"
        }
    }

    fun setSubscriptionPlan(plan: String) {
        viewModelScope.launch {
            val res = repository.updateProfileSettings(plan = plan)
            if (res.isSuccess) {
                repository.logAudit(actorLabel(), _activeRole.value.name, "CHANGE_PLAN", "SUBSCRIPTION", "Plano alterado para $plan")
                _toastMessage.value = "Plano atualizado: $plan"
            }
        }
    }

    fun toggleMarketplace(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateProfileSettings(marketplaceEnabled = enabled)
            repository.logAudit(actorLabel(), _activeRole.value.name, "TOGGLE_MARKETPLACE", "MARKETPLACE", "Marketplace=$enabled")
        }
    }

    fun setRole(role: StaffRole) {
        _activeRole.value = role
        _toastMessage.value = "${role.label(_language.value)}"
    }

    fun setActiveBranch(branchId: String) {
        _activeBranchId.value = branchId
        val label = if (branchId.isBlank()) {
            if (_language.value == AppLanguage.PT_AO) "Todas as Filiais" else "All Branches"
        } else {
            branches.value.firstOrNull { it.id == branchId }?.name ?: branchId
        }
        _toastMessage.value = label
    }

    fun updateBusinessSettings(
        businessName: String,
        nif: String,
        taxRate: Double,
        serviceChargeRate: Double,
        deliveryFee: Double,
        promoCodes: String,
    ) {
        val cleanPromos = promoCodes.trim().ifBlank { DEFAULT_PROMO_CODES }
        viewModelScope.launch {
            val res = repository.updateProfileSettings(
                businessName = businessName,
                nif = nif,
                taxRate = taxRate,
                serviceChargeRate = serviceChargeRate,
                deliveryFee = deliveryFee,
                promoCodes = cleanPromos,
            )
            if (res.isSuccess) {
                repository.logAudit(
                    actorLabel(),
                    _activeRole.value.name,
                    "UPDATE_SETTINGS",
                    "SETTINGS",
                    "IVA=${taxRate}%, Serv=${serviceChargeRate}%, Ent=${deliveryFee}",
                )
                _toastMessage.value = if (_language.value == AppLanguage.PT_AO) {
                    "Definições fiscais e cupões atualizados"
                } else {
                    "Business, tax & promo settings saved"
                }
            } else {
                _errorBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Falha ao guardar definições"
            }
        }
    }

    private fun effectiveBranchId(): String =
        _activeBranchId.value.ifBlank { branches.value.firstOrNull()?.id.orEmpty() }

    private fun actorLabel(): String = userDisplayName?.takeIf { it.isNotBlank() } ?: "Gestor"

    fun seedDemoRestaurant() {
        if (_isSeeding.value) return
        viewModelScope.launch {
            _isSeeding.value = true
            val res = repository.seedLuandaSampleRestaurant(currentUserId)
            _isSeeding.value = false
            if (res.isSuccess) {
                _toastMessage.value = if (_language.value == AppLanguage.PT_AO) {
                    "Restaurante exemplo Luanda Bay carregado!"
                } else {
                    "Sample restaurant Luanda Bay loaded!"
                }
            } else {
                _errorBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Erro ao carregar dados exemplo"
            }
        }
    }

    // --- POS Cart Actions ---
    fun addToCart(
        product: Product,
        sizeLabel: String = "Regular",
        extraPrice: Double = 0.0,
        modifiers: List<String> = emptyList(),
        note: String = "",
    ) {
        _cart.update { state ->
            val existingIdx = state.lines.indexOfFirst {
                it.product.id == product.id &&
                    it.sizeLabel == sizeLabel &&
                    it.modifiers == modifiers &&
                    it.note == note
            }
            val newLines = if (existingIdx >= 0) {
                state.lines.toMutableList().apply {
                    val current = this[existingIdx]
                    this[existingIdx] = current.copy(quantity = current.quantity + 1)
                }
            } else {
                state.lines + CartLine(
                    lineId = UUID.randomUUID().toString(),
                    product = product,
                    quantity = 1,
                    sizeLabel = sizeLabel,
                    extraPrice = extraPrice,
                    modifiers = modifiers,
                    note = note,
                )
            }
            state.copy(lines = newLines)
        }
    }

    fun updateCartQty(lineId: String, delta: Int) {
        _cart.update { state ->
            val updated = state.lines.mapNotNull { line ->
                if (line.lineId != lineId) line
                else {
                    val q = line.quantity + delta
                    if (q <= 0) null else line.copy(quantity = q)
                }
            }
            state.copy(lines = updated)
        }
    }

    fun setOrderType(type: String) {
        _cart.update { it.copy(orderType = type) }
    }

    fun attachTableToCart(table: DiningTable) {
        _cart.update {
            it.copy(
                orderType = "DINE_IN",
                selectedTableId = table.id,
                selectedTableName = table.number,
            )
        }
    }

    fun applyDiscountPercent(pct: Double) {
        if (!_activeRole.value.canDiscount && pct > 0.0) {
            _toastMessage.value = "Sem permissão para aplicar descontos"
            return
        }
        _cart.update { it.copy(discountPercent = pct.coerceIn(0.0, 50.0)) }
    }

    fun applyPromoCode(code: String) {
        val clean = code.trim().uppercase()
        if (clean.isEmpty()) {
            _cart.update { it.copy(promoCode = "", discountPercent = 0.0) }
            return
        }
        val configured = pricingConfig.value.promoCodes
        val pct = configured[clean]
        if (pct == null) {
            _toastMessage.value = if (_language.value == AppLanguage.PT_AO) {
                "Código inválido ($clean)"
            } else {
                "Invalid promo code ($clean)"
            }
            return
        }
        _cart.update { it.copy(promoCode = clean, discountPercent = pct) }
        _toastMessage.value = if (_language.value == AppLanguage.PT_AO) {
            "Cupão $clean (-${pct.toInt()}%) aplicado"
        } else {
            "Promo $clean (-${pct.toInt()}%) applied"
        }
    }

    fun selectCartCustomer(customer: Customer?) {
        _cart.update {
            it.copy(
                selectedCustomerId = customer?.id.orEmpty(),
                customerName = customer?.name.orEmpty(),
                customerPhone = customer?.phone.orEmpty(),
            )
        }
    }

    fun setCartCustomer(name: String, phone: String, notes: String) {
        _cart.update { it.copy(customerName = name, customerPhone = phone, notes = notes) }
    }

    fun clearCart() {
        val cfg = pricingConfig.value
        _cart.update {
            PosCartState(
                taxRate = cfg.taxRate,
                serviceChargeRate = cfg.serviceChargeRate,
                deliveryFeeRate = cfg.deliveryFee,
                suspendedCarts = it.suspendedCarts,
            )
        }
    }

    fun suspendCurrentCart() {
        val current = _cart.value
        if (current.lines.isEmpty()) return
        val suspended = SuspendedCart(
            id = UUID.randomUUID().toString(),
            label = current.selectedTableName.ifBlank { "#${current.suspendedCarts.size + 1} (${current.totalQty} itens)" },
            orderType = current.orderType,
            tableName = current.selectedTableName,
            items = current.lines,
            total = current.total,
            createdAtMillis = System.currentTimeMillis(),
        )
        _cart.update {
            PosCartState(suspendedCarts = listOf(suspended) + it.suspendedCarts)
        }
        _toastMessage.value = "Venda suspensa guardada"
    }

    fun restoreSuspendedCart(suspendedId: String) {
        val current = _cart.value
        val target = current.suspendedCarts.firstOrNull { it.id == suspendedId } ?: return
        _cart.update {
            PosCartState(
                lines = target.items,
                orderType = target.orderType,
                selectedTableName = target.tableName,
                suspendedCarts = it.suspendedCarts.filterNot { s -> s.id == suspendedId },
            )
        }
    }

    fun checkoutCart(paymentMethod: String, amountTendered: Double) {
        val c = _cart.value
        if (c.lines.isEmpty()) return
        val online = isOnline.value
        val idempotencyKey = "ord_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val orderNum = "PTQ-${(1000..9999).random()}"
        val summary = formatLinesSummary(c.lines)
        val effectivePaid = if (amountTendered >= c.total) amountTendered else c.total
        val changeDue = (effectivePaid - c.total).coerceAtLeast(0.0)
        val branchId = effectiveBranchId()
        val activeBranch = branches.value.firstOrNull { it.id == branchId }
        val paymentStatus = when {
            !online && paymentMethod != "CASH" -> "PENDING"
            amountTendered in 0.01..(c.total - 0.01) -> "PARTIAL"
            else -> "PAID"
        }
        val splits = buildStationSplits(c.lines, orderNum, idempotencyKey)

        val receipt = ReceiptData(
            orderNumber = orderNum,
            businessName = profile.value?.businessName ?: "Pitaqui OS",
            nif = profile.value?.nif ?: "—",
            branchName = activeBranch?.name ?: "Sede Principal",
            cashierName = actorLabel(),
            orderType = c.orderType,
            tableName = c.selectedTableName,
            itemsSummary = summary,
            subtotal = c.subtotal,
            discount = c.discountAmount,
            tax = c.taxAmount,
            serviceCharge = c.serviceCharge,
            deliveryFee = c.deliveryFee,
            total = c.total,
            paymentMethod = paymentMethod,
            amountPaid = if (paymentStatus == "PARTIAL") amountTendered else effectivePaid,
            changeDue = changeDue,
            offlineRecorded = !online,
            timestampLabel = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date()),
            taxRatePercent = c.taxRate,
            serviceChargeRatePercent = c.serviceChargeRate,
            customerName = c.customerName,
        )

        viewModelScope.launch {
            if (online) {
                var allSucceeded = true
                var lastErr: Throwable? = null
                for (split in splits) {
                    val res = repository.createOrderOnline(
                        OrderRecord(
                            orderNumber = split.orderNumber,
                            idempotencyKey = split.idempotencyKey,
                            orderType = c.orderType,
                            status = "NEW",
                            paymentStatus = paymentStatus,
                            paymentMethod = paymentMethod,
                            tableId = c.selectedTableId,
                            tableName = c.selectedTableName,
                            customerName = c.customerName,
                            customerPhone = c.customerPhone,
                            branchId = branchId,
                            cashierName = actorLabel(),
                            station = split.station,
                            priority = "NORMAL",
                            itemsSummary = split.itemsSummary,
                            itemCount = split.itemCount,
                            subtotal = if (split.billable) c.subtotal else 0.0,
                            discount = if (split.billable) c.discountAmount else 0.0,
                            tax = if (split.billable) c.taxAmount else 0.0,
                            serviceCharge = if (split.billable) c.serviceCharge else 0.0,
                            deliveryFee = if (split.billable) c.deliveryFee else 0.0,
                            costTotal = if (split.billable) c.costTotal else 0.0,
                            total = if (split.billable) c.total else 0.0,
                            amountPaid = if (split.billable) receipt.amountPaid else 0.0,
                            changeDue = if (split.billable) changeDue else 0.0,
                            notes = if (splits.size > 1) "${c.notes} [Ref $orderNum]".trim() else c.notes,
                            billable = split.billable,
                        ),
                    )
                    if (res.isFailure) {
                        allSucceeded = false
                        lastErr = res.exceptionOrNull()
                    }
                }
                if (allSucceeded) {
                    if (c.selectedTableId.isNotBlank()) {
                        repository.updateTableStatus(
                            tableId = c.selectedTableId,
                            status = "AWAITING_FOOD",
                            activeTotal = c.total,
                        )
                    }
                    if (c.selectedCustomerId.isNotBlank()) {
                        val pts = loyaltyPointsForTotal(c.total)
                        repository.recordCustomerOrder(c.selectedCustomerId, c.total, pts)
                    }
                    // Automatic simple recipe inventory deduction for tracked items
                    deductIngredientsForSale(c.lines, orderNum)
                    val splitNote = if (splits.size > 1) " (${splits.size} estações KDS)" else ""
                    repository.logAudit(
                        actorLabel(),
                        _activeRole.value.name,
                        "POS_CHECKOUT",
                        "ORDER",
                        "$orderNum$splitNote • $paymentMethod • ${formatCurrency(c.total, profile.value?.currency ?: "AOA")}",
                    )
                    _lastReceipt.value = receipt
                    clearCart()
                } else {
                    _errorBanner.value = lastErr?.localizedMessage ?: "Falha no pagamento"
                }
            } else {
                // Offline-first Room queue (userId-scoped & multi-station KDS ready!)
                val now = System.currentTimeMillis()
                for (split in splits) {
                    repository.queueOrderOffline(
                        PendingTransactionEntity(
                            idempotencyKey = split.idempotencyKey,
                            userId = currentUserId,
                            orderNumber = split.orderNumber,
                            orderType = c.orderType,
                            paymentMethod = paymentMethod,
                            tableId = c.selectedTableId,
                            tableName = c.selectedTableName,
                            customerName = c.customerName,
                            customerPhone = c.customerPhone,
                            branchId = branchId,
                            cashierName = actorLabel(),
                            station = split.station,
                            itemsSummary = split.itemsSummary,
                            itemCount = split.itemCount,
                            subtotal = if (split.billable) c.subtotal else 0.0,
                            discount = if (split.billable) c.discountAmount else 0.0,
                            tax = if (split.billable) c.taxAmount else 0.0,
                            serviceCharge = if (split.billable) c.serviceCharge else 0.0,
                            deliveryFee = if (split.billable) c.deliveryFee else 0.0,
                            costTotal = if (split.billable) c.costTotal else 0.0,
                            total = if (split.billable) c.total else 0.0,
                            amountPaid = if (split.billable) receipt.amountPaid else 0.0,
                            changeDue = if (split.billable) changeDue else 0.0,
                            notes = if (splits.size > 1) "${c.notes} [Ref $orderNum]".trim() else c.notes,
                            syncStatus = "PENDING",
                            billable = split.billable,
                            createdAtMillis = now,
                        ),
                    )
                }
                _lastReceipt.value = receipt
                clearCart()
                _toastMessage.value = "Guardado offline na fila de sincronização"
            }
        }
    }

    private suspend fun deductIngredientsForSale(lines: List<CartLine>, orderNum: String) {
        val stockList = filteredInventory.value
        if (stockList.isEmpty()) return
        val firstMatch = lines.firstOrNull { line ->
            stockList.any { it.name.contains("Frango", ignoreCase = true) && line.product.name.contains("Frango", ignoreCase = true) } ||
                stockList.any { it.name.contains("Cacuso", ignoreCase = true) && line.product.name.contains("Cacuso", ignoreCase = true) }
        } ?: return
        val ingredient = stockList.firstOrNull {
            (firstMatch.product.name.contains("Frango", ignoreCase = true) && it.name.contains("Frango", ignoreCase = true)) ||
                (firstMatch.product.name.contains("Cacuso", ignoreCase = true) && it.name.contains("Cacuso", ignoreCase = true))
        } ?: return
        val qtyDeduction = -0.25 * firstMatch.quantity
        repository.adjustInventory(ingredient, qtyDeduction, "SALE_DEDUCTION", "Venda $orderNum", "Sistema Receita")
    }

    fun syncOfflineQueue() {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            val res = repository.syncPendingOrders(currentUserId)
            _isSyncing.value = false
            val count = res.getOrDefault(0)
            _toastMessage.value = if (count > 0) "$count pedido(s) sincronizados!" else "Tudo sincronizado"
        }
    }

    // --- KDS & Order Management ---
    fun advanceOrderStatus(order: OrderRecord, nextStatus: String) {
        viewModelScope.launch {
            val res = repository.updateOrderStatus(order.id, nextStatus)
            if (res.isSuccess) {
                repository.logAudit(actorLabel(), _activeRole.value.name, "ORDER_STATUS", "ORDER", "${order.orderNumber} -> $nextStatus")
            }
        }
    }

    fun refundOrder(order: OrderRecord) {
        if (!_activeRole.value.canRefund) {
            _toastMessage.value = "Reembolso requer permissão de Gerente/Proprietário"
            return
        }
        viewModelScope.launch {
            val res = repository.refundOrder(order.id)
            if (res.isSuccess) {
                repository.logAudit(actorLabel(), _activeRole.value.name, "REFUND_ORDER", "ORDER", "${order.orderNumber} reembolsado")
                _toastMessage.value = "Pedido ${order.orderNumber} reembolsado"
            }
        }
    }

    fun simulateIncomingMarketplaceOrder() {
        val sampleDish = products.value.firstOrNull { it.marketplacePublished && it.available } ?: return
        viewModelScope.launch {
            val cfg = pricingConfig.value
            val num = "MKT-${(2000..9999).random()}"
            val sub = sampleDish.price * 2
            val tax = sub * (cfg.taxRate / 100.0)
            val fee = cfg.deliveryFee
            repository.createOrderOnline(
                OrderRecord(
                    orderNumber = num,
                    idempotencyKey = "mkt_${System.currentTimeMillis()}",
                    orderType = "MARKETPLACE",
                    status = "NEW",
                    paymentStatus = "PAID",
                    paymentMethod = "MULTICAIXA",
                    customerName = "Cliente PITAQUI App",
                    customerPhone = "+244 923 890 311",
                    branchId = effectiveBranchId(),
                    cashierName = "PITAQUI Marketplace",
                    station = sampleDish.station,
                    priority = "HIGH",
                    itemsSummary = "2x ${sampleDish.name}",
                    itemCount = 2L,
                    subtotal = sub,
                    tax = tax,
                    deliveryFee = fee,
                    costTotal = sampleDish.costPrice * 2,
                    total = sub + tax + fee,
                    amountPaid = sub + tax + fee,
                    notes = "Pedido online recebido automaticamente",
                ),
            )
            _toastMessage.value = "Novo pedido PITAQUI Marketplace: $num"
        }
    }

    // --- Floor Plan ---
    fun addTable(number: String, area: String, capacity: Long) {
        viewModelScope.launch {
            val res = repository.saveTable(
                DiningTable(number = number, area = area, capacity = capacity, status = "AVAILABLE", branchId = effectiveBranchId()),
            )
            if (res.isSuccess) _toastMessage.value = "Mesa $number adicionada"
        }
    }

    fun updateTableStatus(tableId: String, status: String, waiter: String? = null, guests: Long? = null) {
        viewModelScope.launch {
            val clearTotal = if (status == "AVAILABLE") 0.0 else null
            val clearGuests = if (status == "AVAILABLE") 0L else guests
            repository.updateTableStatus(tableId, status, waiterName = waiter, activeTotal = clearTotal, guestCount = clearGuests)
        }
    }

    fun transferTable(fromTable: DiningTable, toTable: DiningTable) {
        viewModelScope.launch {
            repository.updateTableStatus(
                tableId = toTable.id,
                status = if (fromTable.status == "AVAILABLE") "OCCUPIED" else fromTable.status,
                waiterName = fromTable.waiterName,
                activeTotal = fromTable.activeTotal,
                guestCount = fromTable.guestCount,
            )
            repository.updateTableStatus(
                tableId = fromTable.id,
                status = "AVAILABLE",
                waiterName = "",
                activeTotal = 0.0,
                guestCount = 0L,
            )
            _toastMessage.value = "Transferido ${fromTable.number} → ${toTable.number}"
        }
    }

    // --- Menu Management ---
    fun saveProduct(product: Product) {
        if (!_activeRole.value.canManageMenu) {
            _toastMessage.value = "Sem permissão para editar cardápio"
            return
        }
        viewModelScope.launch {
            val res = repository.saveProduct(product)
            if (res.isSuccess) _toastMessage.value = "Produto guardado: ${product.name}"
        }
    }

    fun toggleProductAvailability(p: Product) {
        viewModelScope.launch {
            repository.toggleProductAvailability(p.id, !p.available)
        }
    }

    fun toggleProductMarketplace(p: Product) {
        viewModelScope.launch {
            repository.toggleProductMarketplace(p.id, !p.marketplacePublished)
        }
    }

    // --- Inventory & Suppliers ---
    fun addInventoryItem(name: String, category: String, unit: String, qty: Double, minQty: Double, unitCost: Double, supplier: String) {
        viewModelScope.launch {
            val res = repository.addInventoryItem(
                InventoryItem(
                    name = name,
                    category = category,
                    unit = unit,
                    currentQty = qty,
                    minQty = minQty,
                    maxQty = minQty * 4,
                    unitCost = unitCost,
                    supplierName = supplier,
                    branchId = effectiveBranchId(),
                ),
            )
            if (res.isSuccess) _toastMessage.value = "Ingrediente adicionado"
        }
    }

    fun adjustStock(item: InventoryItem, delta: Double, type: String, reason: String) {
        viewModelScope.launch {
            val res = repository.adjustInventory(item, delta, type, reason, actorLabel())
            if (res.isSuccess) _toastMessage.value = "Stock atualizado: ${item.name}"
        }
    }

    fun convertLowStockToPO(item: InventoryItem) {
        val orderQty = (item.maxQty - item.currentQty).coerceAtLeast(item.minQty * 2)
        val total = orderQty * item.unitCost
        viewModelScope.launch {
            val poNum = "PO-${(1000..9999).random()}"
            val res = repository.createPurchaseOrder(
                PurchaseOrder(
                    poNumber = poNum,
                    supplierName = item.supplierName.ifBlank { "Fornecedor Geral" },
                    itemsSummary = "${String.format(Locale.US, "%.1f", orderQty)} ${item.unit} x ${item.name}",
                    totalAmount = total,
                    status = "DRAFT",
                    branchId = effectiveBranchId(),
                ),
            )
            if (res.isSuccess) _toastMessage.value = "Ordem rascunho $poNum criada"
        }
    }

    fun addSupplier(name: String, contact: String, phone: String, category: String) {
        viewModelScope.launch {
            repository.addSupplier(Supplier(name = name, contactName = contact, phone = phone, category = category))
            _toastMessage.value = "Fornecedor registado"
        }
    }

    fun advancePOStatus(po: PurchaseOrder, next: String) {
        if (next == "APPROVED" && !_activeRole.value.canApprovePO) {
            _toastMessage.value = "Sem permissão para aprovar compras"
            return
        }
        viewModelScope.launch {
            repository.updatePurchaseOrderStatus(po.id, next)
            _toastMessage.value = "${po.poNumber} → $next"
        }
    }

    // --- CRM ---
    fun addCustomer(name: String, phone: String, email: String, segment: String) {
        viewModelScope.launch {
            repository.addCustomer(Customer(name = name, phone = phone, email = email, segment = segment))
            _toastMessage.value = "Cliente adicionado"
        }
    }

    // --- Employees & Shifts ---
    fun addEmployee(name: String, role: String, phone: String) {
        viewModelScope.launch {
            repository.addEmployee(Employee(name = name, role = role, phone = phone, branchId = effectiveBranchId()))
            _toastMessage.value = "Colaborador registado"
        }
    }

    fun toggleEmployeeClock(emp: Employee) {
        viewModelScope.launch {
            repository.toggleEmployeeClock(emp.id, !emp.clockedIn)
        }
    }

    fun openCashShift(cashierName: String, openingCash: Double) {
        viewModelScope.launch {
            repository.openShift(cashierName, effectiveBranchId(), openingCash)
            _toastMessage.value = "Turno de caixa aberto"
        }
    }

    fun closeCashShift(shift: CashShift, declaredCash: Double, notes: String) {
        val expected = calculateExpectedShiftCash(shift, orders.value)
        viewModelScope.launch {
            repository.closeShift(shift.id, expected, declaredCash, notes)
            repository.logAudit(
                actorLabel(),
                _activeRole.value.name,
                "CLOSE_SHIFT",
                "SHIFT",
                "Declarado: $declaredCash / Esperado: $expected (Branch=${shift.branchId})",
            )
            _toastMessage.value = "Turno fechado e reconciliado"
        }
    }

    // --- Branches & Expenses ---
    fun addBranch(name: String, address: String, phone: String, hours: String) {
        viewModelScope.launch {
            val cfg = pricingConfig.value
            repository.addBranch(
                Branch(
                    name = name,
                    address = address,
                    phone = phone,
                    taxRate = cfg.taxRate,
                    serviceChargeRate = cfg.serviceChargeRate,
                    openingHours = hours,
                ),
            )
            _toastMessage.value = "Filial criada: $name"
        }
    }

    fun addExpense(title: String, category: String, amount: Double) {
        viewModelScope.launch {
            repository.addExpense(Expense(title = title, category = category, amount = amount, branchId = effectiveBranchId(), recordedBy = actorLabel()))
            _toastMessage.value = "Despesa registada"
        }
    }

    // --- Real Firebase AI Logic Business Assistant ---
    fun askAiAssistant(question: String) {
        if (question.isBlank()) return
        val langLabel = if (_language.value == AppLanguage.PT_AO) "Portuguese (Angola)" else "English"
        val curr = profile.value?.currency ?: "AOA"
        val fs = financialSummary.value
        val lowStock = filteredInventory.value.filter { it.currentQty <= it.minQty }
            .joinToString("; ") { "${it.name}: ${it.currentQty}/${it.minQty} ${it.unit}" }
            .ifBlank { "None" }
        val prodMargins = products.value.take(12).joinToString("; ") { p ->
            val marginPct = if (p.price > 0) ((p.price - p.costPrice) / p.price * 100).toInt() else 0
            "${p.name} (${p.category}): price=${formatCurrency(p.price, curr)}, cost=${formatCurrency(p.costPrice, curr)}, margin=${marginPct}%"
        }.ifBlank { "No products yet" }
        val recentOrdersText = filteredOrders.value.take(15).joinToString("; ") { o ->
            "${o.orderNumber} [${o.orderType}/${o.status}/${o.paymentMethod}] total=${formatCurrency(o.total, curr)} items=${o.itemsSummary}"
        }.ifBlank { "No orders yet" }
        val branchesText = branches.value.joinToString("; ") { "${it.name} (${it.status})" }

        val fullPrompt = """
            Respond in $langLabel.
            Restaurant: ${profile.value?.businessName ?: "Pitaqui Bistro"} | Currency: $curr | Branches: $branchesText
            CONFIRMED FINANCIAL SNAPSHOT:
            - Gross Sales: ${formatCurrency(fs.grossSales, curr)}
            - Discounts: ${formatCurrency(fs.discounts, curr)}
            - Refunds: ${formatCurrency(fs.refunds, curr)}
            - Net Sales: ${formatCurrency(fs.netSales, curr)}
            - COGS: ${formatCurrency(fs.cogs, curr)}
            - Expenses: ${formatCurrency(fs.expenses, curr)}
            - Gross Profit: ${formatCurrency(fs.grossProfit, curr)}
            - Net Profit: ${formatCurrency(fs.netProfit, curr)}
            - Order Count: ${fs.orderCount} | Avg Order Value: ${formatCurrency(fs.averageOrderValue, curr)}
            LOW STOCK ALERTS: $lowStock
            MENU & MARGINS: $prodMargins
            RECENT ORDERS: $recentOrdersText
            
            USER QUESTION: $question
        """.trimIndent()

        viewModelScope.launch {
            _aiState.value = AiInsightState.Loading
            try {
                var finalAnswer = ""
                aiService.streamInsight(fullPrompt).collect { partial ->
                    finalAnswer = partial
                    _aiState.value = AiInsightState.Streaming(partial)
                }
                if (finalAnswer.isNotBlank()) {
                    _aiState.value = AiInsightState.Success(finalAnswer)
                    _aiHistory.update { (it + (question to finalAnswer)).takeLast(12) }
                } else {
                    _aiState.value = AiInsightState.Error("Resposta vazia do assistente IA.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Assistant error", e)
                _aiState.value = AiInsightState.Error(e.localizedMessage ?: "Falha ao consultar assistente IA.")
            }
        }
    }
}
