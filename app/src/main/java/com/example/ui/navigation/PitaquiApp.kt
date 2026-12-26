package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.TableRestaurant
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material.icons.rounded.TableRestaurant
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.core.AppLanguage
import com.example.core.NetworkMonitor
import com.example.core.tr
import com.example.data.ai.PitaquiAiService
import com.example.data.local.PitaquiLocalDatabase
import com.example.data.repository.RestaurantRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.AsyncLocalDrawable
import com.example.ui.components.ConnectivityBadge
import com.example.ui.components.ReceiptModalDialog
import com.example.ui.components.WindowClass
import com.example.ui.components.windowClassForWidth
import com.example.ui.screens.AdminSubscriptionsAuditScreen
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.BranchesMarketplaceScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EmployeesShiftsScreen
import com.example.ui.screens.FinanceReportsScreen
import com.example.ui.screens.FloorPlanScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.KdsScreen
import com.example.ui.screens.MenuManagementScreen
import com.example.ui.screens.ModulesHubScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PosScreen
import com.example.ui.screens.SubModule
import com.example.ui.screens.SuppliersScreen
import com.example.ui.theme.Gold400
import com.example.ui.theme.Gold500
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.viewmodel.RestaurantViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

enum class MainTab(
    val labelPt: String,
    val labelEn: String,
    val iconSelected: ImageVector,
    val iconUnselected: ImageVector,
) {
    DASHBOARD("Painel", "Home", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    POS("POS", "POS", Icons.Rounded.PointOfSale, Icons.Outlined.PointOfSale),
    FLOOR("Mesas", "Floor", Icons.Rounded.TableRestaurant, Icons.Outlined.TableRestaurant),
    KDS("Cozinha", "KDS", Icons.Rounded.Kitchen, Icons.Outlined.Kitchen),
    MODULES("Módulos", "More", Icons.Rounded.GridView, Icons.Outlined.GridView),
}

@Composable
fun PitaquiRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            PitaquiAuthenticatedShell(
                currentUserId = user.uid,
                userDisplayName = user.displayName,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PitaquiAuthenticatedShell(
    currentUserId: String,
    userDisplayName: String?,
) {
    val vm: RestaurantViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val dbId = app.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(dbId)
                val localDb = PitaquiLocalDatabase.getInstance(app)
                val repo = RestaurantRepository(firestore, localDb.offlineDao())
                RestaurantViewModel(
                    repository = repo,
                    networkMonitor = NetworkMonitor(app),
                    aiService = PitaquiAiService(),
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName,
                )
            }
        },
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val lang by vm.language.collectAsStateWithLifecycle()
    val activeRole by vm.activeRole.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val profileLoaded by vm.profileLoaded.collectAsStateWithLifecycle()
    val isOnboardingSubmitting by vm.isOnboardingSubmitting.collectAsStateWithLifecycle()
    val onboardingError by vm.onboardingError.collectAsStateWithLifecycle()
    val branches by vm.branches.collectAsStateWithLifecycle()
    val activeBranchId by vm.activeBranchId.collectAsStateWithLifecycle()
    val pricingConfig by vm.pricingConfig.collectAsStateWithLifecycle()
    val products by vm.products.collectAsStateWithLifecycle()
    val orders by vm.filteredOrders.collectAsStateWithLifecycle()
    val tables by vm.filteredTables.collectAsStateWithLifecycle()
    val inventory by vm.filteredInventory.collectAsStateWithLifecycle()
    val stockMovements by vm.stockMovements.collectAsStateWithLifecycle()
    val suppliers by vm.suppliers.collectAsStateWithLifecycle()
    val purchaseOrders by vm.purchaseOrders.collectAsStateWithLifecycle()
    val customers by vm.customers.collectAsStateWithLifecycle()
    val employees by vm.employees.collectAsStateWithLifecycle()
    val shifts by vm.filteredShifts.collectAsStateWithLifecycle()
    val expenses by vm.filteredExpenses.collectAsStateWithLifecycle()
    val auditLogs by vm.auditLogs.collectAsStateWithLifecycle()
    val pendingTx by vm.pendingTransactions.collectAsStateWithLifecycle()
    val financials by vm.financialSummary.collectAsStateWithLifecycle()
    val cart by vm.cart.collectAsStateWithLifecycle()
    val receipt by vm.lastReceipt.collectAsStateWithLifecycle()
    val aiState by vm.aiState.collectAsStateWithLifecycle()
    val aiHistory by vm.aiHistory.collectAsStateWithLifecycle()
    val toast by vm.toastMessage.collectAsStateWithLifecycle()
    val errorBanner by vm.errorBanner.collectAsStateWithLifecycle()

    if (!profileLoaded) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Navy950),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = Gold500)
        }
        return
    }

    val currentProfile = profile
    if (currentProfile == null || !currentProfile.onboardingCompleted || currentProfile.businessName.isBlank()) {
        OnboardingScreen(
            initialDisplayName = userDisplayName,
            isSubmitting = isOnboardingSubmitting,
            errorMessage = onboardingError,
            onClearError = vm::clearOnboardingError,
            onComplete = vm::completeOnboarding,
            onSignOut = { signOutUser(credentialManager, scope) },
        )
        return
    }

    var activeTab by remember { mutableStateOf(MainTab.DASHBOARD) }
    var activeSubModule by remember { mutableStateOf<SubModule?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val activeMarket = com.example.core.AppMarket.resolve(profile?.countryCode, profile?.currency, profile?.timezone)
    val currency = profile?.currency ?: activeMarket.defaultCurrency
    val pendingCount = remember(pendingTx) { pendingTx.count { it.syncStatus == "PENDING" } }
    val activeBranchLabel = remember(branches, activeBranchId, lang) {
        if (activeBranchId.isBlank()) tr(lang, "Todas Filiais", "All Branches")
        else branches.firstOrNull { it.id == activeBranchId }?.name ?: tr(lang, "Todas Filiais", "All Branches")
    }
    val promoHint = remember(pricingConfig.promoCodesRaw) {
        pricingConfig.promoCodes.keys.take(2).joinToString(" / ")
    }

    // Safe back navigation from sub-modules or secondary tabs
    BackHandler(enabled = activeSubModule != null || activeTab != MainTab.DASHBOARD) {
        if (activeSubModule != null) {
            activeSubModule = null
        } else {
            activeTab = MainTab.DASHBOARD
        }
    }

    LaunchedEffect(toast) {
        toast?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearToast()
        }
    }

    LaunchedEffect(errorBanner) {
        errorBanner?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearError()
        }
    }

    // Auto-sync queued offline orders when connectivity returns
    LaunchedEffect(isOnline, pendingCount) {
        if (isOnline && pendingCount > 0) {
            vm.syncOfflineQueue()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val windowClass = windowClassForWidth(maxWidth)
        val useSidebar = windowClass.isExpanded
        val useRail = windowClass == WindowClass.MEDIUM

        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            if (useSidebar) {
                TabletPermanentSidebar(
                    activeTab = activeTab,
                    activeSubModule = activeSubModule,
                    lang = lang,
                    businessName = profile?.businessName ?: "Pitaqui OS",
                    activeRoleLabel = activeRole.label(lang),
                    currency = currency,
                    onSelectTab = { tab ->
                        activeSubModule = null
                        activeTab = tab
                    },
                    onSelectSubModule = { mod ->
                        activeSubModule = mod
                    },
                    onToggleLanguage = vm::setLanguage,
                    onSignOut = { signOutUser(credentialManager, scope) },
                )
            }

            Scaffold(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = Navy900,
                        ),
                        navigationIcon = {
                            if (activeSubModule != null && !useSidebar) {
                                IconButton(onClick = { activeSubModule = null }) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                                }
                            } else if (!useSidebar) {
                                Box(modifier = Modifier.padding(start = 12.dp)) {
                                    AsyncLocalDrawable(
                                        resId = R.drawable.img_icon_pitaqui,
                                        contentDescription = "PITAQUI",
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(8.dp)),
                                    )
                                }
                            }
                        },
                        title = {
                            Column(modifier = Modifier.padding(start = if (useSidebar) 4.dp else 6.dp)) {
                                Text(
                                    text = activeSubModule?.let { tr(lang, it.titlePt, it.titleEn) }
                                        ?: if (useSidebar) tr(lang, activeTab.labelPt, activeTab.labelEn) else "PITAQUI OS",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${activeRole.label(lang)} • $currency • ${profile?.timezone ?: "Africa/Luanda"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Gold500,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        },
                        actions = {
                            if (branches.isNotEmpty()) {
                                var branchMenuOpen by remember { mutableStateOf(false) }
                                Box {
                                    TextButton(
                                        onClick = { branchMenuOpen = true },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("branch_switcher_button"),
                                    ) {
                                        Icon(
                                            Icons.Rounded.Store,
                                            contentDescription = tr(lang, "Trocar filial", "Switch branch"),
                                            tint = Navy900,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = activeBranchLabel.take(14),
                                            color = Navy900,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = branchMenuOpen,
                                        onDismissRequest = { branchMenuOpen = false },
                                    ) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    tr(lang, "Todas as Filiais", "All Branches"),
                                                    fontWeight = if (activeBranchId.isBlank()) FontWeight.Bold else FontWeight.Normal,
                                                )
                                            },
                                            onClick = {
                                                vm.setActiveBranch("")
                                                branchMenuOpen = false
                                            },
                                        )
                                        branches.forEach { b ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        b.name,
                                                        fontWeight = if (activeBranchId == b.id) FontWeight.Bold else FontWeight.Normal,
                                                    )
                                                },
                                                onClick = {
                                                    vm.setActiveBranch(b.id)
                                                    branchMenuOpen = false
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                            if (useSidebar) {
                                TextButton(
                                    onClick = { vm.setLanguage(lang.next()) },
                                ) {
                                    Text(
                                        lang.label,
                                        fontWeight = FontWeight.Bold,
                                        color = Navy900,
                                    )
                                }
                            }
                            ConnectivityBadge(
                                isOnline = isOnline,
                                pendingCount = pendingCount,
                                onSyncClick = { vm.syncOfflineQueue() },
                                lang = lang,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                        },
                    )
                },
                bottomBar = {
                    if (!useRail && !useSidebar && activeSubModule == null) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { activeTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.iconSelected else tab.iconUnselected,
                                            contentDescription = tr(lang, tab.labelPt, tab.labelEn),
                                        )
                                    },
                                    label = { Text(tr(lang, tab.labelPt, tab.labelEn), fontSize = 11.sp) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Navy900,
                                        selectedTextColor = Navy900,
                                        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                    ),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            Spacer(modifier = Modifier.size(8.dp))
                            MainTab.entries.forEach { tab ->
                                val selected = activeTab == tab && activeSubModule == null
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        activeSubModule = null
                                        activeTab = tab
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.iconSelected else tab.iconUnselected,
                                            contentDescription = tr(lang, tab.labelPt, tab.labelEn),
                                        )
                                    },
                                    label = { Text(tr(lang, tab.labelPt, tab.labelEn), fontSize = 10.sp) },
                                )
                            }
                        }
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (val sub = activeSubModule) {
                            SubModule.MENU -> MenuManagementScreen(
                                products = products,
                                currencyCode = currency,
                                lang = lang,
                                onSaveProduct = vm::saveProduct,
                                onToggleAvailable = vm::toggleProductAvailability,
                                onToggleMarketplace = vm::toggleProductMarketplace,
                            )
                        SubModule.INVENTORY -> InventoryScreen(
                            inventory = inventory,
                            movements = stockMovements,
                            currencyCode = currency,
                            lang = lang,
                            onAddItem = vm::addInventoryItem,
                            onAdjustStock = vm::adjustStock,
                            onConvertLowStockToPO = vm::convertLowStockToPO,
                        )
                        SubModule.SUPPLIERS -> SuppliersScreen(
                            suppliers = suppliers,
                            purchaseOrders = purchaseOrders,
                            currencyCode = currency,
                            lang = lang,
                            onAddSupplier = vm::addSupplier,
                            onAdvancePO = vm::advancePOStatus,
                        )
                        SubModule.CRM -> CustomersScreen(
                            customers = customers,
                            currencyCode = currency,
                            lang = lang,
                            onAddCustomer = vm::addCustomer,
                        )
                        SubModule.STAFF -> EmployeesShiftsScreen(
                            employees = employees,
                            shifts = shifts,
                            currencyCode = currency,
                            lang = lang,
                            onAddEmployee = vm::addEmployee,
                            onToggleClock = vm::toggleEmployeeClock,
                            onOpenShift = vm::openCashShift,
                            onCloseShift = vm::closeCashShift,
                        )
                        SubModule.FINANCE -> FinanceReportsScreen(
                            financials = financials,
                            orders = orders,
                            expenses = expenses,
                            currencyCode = currency,
                            taxRate = profile?.taxRate ?: activeMarket.defaultTaxRate,
                            lang = lang,
                            taxLabel = activeMarket.taxLabel,
                            onAddExpense = vm::addExpense,
                        )
                        SubModule.AI -> AiAssistantScreen(
                            aiState = aiState,
                            history = aiHistory,
                            lang = lang,
                            onAsk = vm::askAiAssistant,
                        )
                        SubModule.BRANCHES -> BranchesMarketplaceScreen(
                            profile = profile,
                            branches = branches,
                            orders = orders,
                            lang = lang,
                            onToggleMarketplace = vm::toggleMarketplace,
                            onAddBranch = vm::addBranch,
                        )
                        SubModule.ADMIN -> AdminSubscriptionsAuditScreen(
                            profile = profile,
                            auditLogs = auditLogs,
                            lang = lang,
                            onChangePlan = vm::setSubscriptionPlan,
                            onChangeCurrency = vm::setCurrency,
                            onChangeMarket = vm::setMarket,
                            onSaveBusinessSettings = vm::updateBusinessSettings,
                        )
                        null -> when (activeTab) {
                            MainTab.DASHBOARD -> DashboardScreen(
                                profile = profile,
                                branches = branches,
                                orders = orders,
                                tables = tables,
                                inventory = inventory,
                                financials = financials,
                                lang = lang,
                                activeRole = activeRole,
                                onNavigatePos = { activeTab = MainTab.POS },
                                onNavigateKds = { activeTab = MainTab.KDS },
                                onNavigateFloor = { activeTab = MainTab.FLOOR },
                                onOpenAi = { activeSubModule = SubModule.AI },
                                onOpenInventory = { activeSubModule = SubModule.INVENTORY },
                                onOpenFinance = { activeSubModule = SubModule.FINANCE },
                            )
                            MainTab.POS -> PosScreen(
                                products = products,
                                customers = customers,
                                promoHint = promoHint,
                                cart = cart,
                                currencyCode = currency,
                                lang = lang,
                                isOnline = isOnline,
                                market = activeMarket,
                                onAddProduct = vm::addToCart,
                                onUpdateQty = vm::updateCartQty,
                                onSetOrderType = vm::setOrderType,
                                onApplyPromo = vm::applyPromoCode,
                                onSelectCustomer = vm::selectCartCustomer,
                                onSuspendCart = vm::suspendCurrentCart,
                                onRestoreSuspended = vm::restoreSuspendedCart,
                                onClearCart = vm::clearCart,
                                onCheckout = vm::checkoutCart,
                            )
                            MainTab.FLOOR -> FloorPlanScreen(
                                tables = tables,
                                currencyCode = currency,
                                lang = lang,
                                onAddTable = vm::addTable,
                                onUpdateStatus = vm::updateTableStatus,
                                onTransferTable = vm::transferTable,
                                onOpenTableInPos = { table ->
                                    vm.attachTableToCart(table)
                                    activeTab = MainTab.POS
                                },
                            )
                            MainTab.KDS -> KdsScreen(
                                orders = orders,
                                lang = lang,
                                onAdvanceStatus = vm::advanceOrderStatus,
                                onRefundOrder = vm::refundOrder,
                            )
                            MainTab.MODULES -> ModulesHubScreen(
                                lang = lang,
                                activeRole = activeRole,
                                onSelectModule = { activeSubModule = it },
                                onSelectRole = vm::setRole,
                                onToggleLanguage = vm::setLanguage,
                                onSignOut = {
                                    signOutUser(credentialManager, scope)
                                },
                            )
                        }
                    }
                }
                }
            }
        }
    }

    receipt?.let { rec ->
        ReceiptModalDialog(
            receipt = rec,
            currencyCode = currency,
            lang = lang,
            onDismiss = vm::dismissReceipt,
        )
    }
}

