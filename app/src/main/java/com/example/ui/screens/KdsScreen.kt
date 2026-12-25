package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AppLanguage
import com.example.core.tr
import com.example.data.model.OrderRecord
import com.example.ui.components.EmptyModuleState
import com.example.ui.components.StatusPill
import com.example.ui.components.horizontalPaddingFor
import com.example.ui.components.windowClassForWidth
import com.example.ui.theme.Amber700
import com.example.ui.theme.Crimson700
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Indigo700
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.Navy900

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KdsScreen(
    orders: List<OrderRecord>,
    lang: AppLanguage,
    onAdvanceStatus: (OrderRecord, String) -> Unit,
    onRefundOrder: (OrderRecord) -> Unit,
) {
    var selectedStation by remember { mutableStateOf("ALL") }
    var showCompleted by remember { mutableStateOf(false) }

    val stations = listOf("ALL", "MAIN", "GRILL", "DRINKS", "BAKERY", "DESSERTS")
    val filtered = remember(orders, selectedStation, showCompleted) {
        orders.filter { o ->
            val matchStation = selectedStation == "ALL" || o.station == selectedStation
            val matchStatus = if (showCompleted) true else o.status !in listOf("COMPLETED", "CANCELLED")
            matchStation && matchStatus
        }
    }

    val newCount = remember(orders) { orders.count { it.status == "NEW" } }
    val prepCount = remember(orders) { orders.count { it.status in listOf("ACCEPTED", "PREPARING") } }
    val readyCount = remember(orders) { orders.count { it.status == "READY" } }
    val rushCount = remember(orders) { orders.count { it.priority == "RUSH" && it.status !in listOf("COMPLETED", "CANCELLED") } }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val windowClass = windowClassForWidth(maxWidth)
        val hPad = horizontalPaddingFor(windowClass)
        val isTablet = windowClass.isTablet

        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = hPad, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            tr(lang, "Ecrã de Cozinha (KDS)", "Kitchen Display (KDS)"),
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Text(
                            "${filtered.size} ${tr(lang, "comandas ativas", "active tickets")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isTablet) {
                            StatusPill("$newCount ${tr(lang, "novos", "new")}", "indigo")
                            StatusPill("$prepCount ${tr(lang, "prep.", "prep")}", "amber")
                            StatusPill("$readyCount ${tr(lang, "prontos", "ready")}", "emerald")
                            if (rushCount > 0) StatusPill("$rushCount RUSH", "crimson")
                        }
                        FilterChip(
                            selected = showCompleted,
                            onClick = { showCompleted = !showCompleted },
                            label = { Text(tr(lang, "Histórico", "History")) },
                        )
                    }
                }

                if (isTablet) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        stations.forEach { st ->
                            FilterChip(
                                selected = selectedStation == st,
                                onClick = { selectedStation = st },
                                label = { Text(stationLabel(st, lang)) },
                            )
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(stations) { st ->
                            FilterChip(
                                selected = selectedStation == st,
                                onClick = { selectedStation = st },
                                label = { Text(stationLabel(st, lang)) },
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.padding(hPad)) {
                    EmptyModuleState(
                        icon = Icons.Rounded.Kitchen,
                        title = tr(lang, "Cozinha livre!", "All clear in kitchen!"),
                        description = tr(lang, "Novos pedidos do POS ou PITAQUI Marketplace surgirão aqui em tempo real.", "Incoming POS or PITAQUI Marketplace orders appear here in real time."),
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = if (windowClass.isExpanded) 264.dp else 280.dp),
                    contentPadding = PaddingValues(horizontal = hPad, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    items(filtered, key = { it.id }) { order ->
                        KdsTicketCard(
                            order = order,
                            lang = lang,
                            onAdvance = { next -> onAdvanceStatus(order, next) },
                            onRefund = { onRefundOrder(order) },
                        )
                    }
                }
            }
        }
    }
}

private fun stationLabel(station: String, lang: AppLanguage): String = when (station) {
    "ALL" -> tr(lang, "Todas", "All")
    "MAIN" -> tr(lang, "Cozinha", "Main")
    "GRILL" -> tr(lang, "Grelha", "Grill")
    "DRINKS" -> tr(lang, "Bebidas", "Drinks")
    "BAKERY" -> tr(lang, "Padaria", "Bakery")
    else -> tr(lang, "Sobremesas", "Desserts")
}

@Composable
private fun KdsTicketCard(
    order: OrderRecord,
    lang: AppLanguage,
    onAdvance: (String) -> Unit,
    onRefund: () -> Unit,
) {
    val nowSec = System.currentTimeMillis() / 1000L
    val createdSec = order.createdAt?.seconds ?: nowSec
    val elapsedMin = ((nowSec - createdSec) / 60L).coerceAtLeast(0L)
    val isDelayed = elapsedMin >= 15 && order.status !in listOf("READY", "SERVED", "COMPLETED", "CANCELLED")

    val borderAccent = when {
        order.priority == "RUSH" || isDelayed -> Crimson700
        order.status == "READY" -> Emerald700
        order.status == "PREPARING" -> Amber700
        else -> Indigo700
    }

    val (nextStatus, nextLabel) = when (order.status) {
        "NEW" -> "ACCEPTED" to tr(lang, "Aceitar", "Accept")
        "ACCEPTED" -> "PREPARING" to tr(lang, "Iniciar Prep.", "Start Prep")
        "PREPARING" -> "READY" to tr(lang, "Marcar Pronto", "Mark Ready")
        "READY" -> "SERVED" to tr(lang, "Servir", "Serve")
        "SERVED" -> "COMPLETED" to tr(lang, "Concluir", "Complete")
        else -> "" to ""
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.8.dp, borderAccent.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("kds_ticket_${order.orderNumber}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            order.orderNumber,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Navy900,
                        )
                        if (order.priority == "RUSH") {
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = "Rush", tint = Crimson700, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(
                        "${order.orderType}${if (order.tableName.isNotBlank()) " • ${tr(lang, "Mesa", "Tbl")} ${order.tableName}" else ""} • ${order.station}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = if (isDelayed) Crimson700 else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        "${elapsedMin}m",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = if (isDelayed) Crimson700 else Navy900,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusPill(order.status, order.status)
                if (order.priority != "NORMAL") StatusPill(order.priority, order.priority)
                StatusPill(order.paymentStatus, order.paymentStatus)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                order.itemsSummary,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = Navy900,
            )

            if (order.notes.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "⚠ ${order.notes}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(8.dp),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            if (nextStatus.isNotBlank()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onRefund, modifier = Modifier.height(48.dp)) {
                        Text(tr(lang, "Anular", "Void"), color = Crimson700)
                    }
                    Button(
                        onClick = { onAdvance(nextStatus) },
                        colors = ButtonDefaults.buttonColors(containerColor = if (nextStatus == "READY") Emerald700 else Navy900),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(nextLabel)
                    }
                }
            }
        }
    }
}
