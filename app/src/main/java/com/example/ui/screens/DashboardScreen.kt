package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.TableRestaurant
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.StaffRole
import com.example.core.formatCurrency
import com.example.core.tr
import com.example.data.model.Branch
import com.example.data.model.DiningTable
import com.example.data.model.InventoryItem
import com.example.data.model.OrderRecord
import com.example.data.model.RestaurantProfile
import com.example.ui.components.AsyncLocalDrawable
import com.example.ui.components.ExecutiveCard
import com.example.ui.components.HorizontalBarDistributionChart
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.ResponsiveScreenBox
import com.example.ui.components.SparklineTrendChart
import com.example.ui.components.StatusPill
import com.example.ui.components.horizontalPaddingFor
import com.example.ui.theme.Amber100
import com.example.ui.theme.Amber700
import com.example.ui.theme.Crimson700
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Gold400
import com.example.ui.theme.Gold500
import com.example.ui.theme.Indigo700
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.viewmodel.FinancialSummary

@Composable
fun DashboardScreen(
    profile: RestaurantProfile?,
    branches: List<Branch>,
    orders: List<OrderRecord>,
    tables: List<DiningTable>,
    inventory: List<InventoryItem>,
    financials: FinancialSummary,
    lang: AppLanguage,
    activeRole: StaffRole,
    isSeeding: Boolean,
    onSeedDemo: () -> Unit,
    onNavigatePos: () -> Unit,
    onNavigateKds: () -> Unit,
    onNavigateFloor: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenFinance: () -> Unit,
) {
    val currency = profile?.currency ?: "AOA"
    val lowStock = remember(inventory) { inventory.filter { it.currentQty <= it.minQty } }
    val activeOrders = remember(orders) { orders.count { it.status in listOf("NEW", "ACCEPTED", "PREPARING", "READY") } }
    val occupiedTables = remember(tables) { tables.count { it.status != "AVAILABLE" } }
    val paymentBreakdown = remember(orders) {
        orders.filter { it.paymentStatus != "REFUNDED" }
            .groupBy { it.paymentMethod }
            .map { (method, list) -> method to list.sumOf { it.total } }
            .sortedByDescending { it.second }
    }
    val trendPoints = remember(orders) {
        if (orders.size >= 2) orders.take(10).reversed().map { it.total.toFloat() }
        else listOf(12f, 19f, 15f, 28f, 24f, 35f)
    }

    ResponsiveScreenBox(modifier = Modifier.background(MaterialTheme.colorScheme.background)) { windowClass, _ ->
        val hPad = horizontalPaddingFor(windowClass)
        val isExpanded = windowClass.isExpanded
        val isTablet = windowClass.isTablet

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = hPad, vertical = if (isTablet) 20.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (isTablet) 18.dp else 14.dp),
        ) {
            // Executive Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isExpanded) 180.dp else 152.dp)
                        .clip(RoundedCornerShape(20.dp)),
                ) {
                    AsyncLocalDrawable(
                        resId = R.drawable.img_hero_restaurant,
                        contentDescription = "Restaurant Banner",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Navy950.copy(alpha = 0.94f),
                                        Navy900.copy(alpha = 0.72f),
                                        Navy950.copy(alpha = 0.30f),
                                    ),
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (isTablet) 24.dp else 18.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatusPill(
                                label = profile?.plan ?: "ENTERPRISE",
                                tone = "amber",
                            )
                            Text(
                                text = "${activeRole.label(lang)} • ${profile?.timezone ?: "Africa/Luanda"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Gold400,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile?.businessName ?: "Pitaqui Bistro",
                                    style = if (isExpanded) MaterialTheme.typography.displayMedium else MaterialTheme.typography.headlineLarge,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${branches.size} ${tr(lang, "filiais ativas", "active branches")} • ${tr(lang, "NIF", "Tax ID")}: ${profile?.nif?.ifBlank { "—" } ?: "—"} • $currency",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFCBD5E1),
                                )
                            }
                            if (isExpanded) {
                                Spacer(modifier = Modifier.width(16.dp))
                                Button(
                                    onClick = onNavigatePos,
                                    colors = ButtonDefaults.buttonColors(containerColor = Gold500, contentColor = Navy950),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.PointOfSale, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(tr(lang, "Abrir Terminal POS", "Launch POS"), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Starter Seed Prompt when workspace is fresh
            if (orders.isEmpty() && tables.isEmpty()) {
                item {
                    ExecutiveCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("seed_demo_card"),
                    ) {
                        if (isTablet) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Amber100),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.RocketLaunch, contentDescription = null, tint = Amber700)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        tr(lang, "Configuração rápida Angola", "Quick Angola Setup"),
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        tr(
                                            lang,
                                            "Carregue o menu angolano, mesas, stock, fornecedores e pedidos reais na sua base Firestore.",
                                            "Load an Angolan menu, floor plan, inventory, suppliers, and live orders into Firestore.",
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Button(
                                    onClick = onSeedDemo,
                                    enabled = !isSeeding,
                                    colors = ButtonDefaults.buttonColors(containerColor = Navy900),
                                    modifier = Modifier.height(48.dp).testTag("seed_demo_button"),
                                ) {
                                    if (isSeeding) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Text(tr(lang, "Carregar Restaurante Exemplo", "Load Sample Restaurant"))
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Amber100),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.RocketLaunch, contentDescription = null, tint = Amber700)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        tr(lang, "Configuração rápida Angola", "Quick Angola Setup"),
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        tr(
                                            lang,
                                            "Carregue o menu angolano, mesas, stock, fornecedores e pedidos reais na sua base Firestore.",
                                            "Load an Angolan menu, floor plan, inventory, suppliers, and live orders into Firestore.",
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = onSeedDemo,
                                        enabled = !isSeeding,
                                        colors = ButtonDefaults.buttonColors(containerColor = Navy900),
                                        modifier = Modifier.testTag("seed_demo_button"),
                                    ) {
                                        if (isSeeding) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                color = Color.White,
                                                strokeWidth = 2.dp,
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                        }
                                        Text(tr(lang, "Carregar Restaurante Exemplo", "Load Sample Restaurant"))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Action Row
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item { QuickActionChip(Icons.Rounded.PointOfSale, tr(lang, "Novo POS", "New POS"), Gold500, onNavigatePos, "quick_pos") }
                    item { QuickActionChip(Icons.Rounded.TableRestaurant, tr(lang, "Mesas", "Tables"), Indigo700, onNavigateFloor, "quick_floor") }
                    item { QuickActionChip(Icons.Rounded.Kitchen, "KDS ($activeOrders)", Amber700, onNavigateKds, "quick_kds") }
                    item { QuickActionChip(Icons.Rounded.AutoAwesome, tr(lang, "Assistente IA", "AI Insights"), Navy900, onOpenAi, "quick_ai") }
                    item { QuickActionChip(Icons.Rounded.Analytics, tr(lang, "Finanças", "Finance"), Emerald700, onOpenFinance, "quick_finance") }
                }
            }

            // KPIs: 4-up row on expanded tablet, 2x2 grid on phone / medium tablet
            if (isExpanded) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        KpiMetricCard(
                            title = tr(lang, "Vendas Líquidas", "Net Sales"),
                            value = formatCurrency(financials.netSales, currency),
                            subtitle = "${tr(lang, "Bruto", "Gross")}: ${formatCurrency(financials.grossSales, currency)}",
                            icon = Icons.Rounded.AccountBalanceWallet,
                            accentColor = Navy900,
                            modifier = Modifier.weight(1f),
                        )
                        KpiMetricCard(
                            title = tr(lang, "Lucro Bruto", "Gross Profit"),
                            value = formatCurrency(financials.grossProfit, currency),
                            subtitle = "${tr(lang, "CMV", "COGS")}: ${formatCurrency(financials.cogs, currency)}",
                            icon = Icons.Rounded.TrendingUp,
                            accentColor = Emerald700,
                            modifier = Modifier.weight(1f),
                        )
                        KpiMetricCard(
                            title = tr(lang, "Pedidos & Ticket", "Orders & AOV"),
                            value = "${financials.orderCount}",
                            subtitle = "${tr(lang, "Médio", "Avg")}: ${formatCurrency(financials.averageOrderValue, currency)}",
                            icon = Icons.Rounded.ReceiptLong,
                            accentColor = Indigo700,
                            modifier = Modifier.weight(1f),
                        )
                        KpiMetricCard(
                            title = tr(lang, "Salão & Cozinha", "Floor & KDS"),
                            value = "$occupiedTables/${tables.size}",
                            subtitle = "$activeOrders ${tr(lang, "em preparação", "active tickets")}",
                            icon = Icons.Rounded.TableRestaurant,
                            accentColor = Gold500,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        KpiMetricCard(
                            title = tr(lang, "Vendas Líquidas", "Net Sales"),
                            value = formatCurrency(financials.netSales, currency),
                            subtitle = "${tr(lang, "Bruto", "Gross")}: ${formatCurrency(financials.grossSales, currency)}",
                            icon = Icons.Rounded.AccountBalanceWallet,
                            accentColor = Navy900,
                            modifier = Modifier.weight(1f),
                        )
                        KpiMetricCard(
                            title = tr(lang, "Lucro Bruto", "Gross Profit"),
                            value = formatCurrency(financials.grossProfit, currency),
                            subtitle = "${tr(lang, "CMV", "COGS")}: ${formatCurrency(financials.cogs, currency)}",
                            icon = Icons.Rounded.TrendingUp,
                            accentColor = Emerald700,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        KpiMetricCard(
                            title = tr(lang, "Pedidos & Ticket", "Orders & AOV"),
                            value = "${financials.orderCount}",
                            subtitle = "${tr(lang, "Médio", "Avg")}: ${formatCurrency(financials.averageOrderValue, currency)}",
                            icon = Icons.Rounded.ReceiptLong,
                            accentColor = Indigo700,
                            modifier = Modifier.weight(1f),
                        )
                        KpiMetricCard(
                            title = tr(lang, "Salão & Cozinha", "Floor & KDS"),
                            value = "$occupiedTables/${tables.size}",
                            subtitle = "$activeOrders ${tr(lang, "em preparação", "active tickets")}",
                            icon = Icons.Rounded.TableRestaurant,
                            accentColor = Gold500,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Low Stock Alert Banner
            if (lowStock.isNotEmpty()) {
                item {
                    Surface(
                        onClick = onOpenInventory,
                        shape = RoundedCornerShape(14.dp),
                        color = Amber100,
                        border = BorderStroke(1.dp, Gold500.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("low_stock_alert_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = Amber700)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${lowStock.size} ${tr(lang, "ingredientes abaixo do stock mínimo", "ingredients below minimum stock")}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Amber700,
                                )
                                Text(
                                    lowStock.joinToString(" • ") { "${it.name} (${it.currentQty} ${it.unit})" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Navy900,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = Amber700, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Canonical 2-pane Analytics & Feed on Tablet Expanded
            if (isExpanded) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier.weight(0.58f),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            SalesTrendCard(orders, trendPoints, financials, lang)
                            if (paymentBreakdown.isNotEmpty()) {
                                PaymentBreakdownCard(paymentBreakdown, currency, lang)
                            }
                        }
                        Box(modifier = Modifier.weight(0.42f)) {
                            RecentOrdersCard(orders, currency, lang, onNavigateKds, maxCount = 8)
                        }
                    }
                }
            } else if (isTablet && paymentBreakdown.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(modifier = Modifier.weight(1.15f)) {
                            SalesTrendCard(orders, trendPoints, financials, lang)
                        }
                        Box(modifier = Modifier.weight(0.85f)) {
                            PaymentBreakdownCard(paymentBreakdown, currency, lang)
                        }
                    }
                }
                item {
                    RecentOrdersCard(orders, currency, lang, onNavigateKds, maxCount = 6)
                }
            } else {
                item { SalesTrendCard(orders, trendPoints, financials, lang) }
                if (paymentBreakdown.isNotEmpty()) {
                    item { PaymentBreakdownCard(paymentBreakdown, currency, lang) }
                }
                item { RecentOrdersCard(orders, currency, lang, onNavigateKds, maxCount = 6) }
            }
        }
    }
}

@Composable
private fun SalesTrendCard(
    orders: List<OrderRecord>,
    trendPoints: List<Float>,
    financials: FinancialSummary,
    lang: AppLanguage,
) {
    ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        tr(lang, "Tendência de Vendas", "Sales Trend"),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        if (orders.isEmpty()) tr(lang, "Aguardando pedidos", "Waiting for orders")
                        else tr(lang, "Últimas ${orders.take(10).size} transações registadas", "Last ${orders.take(10).size} recorded transactions"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                StatusPill(
                    label = if (financials.netProfit >= 0) tr(lang, "Lucro +", "Profit +") else tr(lang, "Atenção", "Review"),
                    tone = if (financials.netProfit >= 0) "emerald" else "crimson",
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            SparklineTrendChart(
                values = trendPoints,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
            )
        }
    }
}

@Composable
private fun PaymentBreakdownCard(
    paymentBreakdown: List<Pair<String, Double>>,
    currency: String,
    lang: AppLanguage,
) {
    ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                tr(lang, "Vendas por Método de Pagamento", "Sales by Payment Method"),
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalBarDistributionChart(
                items = paymentBreakdown,
                currencyCode = currency,
            )
        }
    }
}

@Composable
private fun RecentOrdersCard(
    orders: List<OrderRecord>,
    currency: String,
    lang: AppLanguage,
    onNavigateKds: () -> Unit,
    maxCount: Int,
) {
    ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    tr(lang, "Pedidos Recentes", "Recent Orders"),
                    style = MaterialTheme.typography.titleLarge,
                )
                TextButton(onClick = onNavigateKds) {
                    Text(tr(lang, "Abrir KDS", "Open KDS"))
                }
            }
            if (orders.isEmpty()) {
                Text(
                    tr(lang, "Nenhum pedido registado ainda.", "No orders recorded yet."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                orders.take(maxCount).forEachIndexed { idx, order ->
                    if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                order.orderNumber.takeLast(2),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Navy900,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(order.orderNumber, style = MaterialTheme.typography.titleSmall)
                                StatusPill(order.status, order.status)
                            }
                            Text(
                                "${order.orderType} • ${order.itemsSummary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            formatCurrency(order.total, currency),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (order.paymentStatus == "REFUNDED") Crimson700 else Navy900,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionChip(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    tag: String,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
