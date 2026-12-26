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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AppLanguage
import com.example.core.DEFAULT_DELIVERY_FEE
import com.example.core.DEFAULT_SERVICE_CHARGE_RATE
import com.example.core.DEFAULT_TAX_RATE
import com.example.core.formatCurrency
import com.example.core.formatRateLabel
import com.example.core.tr
import com.example.data.model.AuditLog
import com.example.data.model.Branch
import com.example.data.model.Expense
import com.example.data.model.OrderRecord
import com.example.data.model.RestaurantProfile
import com.example.ui.components.ExecutiveCard
import com.example.ui.components.HorizontalBarDistributionChart
import com.example.ui.components.ResponsiveDialog
import com.example.ui.components.ResponsiveScreenBox
import com.example.ui.components.StatusPill
import com.example.ui.components.horizontalPaddingFor
import com.example.ui.components.windowClassForWidth
import com.example.ui.theme.Crimson700
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Gold500
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.Navy900
import com.example.ui.viewmodel.FinancialSummary

@Composable
fun FinanceReportsScreen(
    financials: FinancialSummary,
    orders: List<OrderRecord>,
    expenses: List<Expense>,
    currencyCode: String,
    taxRate: Double,
    lang: AppLanguage,
    taxLabel: String = com.example.core.AppMarket.fromCurrency(currencyCode).taxLabel,
    onAddExpense: (String, String, Double) -> Unit,
) {
    var showAddExp by remember { mutableStateOf(false) }
    val paymentMap = remember(orders) {
        orders.filter { it.paymentStatus != "REFUNDED" }
            .groupBy { it.paymentMethod }
            .map { (k, v) -> k to v.sumOf { it.total } }
            .sortedByDescending { it.second }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val windowClass = windowClassForWidth(maxWidth)
        val hPad = horizontalPaddingFor(windowClass)
        val useSplit = windowClass.isExpanded

        if (useSplit) {
            Row(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier.weight(0.54f).fillMaxHeight(),
                    contentPadding = PaddingValues(start = hPad, end = 16.dp, top = 20.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item {
                        Text(tr(lang, "Finanças & BI", "Financial Management & BI"), style = MaterialTheme.typography.headlineMedium)
                        Text(tr(lang, "Distinção real entre vendas brutas, líquidas, CMV, despesas e lucro", "True breakdown of gross/net sales, COGS, expenses, and profit"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    item { PnlStatementCard(financials, currencyCode, taxRate, taxLabel, lang) }
                    if (paymentMap.isNotEmpty()) {
                        item {
                            ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Text(tr(lang, "Distribuição por Pagamento", "Payment Method Breakdown"), style = MaterialTheme.typography.titleLarge)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    HorizontalBarDistributionChart(
                                        paymentMap.map { (code, value) -> com.example.core.formatPaymentMethodLabel(code, lang) to value },
                                        currencyCode,
                                    )
                                }
                            }
                        }
                    }
                }
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                LazyColumn(
                    modifier = Modifier.weight(0.46f).fillMaxHeight(),
                    contentPadding = PaddingValues(start = 16.dp, end = hPad, top = 20.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(tr(lang, "Despesas Registadas", "Recorded Expenses"), style = MaterialTheme.typography.headlineMedium)
                            StatusPill("${expenses.size}", "slate")
                        }
                    }
                    if (expenses.isEmpty()) {
                        item {
                            Text(
                                tr(lang, "Sem despesas registadas ainda.", "No expenses recorded yet."),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        items(expenses, key = { it.id }) { e ->
                            ExpenseRowCard(e, currencyCode)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = hPad, end = hPad, top = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text(tr(lang, "Finanças & BI", "Financial Management & BI"), style = MaterialTheme.typography.headlineMedium)
                    Text(tr(lang, "Distinção real entre vendas brutas, líquidas, CMV, despesas e lucro", "True breakdown of gross/net sales, COGS, expenses, and profit"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                item { PnlStatementCard(financials, currencyCode, taxRate, taxLabel, lang) }
                if (paymentMap.isNotEmpty()) {
                    item {
                        ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(tr(lang, "Distribuição por Pagamento", "Payment Method Breakdown"), style = MaterialTheme.typography.titleLarge)
                                Spacer(modifier = Modifier.height(10.dp))
                                HorizontalBarDistributionChart(
                                    paymentMap.map { (code, value) -> com.example.core.formatPaymentMethodLabel(code, lang) to value },
                                    currencyCode,
                                )
                            }
                        }
                    }
                }
                item { Text(tr(lang, "Despesas Registadas", "Recorded Expenses"), style = MaterialTheme.typography.titleLarge) }
                if (expenses.isEmpty()) {
                    item {
                        Text(
                            tr(lang, "Sem despesas registadas ainda.", "No expenses recorded yet."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(expenses, key = { it.id }) { e ->
                        ExpenseRowCard(e, currencyCode)
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddExp = true },
            containerColor = Navy900,
            contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add Expense")
        }
    }

    if (showAddExp) {
        var title by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        ResponsiveDialog(onDismissRequest = { showAddExp = false }, maxWidth = 460.dp) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr(lang, "Nova Despesa", "New Expense"), style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(tr(lang, "Descrição", "Title")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text(tr(lang, "Categoria", "Category")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text(tr(lang, "Valor ($currencyCode)", "Amount ($currencyCode)")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { showAddExp = false }, modifier = Modifier.weight(1f).height(48.dp)) { Text(tr(lang, "Cancelar", "Cancel")) }
                    Button(
                        onClick = {
                            val amt = amount.replace(",", ".").toDoubleOrNull() ?: 0.0
                            if (title.isNotBlank() && cat.isNotBlank() && amt > 0.0) {
                                onAddExpense(title.trim(), cat.trim(), amt)
                                showAddExp = false
                            }
                        },
                        enabled = title.isNotBlank() && cat.isNotBlank() && (amount.replace(",", ".").toDoubleOrNull() ?: 0.0) > 0.0,
                        colors = ButtonDefaults.buttonColors(containerColor = Navy900),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) { Text(tr(lang, "Registar", "Save")) }
                }
            }
        }
    }
}

@Composable
private fun PnlStatementCard(financials: FinancialSummary, currencyCode: String, taxRate: Double, taxLabel: String, lang: AppLanguage) {
    ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FinanceRow(tr(lang, "Vendas Brutas", "Gross Sales"), formatCurrency(financials.grossSales, currencyCode), Navy900)
            FinanceRow(tr(lang, "Descontos Concedidos", "Discounts"), "-${formatCurrency(financials.discounts, currencyCode)}", Crimson700)
            FinanceRow(tr(lang, "Reembolsos", "Refunds"), "-${formatCurrency(financials.refunds, currencyCode)}", Crimson700)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            FinanceRow(tr(lang, "Vendas Líquidas", "Net Sales"), formatCurrency(financials.netSales, currencyCode), Navy900, bold = true)
            FinanceRow(
                "$taxLabel ${tr(lang, "Recolhido", "Collected")} (${formatRateLabel(taxRate)})",
                formatCurrency(financials.taxCollected, currencyCode),
                MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FinanceRow(tr(lang, "Custo Mercadorias (COGS)", "Cost of Goods Sold"), "-${formatCurrency(financials.cogs, currencyCode)}", Crimson700)
            FinanceRow(tr(lang, "Lucro Bruto", "Gross Profit"), formatCurrency(financials.grossProfit, currencyCode), Emerald700, bold = true)
            FinanceRow(tr(lang, "Despesas Operacionais", "Operating Expenses"), "-${formatCurrency(financials.expenses, currencyCode)}", Crimson700)
            HorizontalDivider(color = Navy900)
            FinanceRow(
                tr(lang, "Resultado Líquido", "Net Profit"),
                formatCurrency(financials.netProfit, currencyCode),
                if (financials.netProfit >= 0) Emerald700 else Crimson700,
                bold = true,
            )
        }
    }
}

@Composable
private fun ExpenseRowCard(e: Expense, currencyCode: String) {
    ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(e.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${e.category} • ${e.recordedBy}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(formatCurrency(e.amount, currencyCode), fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, color = Crimson700)
        }
    }
}

@Composable
private fun FinanceRow(label: String, value: String, color: Color, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
        Text(value, fontFamily = JetBrainsMonoFamily, fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold, color = color, fontSize = if (bold) 15.sp else 13.sp)
    }
}

@Composable
fun BranchesMarketplaceScreen(
    profile: RestaurantProfile?,
    branches: List<Branch>,
    orders: List<OrderRecord>,
    lang: AppLanguage,
    onToggleMarketplace: (Boolean) -> Unit,
    onAddBranch: (String, String, String, String) -> Unit,
) {
    var showAddBranch by remember { mutableStateOf(false) }
    val mktOrders = remember(orders) { orders.count { it.orderType == "MARKETPLACE" } }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val windowClass = windowClassForWidth(maxWidth)
        val hPad = horizontalPaddingFor(windowClass)
        val useSplit = windowClass.isExpanded

        if (useSplit) {
            Row(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(start = hPad, end = 16.dp, top = 20.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(tr(lang, "Multi-Filiais & Marketplace", "Branches & Marketplace"), style = MaterialTheme.typography.headlineMedium)
                    MarketplaceControlCard(profile, mktOrders, lang, onToggleMarketplace)
                }
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                LazyColumn(
                    modifier = Modifier.weight(0.58f).fillMaxHeight(),
                    contentPadding = PaddingValues(start = 16.dp, end = hPad, top = 20.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item { Text(tr(lang, "Filiais Configuradas", "Configured Branches"), style = MaterialTheme.typography.headlineMedium) }
                    if (branches.isEmpty()) {
                        item {
                            Text(
                                tr(lang, "Nenhuma filial configurada. Toque em + para adicionar a primeira.", "No branches configured yet. Tap + to add your first branch."),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        items(branches, key = { it.id }) { b -> BranchCard(b, lang) }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = hPad, end = hPad, top = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { Text(tr(lang, "Multi-Filiais & Marketplace", "Branches & Marketplace"), style = MaterialTheme.typography.headlineMedium) }
                item { MarketplaceControlCard(profile, mktOrders, lang, onToggleMarketplace) }
                item { Text(tr(lang, "Filiais Configuradas", "Configured Branches"), style = MaterialTheme.typography.titleLarge) }
                if (branches.isEmpty()) {
                    item {
                        Text(
                            tr(lang, "Nenhuma filial configurada. Toque em + para adicionar a primeira.", "No branches configured yet. Tap + to add your first branch."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(branches, key = { it.id }) { b -> BranchCard(b, lang) }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddBranch = true },
            containerColor = Navy900,
            contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add Branch")
        }
    }

    if (showAddBranch) {
        var name by remember { mutableStateOf("") }
        var addr by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var hours by remember { mutableStateOf("") }
        ResponsiveDialog(onDismissRequest = { showAddBranch = false }, maxWidth = 480.dp) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr(lang, "Nova Filial", "New Branch"), style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr(lang, "Nome", "Name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = addr, onValueChange = { addr = it }, label = { Text(tr(lang, "Morada", "Address")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(tr(lang, "Telefone", "Phone")) }, placeholder = { Text("+244 ...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text(tr(lang, "Horário", "Hours")) }, placeholder = { Text("09:00 - 22:00") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { showAddBranch = false }, modifier = Modifier.weight(1f).height(48.dp)) { Text(tr(lang, "Cancelar", "Cancel")) }
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                onAddBranch(name.trim(), addr.trim(), phone.trim(), hours.trim())
                                showAddBranch = false
                            }
                        },
                        enabled = name.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = Navy900),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) { Text(tr(lang, "Criar", "Create")) }
                }
            }
        }
    }
}

@Composable
private fun MarketplaceControlCard(
    profile: RestaurantProfile?,
    mktOrders: Int,
    lang: AppLanguage,
    onToggleMarketplace: (Boolean) -> Unit,
) {
    ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Storefront, contentDescription = null, tint = Gold500)
                    Column {
                        Text("PITAQUI Marketplace", style = MaterialTheme.typography.titleLarge)
                        Text("$mktOrders ${tr(lang, "pedidos online recebidos", "online orders received")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Switch(checked = profile?.marketplaceEnabled ?: true, onCheckedChange = onToggleMarketplace)
            }
            Text(
                tr(
                    lang,
                    "Pedidos externos serão recebidos automaticamente quando a integração webhook do marketplace estiver configurada.",
                    "External orders will appear here automatically once your marketplace webhook integration is connected.",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BranchCard(b: Branch, lang: AppLanguage) {
    ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.Business, contentDescription = null, tint = Navy900)
                Column {
                    Text(b.name, style = MaterialTheme.typography.titleMedium)
                    if (b.address.isNotBlank()) {
                        Text(b.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val branchMeta = listOfNotNull(
                        b.openingHours.takeIf { it.isNotBlank() },
                        "${com.example.core.tr(lang, "Imp.", "Tax")} ${formatRateLabel(b.taxRate)}",
                    ).joinToString(" • ")
                    Text(branchMeta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            StatusPill(b.status, b.status)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminSubscriptionsAuditScreen(
    profile: RestaurantProfile?,
    auditLogs: List<AuditLog>,
    lang: AppLanguage,
    onChangePlan: (String) -> Unit,
    onChangeCurrency: (String) -> Unit,
    onChangeMarket: (com.example.core.AppMarket) -> Unit = {},
    onSaveBusinessSettings: (String, String, Double, Double, Double, String) -> Unit,
) {
    val activeMarket = com.example.core.AppMarket.resolve(profile?.countryCode, profile?.currency, profile?.timezone)
    ResponsiveScreenBox(modifier = Modifier.background(MaterialTheme.colorScheme.background)) { windowClass, _ ->
        val hPad = horizontalPaddingFor(windowClass)
        val isExpanded = windowClass.isExpanded
        val currentPlan = profile?.plan ?: "ENTERPRISE"
        val plans = listOf(
            Triple("STARTER", tr(lang, "POS básico • 1 filial • Relatórios essenciais", "Basic POS • 1 branch • Core reports"), "emerald"),
            Triple("PROFESSIONAL", tr(lang, "POS completo • KDS • Inventário • CRM", "Complete POS • KDS • Inventory • CRM"), "indigo"),
            Triple("ENTERPRISE", tr(lang, "Multi-filiais • BI & IA • API • Permissões RBAC", "Multi-branch • BI & AI • API • RBAC"), "amber"),
        )

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = if (isExpanded) 340.dp else 400.dp),
            contentPadding = PaddingValues(horizontal = hPad, vertical = if (windowClass.isTablet) 20.dp else 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = Gold500)
                    Text(tr(lang, "Super Admin, Subscrições & Auditoria", "Super Admin, Plans & Audit"), style = MaterialTheme.typography.headlineMedium)
                }
            }

            // Editable Business, Tax & Promo Settings
            item(span = { GridItemSpan(maxLineSpan) }) {
                BusinessSettingsCard(
                    profile = profile,
                    lang = lang,
                    isExpanded = isExpanded,
                    onSave = onSaveBusinessSettings,
                )
            }

            // Operating Market Preset (Angola, South Africa, Mozambique)
            item(span = { GridItemSpan(maxLineSpan) }) {
                ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(tr(lang, "Mercado / País de Operação", "Operating Market / Country"), style = MaterialTheme.typography.titleMedium)
                        Text(
                            tr(
                                lang,
                                "Atualiza moeda, idioma padrão, fuso horário, imposto e métodos de pagamento.",
                                "Updates currency, default language, timezone, tax preset, and payment methods.",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            com.example.core.AppMarket.entries.forEach { mkt ->
                                FilterChip(
                                    selected = activeMarket == mkt,
                                    onClick = { onChangeMarket(mkt) },
                                    label = { Text("${mkt.displayName(lang)} • ${mkt.defaultCurrency}") },
                                    modifier = Modifier.testTag("admin_market_${mkt.code.lowercase()}"),
                                )
                            }
                        }
                        Text(
                            "${activeMarket.taxLabel} ${formatRateLabel(activeMarket.defaultTaxRate)} • ${activeMarket.taxIdLabel(lang)} (${activeMarket.taxAuthority}) • ${activeMarket.defaultTimezone}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Configurable Currency
            item(span = { GridItemSpan(maxLineSpan) }) {
                ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(tr(lang, "Moeda Ativa da Plataforma", "Active Currency"), style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            com.example.core.SUPPORTED_CURRENCIES.forEach { curr ->
                                FilterChip(
                                    selected = (profile?.currency ?: "AOA") == curr,
                                    onClick = { onChangeCurrency(curr) },
                                    label = { Text(curr) },
                                )
                            }
                        }
                    }
                }
            }

            // SaaS Packages (3-column pricing strip on tablet!)
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(tr(lang, "Pacotes SaaS Configuráveis", "Configurable SaaS Plans"), style = MaterialTheme.typography.titleLarge)
            }
            if (isExpanded) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        plans.forEach { (code, desc, tone) ->
                            PlanCard(
                                code = code,
                                desc = desc,
                                tone = tone,
                                isActive = currentPlan == code,
                                lang = lang,
                                onSelect = { onChangePlan(code) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            } else {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        plans.forEach { (code, desc, tone) ->
                            PlanCard(
                                code = code,
                                desc = desc,
                                tone = tone,
                                isActive = currentPlan == code,
                                lang = lang,
                                onSelect = { onChangePlan(code) },
                            )
                        }
                    }
                }
            }

            // Audit Trail
            item(span = { GridItemSpan(maxLineSpan) }) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = Navy900, modifier = Modifier.size(18.dp))
                    Text(tr(lang, "Registo Imutável de Auditoria", "Immutable Audit Trail"), style = MaterialTheme.typography.titleLarge)
                }
            }
            if (auditLogs.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        tr(lang, "Sem registos de auditoria ainda.", "No audit log entries yet."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(auditLogs.take(24), key = { it.id }) { log ->
                    ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(log.action, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Navy900, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                StatusPill(log.entity, "slate")
                            }
                            Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${log.actorName} (${log.role})", style = MaterialTheme.typography.labelMedium, color = Gold500)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanCard(
    code: String,
    desc: String,
    tone: String,
    isActive: Boolean,
    lang: AppLanguage,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ExecutiveCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                StatusPill(code, tone)
                if (isActive) StatusPill(tr(lang, "Ativo", "Active"), "emerald")
            }
            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (!isActive) {
                OutlinedButton(onClick = onSelect, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text(tr(lang, "Selecionar", "Select"))
                }
            }
        }
    }
}

@Composable
private fun BusinessSettingsCard(
    profile: RestaurantProfile?,
    lang: AppLanguage,
    isExpanded: Boolean,
    onSave: (String, String, Double, Double, Double, String) -> Unit,
) {
    val activeMarket = com.example.core.AppMarket.resolve(profile?.countryCode, profile?.currency, profile?.timezone)
    var businessName by remember(profile?.businessName) { mutableStateOf(profile?.businessName.orEmpty()) }
    var nif by remember(profile?.nif) { mutableStateOf(profile?.nif ?: "") }
    var taxRateText by remember(profile?.taxRate) {
        mutableStateOf((profile?.taxRate ?: DEFAULT_TAX_RATE).toString())
    }
    var serviceText by remember(profile?.serviceChargeRate) {
        mutableStateOf((profile?.serviceChargeRate ?: DEFAULT_SERVICE_CHARGE_RATE).toString())
    }
    var deliveryText by remember(profile?.deliveryFee) {
        mutableStateOf((profile?.deliveryFee ?: DEFAULT_DELIVERY_FEE).toInt().toString())
    }
    var promoCodes by remember(profile?.promoCodes) {
        mutableStateOf(profile?.promoCodes.orEmpty())
    }

    ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                tr(lang, "Dados Fiscais, Taxas & Cupões", "Business, Tax & Promo Settings"),
                style = MaterialTheme.typography.titleMedium,
            )
            if (isExpanded) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = businessName,
                        onValueChange = { businessName = it },
                        label = { Text(tr(lang, "Nome do Restaurante", "Restaurant Name")) },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f),
                    )
                    OutlinedTextField(
                        value = nif,
                        onValueChange = { nif = it },
                        label = { Text(activeMarket.taxIdLabel(lang)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = taxRateText,
                        onValueChange = { taxRateText = it },
                        label = { Text("${activeMarket.taxLabel} (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = serviceText,
                        onValueChange = { serviceText = it },
                        label = { Text(tr(lang, "Taxa Serviço (%)", "Service (%)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = deliveryText,
                        onValueChange = { deliveryText = it },
                        label = { Text(tr(lang, "Entrega (${profile?.currency ?: "AOA"})", "Delivery (${profile?.currency ?: "AOA"})")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                OutlinedTextField(
                    value = businessName,
                    onValueChange = { businessName = it },
                    label = { Text(tr(lang, "Nome do Restaurante", "Restaurant Name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = nif,
                    onValueChange = { nif = it },
                    label = { Text(activeMarket.taxIdLabel(lang)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = taxRateText,
                        onValueChange = { taxRateText = it },
                        label = { Text("${activeMarket.taxLabel} (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = serviceText,
                        onValueChange = { serviceText = it },
                        label = { Text(tr(lang, "Serviço (%)", "Service (%)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = deliveryText,
                    onValueChange = { deliveryText = it },
                    label = { Text(tr(lang, "Taxa de Entrega (${profile?.currency ?: "AOA"})", "Delivery Fee (${profile?.currency ?: "AOA"})")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            OutlinedTextField(
                value = promoCodes,
                onValueChange = { promoCodes = it },
                label = { Text(tr(lang, "Cupões (CODIGO:%, separados por vírgula)", "Promo Codes (CODE:%, comma-separated)")) },
                placeholder = { Text("CODE:10") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    if (businessName.isNotBlank()) {
                        val tax = taxRateText.replace(",", ".").toDoubleOrNull() ?: DEFAULT_TAX_RATE
                        val srv = serviceText.replace(",", ".").toDoubleOrNull() ?: DEFAULT_SERVICE_CHARGE_RATE
                        val del = deliveryText.replace(",", ".").toDoubleOrNull() ?: DEFAULT_DELIVERY_FEE
                        onSave(businessName.trim(), nif.trim(), tax, srv, del, promoCodes.trim())
                    }
                },
                enabled = businessName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Navy900),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_business_settings_button"),
            ) {
                Text(tr(lang, "Guardar Definições", "Save Settings"), fontWeight = FontWeight.Bold)
            }
        }
    }
}