@Composable
private fun TabletPermanentSidebar(
    activeTab: MainTab,
    activeSubModule: SubModule?,
    lang: AppLanguage,
    businessName: String,
    activeRoleLabel: String,
    currency: String,
    onSelectTab: (MainTab) -> Unit,
    onSelectSubModule: (SubModule) -> Unit,
    onToggleLanguage: (AppLanguage) -> Unit,
    onSignOut: () -> Unit,
) {
    Surface(
        color = Navy950,
        contentColor = Color.White,
        modifier = Modifier
            .width(248.dp)
            .fillMaxHeight(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 14.dp),
        ) {
            // Brand Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                AsyncLocalDrawable(
                    resId = R.drawable.img_icon_pitaqui,
                    contentDescription = "PITAQUI",
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PITAQUI OS",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                    )
                    Text(
                        text = businessName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Gold400,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = tr(lang, "OPERAÇÕES", "OPERATIONS"),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF94A3B8),
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
                MainTab.entries.forEach { tab ->
                    val selected = activeSubModule == null && activeTab == tab
                    SidebarNavItem(
                        icon = if (selected) tab.iconSelected else tab.iconUnselected,
                        label = tr(lang, tab.labelPt, tab.labelEn),
                        selected = selected,
                        tag = "sidebar_tab_${tab.name.lowercase()}",
                        onClick = { onSelectTab(tab) },
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = tr(lang, "GESTÃO & BI", "MANAGEMENT & BI"),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF94A3B8),
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
                SubModule.entries.forEach { mod ->
                    val selected = activeSubModule == mod
                    SidebarNavItem(
                        icon = mod.icon,
                        label = tr(lang, mod.titlePt, mod.titleEn),
                        selected = selected,
                        tag = "sidebar_mod_${mod.name.lowercase()}",
                        onClick = { onSelectSubModule(mod) },
                    )
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.12f), modifier = Modifier.padding(vertical = 8.dp))

            // Footer: role pill + language + sign out
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$activeRoleLabel • $currency",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFCBD5E1),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = lang.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = Gold400,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            onToggleLanguage(lang.next())
                        }
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                )
            }

            SidebarNavItem(
                icon = Icons.AutoMirrored.Rounded.Logout,
                label = tr(lang, "Terminar Sessão", "Sign Out"),
                selected = false,
                tint = Color(0xFFFCA5A5),
                tag = "sidebar_sign_out",
                onClick = onSignOut,
            )
        }
    }
}

@Composable
private fun SidebarNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    tag: String,
    tint: Color? = null,
    onClick: () -> Unit,
) {
    val bgColor = if (selected) Gold500.copy(alpha = 0.2f) else Color.Transparent
    val fgColor = tint ?: if (selected) Gold400 else Color(0xFFE2E8F0)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(tag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = fgColor,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
