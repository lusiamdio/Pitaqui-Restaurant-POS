package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.ShoppingCartCheckout
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.core.formatCurrency
import com.example.core.tr
import com.example.data.model.InventoryItem
import com.example.data.model.Product
import com.example.data.model.StockMovement
import com.example.ui.components.AsyncLocalDrawable
import com.example.ui.components.EmptyModuleState
import com.example.ui.components.ExecutiveCard
import com.example.ui.components.ResponsiveDialog
import com.example.ui.components.ResponsiveScreenBox
import com.example.ui.components.StatusPill
import com.example.ui.components.dishDrawableRes
import com.example.ui.components.horizontalPaddingFor
import com.example.ui.components.windowClassForWidth
import com.example.ui.theme.Amber700
import com.example.ui.theme.Crimson700
import com.example.ui.theme.Emerald700
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.Navy900

@Composable
fun MenuManagementScreen(
    products: List<Product>,
    currencyCode: String,
    lang: AppLanguage,
    onSaveProduct: (Product) -> Unit,
    onToggleAvailable: (Product) -> Unit,
    onToggleMarketplace: (Product) -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }

    ResponsiveScreenBox(modifier = Modifier.background(MaterialTheme.colorScheme.background)) { windowClass, _ ->
        val hPad = horizontalPaddingFor(windowClass)
        val isTablet = windowClass.isTablet

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = if (isTablet) 320.dp else 360.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = hPad,
                end = hPad,
                top = if (isTablet) 20.dp else 16.dp,
                bottom = 92.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(tr(lang, "Cardápio & Preços", "Menu & Pricing"), style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "${products.size} ${tr(lang, "artigos • sincronizados com POS & PITAQUI Marketplace", "items • synced with POS & PITAQUI Marketplace")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (products.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyModuleState(
                        icon = Icons.Rounded.RestaurantMenu,
                        title = tr(lang, "Cardápio vazio", "Empty menu"),
                        description = tr(lang, "Adicione pratos, preços, custos de receita e estações de preparação.", "Add dishes, prices, recipe costs, and prep stations."),
                        actionLabel = tr(lang, "Novo Produto", "New Product"),
                        onAction = { showAddDialog = true },
                    )
                }
            } else {
                items(products, key = { it.id }) { p ->
                    val marginPct = if (p.price > 0) ((p.price - p.costPrice) / p.price * 100).toInt() else 0
                    ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                AsyncLocalDrawable(
                                    resId = dishDrawableRes(p.imageKey),
                                    contentDescription = p.name,
                                    modifier = Modifier.size(68.dp).clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Crop,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${p.category} • ${p.station} • SKU ${p.sku}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            formatCurrency(p.price, currencyCode),
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = Navy900,
                                        )
                                        StatusPill("${tr(lang, "Margem", "Margin")} $marginPct%", if (marginPct >= 50) "emerald" else "amber")
                                    }
                                }
                            }
                            if (p.recipeSummary.isNotBlank()) {
                                Text(
                                    "${tr(lang, "Receita", "Recipe")}: ${p.recipeSummary}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Switch(checked = p.available, onCheckedChange = { onToggleAvailable(p) })
                                    Text(tr(lang, "Disponível", "Available"), style = MaterialTheme.typography.labelLarge)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(16.dp), tint = if (p.marketplacePublished) Emerald700 else MaterialTheme.colorScheme.onSurfaceVariant)
                                    Switch(checked = p.marketplacePublished, onCheckedChange = { onToggleMarketplace(p) })
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = Navy900,
            contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp).testTag("add_product_fab"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = tr(lang, "Novo Produto", "New Product"))
        }
    }

    if (showAddDialog) {
        AddProductDialog(
            lang = lang,
            onDismiss = { showAddDialog = false },
            onCreate = { prod ->
                onSaveProduct(prod)
                showAddDialog = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddProductDialog(
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onCreate: (Product) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }
    var station by remember { mutableStateOf("MAIN") }
    var imageKey by remember { mutableStateOf("moamba") }
    var recipe by remember { mutableStateOf("") }

    ResponsiveDialog(onDismissRequest = onDismiss, maxWidth = 520.dp) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(tr(lang, "Novo Produto", "New Product"), style = MaterialTheme.typography.headlineMedium)
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr(lang, "Nome", "Name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text(tr(lang, "Categoria", "Category")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text(tr(lang, "Preço Venda", "Price")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = cost, onValueChange = { cost = it }, label = { Text(tr(lang, "Custo", "Cost")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
            }
            Text(tr(lang, "Estação KDS", "KDS Station"), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("MAIN", "GRILL", "DRINKS", "BAKERY", "DESSERTS").forEach { st ->
                    FilterChip(selected = station == st, onClick = { station = st }, label = { Text(st) })
                }
            }
            Text(tr(lang, "Foto", "Photo"), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("moamba" to "Prato", "grill" to "Grelha", "drink" to "Bebida").forEach { (key, lbl) ->
                    FilterChip(selected = imageKey == key, onClick = { imageKey = key }, label = { Text(lbl) })
                }
            }
            OutlinedTextField(value = recipe, onValueChange = { recipe = it }, label = { Text(tr(lang, "Receita (ingredientes)", "Recipe ingredients")) }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) { Text(tr(lang, "Cancelar", "Cancel")) }
                Button(
                    onClick = {
                        if (name.isNotBlank() && category.isNotBlank()) {
                            onCreate(
                                Product(
                                    name = name.trim(),
                                    category = category.trim(),
                                    price = price.replace(",", ".").toDoubleOrNull() ?: 0.0,
                                    costPrice = cost.replace(",", ".").toDoubleOrNull() ?: 0.0,
                                    station = station,
                                    imageKey = imageKey,
                                    recipeSummary = recipe.trim(),
                                ),
                            )
                        }
                    },
                    enabled = name.isNotBlank() && category.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = Navy900),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) { Text(tr(lang, "Guardar", "Save")) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InventoryScreen(
    inventory: List<InventoryItem>,
    movements: List<StockMovement>,
    currencyCode: String,
    lang: AppLanguage,
    onAddItem: (String, String, String, Double, Double, Double, String) -> Unit,
    onAdjustStock: (InventoryItem, Double, String, String) -> Unit,
    onConvertLowStockToPO: (InventoryItem) -> Unit,
) {
    var showAdd by remember { mutableStateOf(false) }
    var adjustTarget by remember { mutableStateOf<InventoryItem?>(null) }
    val totalValuation = remember(inventory) { inventory.sumOf { it.currentQty * it.unitCost } }
    val lowCount = remember(inventory) { inventory.count { it.currentQty <= it.minQty } }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val windowClass = windowClassForWidth(maxWidth)
        val hPad = horizontalPaddingFor(windowClass)
        val useSplit = windowClass.isExpanded

        Row(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = if (windowClass.isTablet) 300.dp else 360.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = hPad, end = hPad, top = if (windowClass.isTablet) 20.dp else 16.dp, bottom = 92.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tr(lang, "Inventário & Receitas", "Inventory & Recipes"), style = MaterialTheme.typography.headlineMedium)
                                Text(
                                    "${tr(lang, "Valor em stock", "Stock valuation")}: ${formatCurrency(totalValuation, currencyCode)} • $lowCount ${tr(lang, "alertas baixos", "low alerts")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (lowCount > 0) Amber700 else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (lowCount > 0 && windowClass.isTablet) {
                                StatusPill("$lowCount ${tr(lang, "BAIXOS", "LOW")}", "crimson")
                            }
                        }
                    }

                    if (inventory.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            EmptyModuleState(
                                icon = Icons.Rounded.Inventory2,
                                title = tr(lang, "Sem ingredientes registados", "No ingredients tracked"),
                                description = tr(lang, "Registe ingredientes para controlar validade, desperdício e deduções automáticas.", "Track ingredients, expiry dates, wastage, and automatic recipe deductions."),
                                actionLabel = tr(lang, "Adicionar Ingrediente", "Add Ingredient"),
                                onAction = { showAdd = true },
                            )
                        }
                    } else {
                        items(inventory, key = { it.id }) { item ->
                            InventoryItemCard(
                                item = item,
                                currencyCode = currencyCode,
                                lang = lang,
                                onAdjust = { adjustTarget = item },
                                onDraftPO = { onConvertLowStockToPO(item) },
                            )
                        }
                    }

                    if (!useSplit && movements.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(tr(lang, "Movimentos Recentes", "Recent Stock Movements"), style = MaterialTheme.typography.titleLarge)
                        }
                        items(movements.take(10), key = { it.id }) { m ->
                            StockMovementCard(m)
                        }
                    }
                }

                FloatingActionButton(
                    onClick = { showAdd = true },
                    containerColor = Navy900,
                    contentColor = Color.White,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = tr(lang, "Adicionar Stock", "Add Stock"))
                }
            }

            // Right Supporting Pane: Live Stock Movements on Expanded Tablets
            if (useSplit) {
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.widthIn(min = 310.dp, max = 380.dp).fillMaxHeight(),
                ) {
                    Column(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                        Text(tr(lang, "Movimentos Recentes", "Recent Stock Movements"), style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${movements.size} ${tr(lang, "registos auditados", "audited entries")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (movements.isEmpty()) {
                                item {
                                    Text(
                                        tr(lang, "Sem movimentos registados ainda.", "No stock movements recorded yet."),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            } else {
                                items(movements.take(25), key = { it.id }) { m ->
                                    StockMovementCard(m)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    adjustTarget?.let { item ->
        var deltaText by remember { mutableStateOf("") }
        var reason by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("IN") }
        val deltaMag = deltaText.replace(",", ".").toDoubleOrNull() ?: 0.0
        ResponsiveDialog(onDismissRequest = { adjustTarget = null }, maxWidth = 480.dp) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(item.name, style = MaterialTheme.typography.headlineMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("IN", "OUT", "WASTAGE", "ADJUSTMENT").forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                    }
                }
                OutlinedTextField(value = deltaText, onValueChange = { deltaText = it }, label = { Text("${tr(lang, "Quantidade", "Quantity")} (${item.unit})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text(tr(lang, "Motivo", "Reason")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { adjustTarget = null }, modifier = Modifier.weight(1f).height(48.dp)) { Text(tr(lang, "Cancelar", "Cancel")) }
                    Button(
                        onClick = {
                            val signed = if (type == "IN") deltaMag else -kotlin.math.abs(deltaMag)
                            onAdjustStock(item, signed, type, reason.trim())
                            adjustTarget = null
                        },
                        enabled = deltaMag > 0.0,
                        colors = ButtonDefaults.buttonColors(containerColor = Navy900),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) { Text(tr(lang, "Aplicar", "Apply")) }
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var unit by remember { mutableStateOf("") }
        var qty by remember { mutableStateOf("") }
        var min by remember { mutableStateOf("") }
        var cost by remember { mutableStateOf("") }
        var supplier by remember { mutableStateOf("") }
        ResponsiveDialog(onDismissRequest = { showAdd = false }, maxWidth = 480.dp) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr(lang, "Novo Ingrediente", "New Ingredient"), style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr(lang, "Nome", "Name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Qtd") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = min, onValueChange = { min = it }, label = { Text("Mín") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Un") }, placeholder = { Text("kg / L / un") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = cost, onValueChange = { cost = it }, label = { Text(tr(lang, "Custo Unitário", "Unit Cost")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = supplier, onValueChange = { supplier = it }, label = { Text(tr(lang, "Fornecedor", "Supplier")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { showAdd = false }, modifier = Modifier.weight(1f).height(48.dp)) { Text(tr(lang, "Cancelar", "Cancel")) }
                    Button(
                        onClick = {
                            if (name.isNotBlank() && unit.isNotBlank()) {
                                onAddItem(
                                    name.trim(),
                                    "",
                                    unit.trim(),
                                    qty.replace(",", ".").toDoubleOrNull() ?: 0.0,
                                    min.replace(",", ".").toDoubleOrNull() ?: 0.0,
                                    cost.replace(",", ".").toDoubleOrNull() ?: 0.0,
                                    supplier.trim(),
                                )
                                showAdd = false
                            }
                        },
                        enabled = name.isNotBlank() && unit.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = Navy900),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) { Text(tr(lang, "Guardar", "Save")) }
                }
            }
        }
    }
}

@Composable
private fun InventoryItemCard(
    item: InventoryItem,
    currencyCode: String,
    lang: AppLanguage,
    onAdjust: () -> Unit,
    onDraftPO: () -> Unit,
) {
    val isLow = item.currentQty <= item.minQty
    val progress = (item.currentQty / item.maxQty.coerceAtLeast(item.minQty * 2).coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
    ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOfNotNull(
                            item.category.takeIf { it.isNotBlank() },
                            item.supplierName.takeIf { it.isNotBlank() },
                            "${tr(lang, "Validade", "Exp")}: ${item.expiryDate.ifBlank { "—" }}",
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                StatusPill(
                    label = if (isLow) tr(lang, "BAIXO", "LOW") else "OK",
                    tone = if (isLow) "crimson" else "emerald",
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "${item.currentQty} ${item.unit} / mín ${item.minQty} ${item.unit}",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (isLow) Crimson700 else Navy900,
                )
                Text(
                    formatCurrency(item.currentQty * item.unitCost, currencyCode),
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                color = if (isLow) Crimson700 else Emerald700,
                trackColor = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(8.dp)),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onAdjust, modifier = Modifier.weight(1f).height(48.dp)) {
                    Text(tr(lang, "Ajustar / Quebra", "Adjust / Waste"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (isLow) {
                    Button(
                        onClick = onDraftPO,
                        colors = ButtonDefaults.buttonColors(containerColor = Navy900),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Rounded.ShoppingCartCheckout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(tr(lang, "Gerar PO", "Draft PO"), maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun StockMovementCard(m: StockMovement) {
    ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(m.itemName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${m.movementType} • ${m.reason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                "${if (m.qtyDelta >= 0) "+" else ""}${m.qtyDelta}",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                color = if (m.qtyDelta >= 0) Emerald700 else Crimson700,
            )
        }
    }
}
