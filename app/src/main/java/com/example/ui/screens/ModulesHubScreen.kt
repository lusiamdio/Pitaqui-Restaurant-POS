package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.StaffRole
import com.example.core.tr
import com.example.ui.components.ExecutiveCard
import com.example.ui.components.ResponsiveScreenBox
import com.example.ui.components.horizontalPaddingFor
import com.example.ui.theme.Amber700
import com.example.ui.theme.Crimson700
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Gold500
import com.example.ui.theme.Indigo700
import com.example.ui.theme.Navy900

enum class SubModule(
    val titlePt: String,
    val titleEn: String,
    val descPt: String,
    val descEn: String,
    val icon: ImageVector,
    val accent: Color,
) {
    MENU("Cardápio & Preços", "Menu & Pricing", "Produtos, custos, receitas e Marketplace", "Dishes, costs, recipes & Marketplace", Icons.Rounded.RestaurantMenu, Navy900),
    INVENTORY("Inventário & Stock", "Inventory & Stock", "Ingredientes, validades, quebras e POs", "Ingredients, expiry, wastage & POs", Icons.Rounded.Inventory2, Amber700),
    SUPPLIERS("Fornecedores & Compras", "Suppliers & POs", "Diretório, aprovações e recepção", "Directory, approvals & receiving", Icons.Rounded.LocalShipping, Indigo700),
    CRM("CRM & Fidelização", "CRM & Loyalty", "Clientes, pontos, VIP e histórico", "Guests, points, VIP & history", Icons.Rounded.People, Gold500),
    STAFF("Equipa & Turnos", "Staff & Shifts", "RBAC, ponto e fecho de caixa", "RBAC, attendance & cash close", Icons.Rounded.Badge, Navy900),
    FINANCE("Financeiro & BI", "Finance & BI", "Bruto, líquido, CMV, despesas e lucro", "Gross, net, COGS, expenses & profit", Icons.Rounded.Analytics, Emerald700),
    AI("Assistente IA", "AI Assistant", "Previsões e margens com Gemini", "Forecasts & margins with Gemini", Icons.Rounded.AutoAwesome, Gold500),
    BRANCHES("Filiais & Marketplace", "Branches & Market", "Multi-loja e pedidos online PITAQUI", "Multi-branch & online orders", Icons.Rounded.Storefront, Indigo700),
    ADMIN("Super Admin & Planos", "Super Admin & Plans", "Subscrições, moeda e auditoria", "SaaS plans, currency & audit log", Icons.Rounded.AdminPanelSettings, Crimson700),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModulesHubScreen(
    lang: AppLanguage,
    activeRole: StaffRole,
    onSelectModule: (SubModule) -> Unit,
    onSelectRole: (StaffRole) -> Unit,
    onToggleLanguage: (AppLanguage) -> Unit,
    onSignOut: () -> Unit,
) {
    ResponsiveScreenBox(modifier = Modifier.background(MaterialTheme.colorScheme.background)) { windowClass, _ ->
        val hPad = horizontalPaddingFor(windowClass)
        val isTablet = windowClass.isTablet

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = if (isTablet) 270.dp else 320.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = hPad, vertical = if (isTablet) 20.dp else 16.dp),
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
                        Text(tr(lang, "Módulos PITAQUI OS", "PITAQUI OS Modules"), style = MaterialTheme.typography.headlineMedium)
                        Text(
                            tr(lang, "Ecossistema empresarial completo", "Complete enterprise ecosystem"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = lang == AppLanguage.PT_AO,
                            onClick = { onToggleLanguage(AppLanguage.PT_AO) },
                            label = { Text("PT-AO") },
                        )
                        FilterChip(
                            selected = lang == AppLanguage.EN,
                            onClick = { onToggleLanguage(AppLanguage.EN) },
                            label = { Text("EN") },
                        )
                    }
                }
            }

            // RBAC Active Role Preview Selector (FlowRow on tablet so all roles visible)
            item(span = { GridItemSpan(maxLineSpan) }) {
                ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            tr(lang, "Perfil RBAC Ativo (Permissões)", "Active RBAC Role (Permissions)"),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        if (isTablet) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                StaffRole.entries.forEach { role ->
                                    FilterChip(
                                        selected = activeRole == role,
                                        onClick = { onSelectRole(role) },
                                        label = { Text(role.label(lang)) },
                                    )
                                }
                            }
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(StaffRole.entries) { role ->
                                    FilterChip(
                                        selected = activeRole == role,
                                        onClick = { onSelectRole(role) },
                                        label = { Text(role.label(lang)) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(SubModule.entries) { mod ->
                ExecutiveCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectModule(mod) }
                        .testTag("module_${mod.name.lowercase()}"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(mod.accent.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(mod.icon, contentDescription = null, tint = mod.accent, modifier = Modifier.size(24.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr(lang, mod.titlePt, mod.titleEn), style = MaterialTheme.typography.titleMedium)
                            Text(
                                tr(lang, mod.descPt, mod.descEn),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sign_out_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = Crimson700, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(tr(lang, "Terminar Sessão", "Sign Out"), color = Crimson700)
                }
            }
        }
    }
}
