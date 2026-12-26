package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AppLanguage
import com.example.core.AppMarket
import com.example.core.formatCurrency
import com.example.core.formatRateLabel
import com.example.core.tr
import com.example.data.model.Customer
import com.example.data.model.Product
import com.example.ui.components.AsyncLocalDrawable
import com.example.ui.components.EmptyModuleState
import com.example.ui.components.ExecutiveCard
import com.example.ui.components.ResponsiveDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.dishDrawableRes
import com.example.ui.components.windowClassForWidth
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.Crimson700
import com.example.ui.theme.Gold500
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.viewmodel.PosCartState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PosScreen(
    products: List<Product>,
    customers: List<Customer>,
    promoHint: String,
    cart: PosCartState,
    currencyCode: String,
    lang: AppLanguage,
    isOnline: Boolean,
    market: AppMarket = AppMarket.fromCurrency(currencyCode),
    onAddProduct: (Product, String, Double, List<String>, String) -> Unit,
    onUpdateQty: (String, Int) -> Unit,
    onSetOrderType: (String) -> Unit,
    onApplyPromo: (String) -> Unit,
    onSelectCustomer: (Customer?) -> Unit,
    onSuspendCart: () -> Unit,
    onRestoreSuspended: (String) -> Unit,
    onClearCart: () -> Unit,
    onCheckout: (String, Double) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }
    var customizingProduct by remember { mutableStateOf<Product?>(null) }
    var showCheckoutDialog by remember { mutableStateOf(false) }
    var showCartModal by remember { mutableStateOf(false) }

    val categories = remember(products) {
        listOf("ALL", "FAV") + products.map { it.category }.distinct().sorted()
    }

    val filteredProducts = remember(products, searchQuery, selectedCategory) {
        products.filter { p ->
            val matchCat = when (selectedCategory) {
                "ALL" -> true
                "FAV" -> p.favorite
                else -> p.category == selectedCategory
            }
            val matchQuery = searchQuery.isBlank() ||
                p.name.contains(searchQuery, ignoreCase = true) ||
                p.sku.contains(searchQuery, ignoreCase = true)
            matchCat && matchQuery
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val windowClass = windowClassForWidth(maxWidth)
        val isWide = maxWidth >= 680.dp
        val isExpanded = windowClass.isExpanded

        Row(modifier = Modifier.fillMaxSize()) {
            // Left: Product Selection Grid
            Column(
                modifier = Modifier
                    .weight(if (isWide) 1f else 1f)
                    .fillMaxHeight(),
            ) {
                // Search & Order Type Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = if (isExpanded) 20.dp else 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isExpanded) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text(tr(lang, "Pesquisar prato, SKU ou código...", "Search dish, SKU or barcode...")) },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pos_search_input"),
                            )
                            Text(
                                "${filteredProducts.size} ${tr(lang, "artigos", "items")}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(tr(lang, "Pesquisar prato, SKU ou código...", "Search dish, SKU or barcode...")) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pos_search_input"),
                        )
                    }

                    if (isExpanded) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            categories.forEach { cat ->
                                val label = when (cat) {
                                    "ALL" -> tr(lang, "Todos", "All")
                                    "FAV" -> tr(lang, "Favoritos", "Favorites")
                                    else -> cat
                                }
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(label) },
                                    leadingIcon = if (cat == "FAV") {
                                        { Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                )
                            }
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(categories) { cat ->
                                val label = when (cat) {
                                    "ALL" -> tr(lang, "Todos", "All")
                                    "FAV" -> tr(lang, "Favoritos", "Favorites")
                                    else -> cat
                                }
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(label) },
                                    leadingIcon = if (cat == "FAV") {
                                        { Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                )
                            }
                        }
                    }

                    // Suspended Carts Bar
                    if (cart.suspendedCarts.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(cart.suspendedCarts, key = { it.id }) { sc ->
                                Surface(
                                    onClick = { onRestoreSuspended(sc.id) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(Icons.Rounded.PauseCircleOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Text(
                                            "${sc.label} • ${formatCurrency(sc.total, currencyCode)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                if (filteredProducts.isEmpty()) {
                    Box(modifier = Modifier.padding(20.dp)) {
                        EmptyModuleState(
                            icon = Icons.Rounded.RestaurantMenu,
                            title = tr(lang, "Sem produtos no cardápio", "No menu products found"),
                            description = tr(
                                lang,
                                "Adicione os seus pratos e bebidas no módulo Cardápio para iniciar vendas.",
                                "Add your dishes and drinks inside Menu Management to start selling.",
                            ),
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = if (isExpanded) 172.dp else 152.dp),
                        contentPadding = PaddingValues(
                            start = if (isExpanded) 20.dp else 12.dp,
                            end = if (isExpanded) 20.dp else 12.dp,
                            top = if (isExpanded) 16.dp else 12.dp,
                            bottom = if (!isWide && cart.lines.isNotEmpty()) 96.dp else 20.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(if (isExpanded) 14.dp else 10.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isExpanded) 14.dp else 10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        items(filteredProducts, key = { it.id }) { product ->
                            PosProductCard(
                                product = product,
                                currencyCode = currencyCode,
                                lang = lang,
                                onQuickAdd = {
                                    if (product.available) onAddProduct(product, "Regular", 0.0, emptyList(), "")
                                },
                                onCustomize = {
                                    if (product.available) customizingProduct = product
                                },
                            )
                        }
                    }
                }
            }

            // Right: Persistent Split Cart Panel on Medium / Expanded Tablet POS Terminals
            if (isWide) {
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Box(
                    modifier = Modifier
                        .widthIn(min = 320.dp, max = if (isExpanded) 410.dp else 340.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surface),
                ) {
                    PosCartPanel(
                        cart = cart,
                        customers = customers,
                        promoHint = promoHint,
                        currencyCode = currencyCode,
                        lang = lang,
                        isOnline = isOnline,
                        market = market,
                        onUpdateQty = onUpdateQty,
                        onSetOrderType = onSetOrderType,
                        onApplyPromo = onApplyPromo,
                        onSelectCustomer = onSelectCustomer,
                        onSuspendCart = onSuspendCart,
                        onClearCart = onClearCart,
                        onOpenCheckout = { showCheckoutDialog = true },
                    )
                }
            }
        }

        // Compact phone floating Cart bar
        if (!isWide && cart.lines.isNotEmpty()) {
            Surface(
                onClick = { showCartModal = true },
                shape = RoundedCornerShape(16.dp),
                color = Navy900,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(14.dp)
                    .testTag("pos_floating_cart_bar"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Gold500),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("${cart.totalQty}", color = Navy950, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Column {
                            Text(
                                tr(lang, "Ver Pedido / Pagar", "View Cart / Pay"),
                                color = Color.White,
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                "${cart.orderType}${if (cart.selectedTableName.isNotBlank()) " • ${cart.selectedTableName}" else ""}",
                                color = Color(0xFFCBD5E1),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                    Text(
                        formatCurrency(cart.total, currencyCode),
                        color = Gold500,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                }
            }
        }
    }

    // Cart Modal for Phone
    if (showCartModal) {
        ResponsiveDialog(onDismissRequest = { showCartModal = false }, maxWidth = 480.dp) {
            Box(modifier = Modifier.height(600.dp)) {
                PosCartPanel(
                    cart = cart,
                    customers = customers,
                    promoHint = promoHint,
                    currencyCode = currencyCode,
                    lang = lang,
                    isOnline = isOnline,
                    market = market,
                    onUpdateQty = onUpdateQty,
                    onSetOrderType = onSetOrderType,
                    onApplyPromo = onApplyPromo,
                    onSelectCustomer = onSelectCustomer,
                    onSuspendCart = {
                        onSuspendCart()
                        showCartModal = false
                    },
                    onClearCart = {
                        onClearCart()
                        showCartModal = false
                    },
                    onOpenCheckout = {
                        showCartModal = false
                        showCheckoutDialog = true
                    },
                    onClose = { showCartModal = false },
                )
            }
        }
    }

    // Product Modifier Dialog
    customizingProduct?.let { prod ->
        ProductModifierDialog(
            product = prod,
            currencyCode = currencyCode,
            lang = lang,
            onDismiss = { customizingProduct = null },
            onConfirm = { sizeLabel, extra, mods, note ->
                onAddProduct(prod, sizeLabel, extra, mods, note)
                customizingProduct = null
            },
        )
    }

    // Checkout Payment Dialog
    if (showCheckoutDialog) {
        PosCheckoutDialog(
            total = cart.total,
            currencyCode = currencyCode,
            lang = lang,
            isOnline = isOnline,
            market = market,
            onDismiss = { showCheckoutDialog = false },
            onConfirm = { method, amount ->
                showCheckoutDialog = false
                onCheckout(method, amount)
            },
        )
    }
}

@Composable
private fun PosProductCard(
    product: Product,
    currencyCode: String,
    lang: AppLanguage,
    onQuickAdd: () -> Unit,
    onCustomize: () -> Unit,
) {
    ExecutiveCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = product.available, onClick = onQuickAdd)
            .testTag("pos_product_${product.sku}"),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f),
            ) {
                AsyncLocalDrawable(
                    resId = dishDrawableRes(product.imageKey),
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                if (!product.available) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.58f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        StatusPill(tr(lang, "ESGOTADO", "SOLD OUT"), "crimson")
                    }
                } else {
                    Surface(
                        onClick = onCustomize,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .minimumInteractiveComponentSize(),
                    ) {
                        Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = "Options", tint = Navy900, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    product.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${product.category} • ${product.station}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Text(
                    formatCurrency(product.price, currencyCode),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Navy900,
                )
            }
        }
    }
}

@Composable
private fun PosCartPanel(
    cart: PosCartState,
    customers: List<Customer>,
    promoHint: String,
    currencyCode: String,
    lang: AppLanguage,
    isOnline: Boolean,
    market: AppMarket = AppMarket.fromCurrency(currencyCode),
    onUpdateQty: (String, Int) -> Unit,
    onSetOrderType: (String) -> Unit,
    onApplyPromo: (String) -> Unit,
    onSelectCustomer: (Customer?) -> Unit,
    onSuspendCart: () -> Unit,
    onClearCart: () -> Unit,
    onOpenCheckout: () -> Unit,
    onClose: (() -> Unit)? = null,
) {
    var promoText by remember(cart.promoCode) { mutableStateOf(cart.promoCode) }
    var showCustomerPicker by remember { mutableStateOf(false) }
    val orderTypes = listOf("DINE_IN", "TAKEAWAY", "DELIVERY", "COLLECTION")
    val distinctStations = remember(cart.lines) { cart.lines.map { it.product.station }.distinct() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.ShoppingCart, contentDescription = null, tint = Navy900)
                Text(tr(lang, "Carrinho Atual", "Current Order"), style = MaterialTheme.typography.titleLarge)
            }
            Row {
                if (cart.lines.isNotEmpty()) {
                    IconButton(onClick = onSuspendCart) {
                        Icon(Icons.Rounded.PauseCircleOutline, contentDescription = tr(lang, "Suspender", "Suspend"))
                    }
                    IconButton(onClick = onClearCart) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = tr(lang, "Limpar", "Clear"), tint = Crimson700)
                    }
                }
                onClose?.let {
                    IconButton(onClick = it) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) {
            items(orderTypes) { type ->
                FilterChip(
                    selected = cart.orderType == type,
                    onClick = { onSetOrderType(type) },
                    label = {
                        Text(
                            when (type) {
                                "DINE_IN" -> tr(lang, "Sala", "Dine-in")
                                "TAKEAWAY" -> tr(lang, "Takeaway", "Takeaway")
                                "DELIVERY" -> tr(lang, "Entrega", "Delivery")
                                else -> tr(lang, "Recolha", "Pickup")
                            },
                            fontSize = 11.sp,
                        )
                    },
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (cart.selectedTableName.isNotBlank()) {
                StatusPill("${tr(lang, "Mesa", "Table")}: ${cart.selectedTableName}", "indigo")
            }
            if (distinctStations.size > 1) {
                StatusPill("${distinctStations.size} ${tr(lang, "estações KDS", "KDS stations")}", "amber")
            }
            Spacer(modifier = Modifier.weight(1f))
            Surface(
                onClick = { showCustomerPicker = true },
                shape = RoundedCornerShape(10.dp),
                color = if (cart.selectedCustomerId.isNotBlank()) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("pos_customer_picker_chip"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(14.dp), tint = Navy900)
                    Text(
                        text = cart.customerName.ifBlank { tr(lang, "Cliente CRM", "CRM Customer") },
                        style = MaterialTheme.typography.labelMedium,
                        color = Navy900,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 120.dp),
                    )
                }
            }
        }

        HorizontalDivider(color = BorderSubtle)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (cart.lines.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            tr(lang, "Toque num prato para adicionar", "Tap a dish to add"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            } else {
                items(cart.lines, key = { it.lineId }) { line ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(line.product.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val lineMeta = buildString {
                                if (line.sizeLabel.isNotBlank()) append(line.sizeLabel)
                                if (line.modifiers.isNotEmpty()) {
                                    if (isNotEmpty()) append(" • ")
                                    append(line.modifiers.joinToString(", "))
                                }
                                if (line.note.isNotBlank()) {
                                    if (isNotEmpty()) append(" • ")
                                    append(line.note)
                                }
                            }
                            if (lineMeta.isNotBlank()) {
                                Text(
                                    lineMeta,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                formatCurrency(line.lineTotal, currencyCode),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        IconButton(onClick = { onUpdateQty(line.lineId, -1) }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease", modifier = Modifier.size(18.dp))
                        }
                        Text("${line.quantity}", fontWeight = FontWeight.Bold, fontFamily = JetBrainsMonoFamily)
                        IconButton(onClick = { onUpdateQty(line.lineId, 1) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Promo Code Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedTextField(
                value = promoText,
                onValueChange = { promoText = it },
                placeholder = { Text(promoHint.ifBlank { tr(lang, "Código promo", "Promo code") }, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Rounded.LocalOffer, contentDescription = null, modifier = Modifier.size(16.dp)) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(onClick = { onApplyPromo(promoText) }, modifier = Modifier.height(52.dp)) {
                Text(tr(lang, "Aplicar", "Apply"))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = BorderSubtle)
        Spacer(modifier = Modifier.height(8.dp))

        CartTotalLine(tr(lang, "Subtotal", "Subtotal"), formatCurrency(cart.subtotal, currencyCode))
        if (cart.discountAmount > 0) {
            CartTotalLine("${tr(lang, "Desconto", "Discount")} (-${cart.discountPercent.toInt()}%)", "-${formatCurrency(cart.discountAmount, currencyCode)}")
        }
        CartTotalLine("${market.taxLabel} (${formatRateLabel(cart.taxRate)})", formatCurrency(cart.taxAmount, currencyCode))
        if (cart.serviceCharge > 0) {
            CartTotalLine(
                "${tr(lang, "Serviço", "Service")} (${formatRateLabel(cart.serviceChargeRate)})",
                formatCurrency(cart.serviceCharge, currencyCode),
            )
        }
        if (cart.deliveryFee > 0) CartTotalLine(tr(lang, "Entrega", "Delivery"), formatCurrency(cart.deliveryFee, currencyCode))

        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("TOTAL", style = MaterialTheme.typography.titleLarge, color = Navy900)
            Text(
                formatCurrency(cart.total, currencyCode),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = Navy900,
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onOpenCheckout,
            enabled = cart.lines.isNotEmpty(),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Navy900),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("pos_checkout_button"),
        ) {
            Text(
                if (isOnline) tr(lang, "Cobrar Agora", "Charge Now") else tr(lang, "Registar Offline", "Record Offline"),
                fontWeight = FontWeight.Bold,
            )
        }
    }

    if (showCustomerPicker) {
        ResponsiveDialog(onDismissRequest = { showCustomerPicker = false }, maxWidth = 460.dp) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(tr(lang, "Associar Cliente CRM", "Link CRM Customer"), style = MaterialTheme.typography.titleLarge)
                Text(
                    tr(lang, "Pontos de fidelidade serão creditados automaticamente após pagamento.", "Loyalty points are credited automatically after checkout."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (cart.selectedCustomerId.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            onSelectCustomer(null)
                            showCustomerPicker = false
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Text(tr(lang, "Remover cliente associado", "Clear linked customer"))
                    }
                }
                if (customers.isEmpty()) {
                    Text(
                        tr(lang, "Sem clientes registados no CRM ainda.", "No CRM customers registered yet."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    customers.forEach { cust ->
                        Surface(
                            onClick = {
                                onSelectCustomer(cust)
                                showCustomerPicker = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (cart.selectedCustomerId == cust.id) Navy900 else BorderSubtle),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cust.name, style = MaterialTheme.typography.titleSmall, color = Navy900)
                                    Text("${cust.phone} • ${cust.loyaltyPoints} pts", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill(cust.segment, if (cust.segment == "VIP") "amber" else "slate")
                            }
                        }
                    }
                }
                TextButton(
                    onClick = { showCustomerPicker = false },
                    modifier = Modifier.align(Alignment.End).height(48.dp),
                ) {
                    Text(tr(lang, "Fechar", "Close"))
                }
            }
        }
    }
}

@Composable
private fun CartTotalLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = Navy900)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductModifierDialog(
    product: Product,
    currencyCode: String,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (String, Double, List<String>, String) -> Unit,
) {
    var variantLabel by remember { mutableStateOf("") }
    var extraPriceText by remember { mutableStateOf("") }
    var modifiersText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    ResponsiveDialog(onDismissRequest = onDismiss, maxWidth = 520.dp) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(product.name, style = MaterialTheme.typography.headlineMedium)
            Text(
                "${tr(lang, "Preço base", "Base price")}: ${formatCurrency(product.price, currencyCode)}",
                fontFamily = JetBrainsMonoFamily,
                color = Gold500,
                fontWeight = FontWeight.SemiBold,
            )
            OutlinedTextField(
                value = variantLabel,
                onValueChange = { variantLabel = it },
                label = { Text(tr(lang, "Tamanho / Variante (opcional)", "Size / Variant (optional)")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = extraPriceText,
                onValueChange = { extraPriceText = it },
                label = { Text(tr(lang, "Acréscimo de preço ($currencyCode, opcional)", "Extra price ($currencyCode, optional)")) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = modifiersText,
                onValueChange = { modifiersText = it },
                label = { Text(tr(lang, "Extras / Modificadores (separados por vírgula)", "Extras / Modifiers (comma-separated)")) },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(tr(lang, "Notas para cozinha", "Kitchen notes")) },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) { Text(tr(lang, "Cancelar", "Cancel")) }
                Button(
                    onClick = {
                        val extraPrice = extraPriceText.replace(",", ".").toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                        val mods = modifiersText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                        onConfirm(variantLabel.trim(), extraPrice, mods, note.trim())
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Navy900),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) { Text(tr(lang, "Adicionar", "Add Item")) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PosCheckoutDialog(
    total: Double,
    currencyCode: String,
    lang: AppLanguage,
    isOnline: Boolean,
    market: AppMarket = AppMarket.fromCurrency(currencyCode),
    onDismiss: () -> Unit,
    onConfirm: (String, Double) -> Unit,
) {
    var selectedMethod by remember(market) { mutableStateOf(market.defaultPaymentMethod) }
    var tenderedText by remember { mutableStateOf(String.format(java.util.Locale.US, "%.0f", total)) }
    val methods = remember(market, lang) {
        market.paymentMethods.map { pm ->
            val icon = when (pm.code) {
                "CASH", "SPLIT" -> Icons.Rounded.Payments
                "MULTICAIXA", "MPESA", "EMOLA", "SNAPSCAN" -> Icons.Rounded.PhoneAndroid
                else -> Icons.Rounded.CreditCard
            }
            Triple(pm.code, pm.label(lang), icon)
        }
    }
    val tendered = tenderedText.replace(",", ".").toDoubleOrNull() ?: total
    val change = (tendered - total).coerceAtLeast(0.0)

    ResponsiveDialog(onDismissRequest = onDismiss, maxWidth = 520.dp) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(tr(lang, "Confirmar Pagamento", "Confirm Payment"), style = MaterialTheme.typography.headlineMedium)
            Text(
                formatCurrency(total, currencyCode),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                color = Navy900,
            )
            if (!isOnline && selectedMethod != "CASH") {
                StatusPill(
                    tr(lang, "Offline: pagamento cartão ficará PENDENTE", "Offline: card stays PENDING"),
                    "amber",
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                methods.forEach { (code, label, icon) ->
                    FilterChip(
                        selected = selectedMethod == code,
                        onClick = { selectedMethod = code },
                        label = { Text(label) },
                        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    )
                }
            }
            OutlinedTextField(
                value = tenderedText,
                onValueChange = { tenderedText = it },
                label = { Text(tr(lang, "Valor recebido ($currencyCode)", "Amount received ($currencyCode)")) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (selectedMethod == "CASH" && change > 0) {
                Text(
                    "${tr(lang, "Troco a devolver", "Change due")}: ${formatCurrency(change, currencyCode)}",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = Gold500,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) {
                    Text(tr(lang, "Cancelar", "Cancel"))
                }
                Button(
                    onClick = { onConfirm(selectedMethod, tendered) },
                    colors = ButtonDefaults.buttonColors(containerColor = Navy900),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("confirm_payment_button"),
                ) {
                    Text(tr(lang, "Confirmar", "Confirm"))
                }
            }
        }
    }
}
