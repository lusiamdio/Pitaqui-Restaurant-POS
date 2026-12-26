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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TableRestaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AppLanguage
import com.example.core.formatCurrency
import com.example.core.tr
import com.example.data.model.DiningTable
import com.example.ui.components.EmptyModuleState
import com.example.ui.components.ResponsiveDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.windowClassForWidth
import com.example.ui.theme.Amber100
import com.example.ui.theme.Amber700
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Indigo100
import com.example.ui.theme.Indigo700
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.Navy900

@Composable
fun FloorPlanScreen(
    tables: List<DiningTable>,
    currencyCode: String,
    lang: AppLanguage,
    onAddTable: (String, String, Long) -> Unit,
    onUpdateStatus: (String, String, String?, Long?) -> Unit,
    onTransferTable: (DiningTable, DiningTable) -> Unit,
    onOpenTableInPos: (DiningTable) -> Unit,
) {
    var selectedArea by remember { mutableStateOf("ALL") }
    var activeTable by remember { mutableStateOf<DiningTable?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val areas = remember(tables) {
        listOf("ALL") + tables.map { it.area }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val filtered = remember(tables, selectedArea) {
        if (selectedArea == "ALL") tables else tables.filter { it.area == selectedArea }
    }
    val resolvedActiveTable = remember(activeTable, tables) {
        activeTable?.let { sel -> tables.find { it.id == sel.id } ?: sel }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val windowClass = windowClassForWidth(maxWidth)
        val useSplitInspector = windowClass.isExpanded

        Row(modifier = Modifier.fillMaxSize()) {
            // Main Floor Plan Grid Pane
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Area Filter & Occupancy Header
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = if (windowClass.isTablet) 20.dp else 16.dp, vertical = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                tr(lang, "Planta de Salão & Mesas", "Floor Plan & Tables"),
                                style = MaterialTheme.typography.headlineMedium,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPill(
                                    "${tables.count { it.status == "AVAILABLE" }} ${tr(lang, "livres", "free")}",
                                    "emerald",
                                )
                                if (windowClass.isTablet) {
                                    StatusPill(
                                        "${tables.count { it.status == "OCCUPIED" }} ${tr(lang, "ocup.", "occ.")}",
                                        "indigo",
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(areas) { area ->
                                FilterChip(
                                    selected = selectedArea == area,
                                    onClick = { selectedArea = area },
                                    label = { Text(if (area == "ALL") tr(lang, "Todas Áreas", "All Areas") else area) },
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    if (filtered.isEmpty()) {
                        Box(modifier = Modifier.padding(20.dp)) {
                            EmptyModuleState(
                                icon = Icons.Rounded.TableRestaurant,
                                title = tr(lang, "Nenhuma mesa configurada", "No tables configured"),
                                description = tr(lang, "Adicione mesas para gerir o salão e transferir pedidos.", "Add tables to manage dining rooms and transfer orders."),
                                actionLabel = tr(lang, "Adicionar Mesa", "Add Table"),
                                onAction = { showAddDialog = true },
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = if (windowClass.isTablet) 168.dp else 156.dp),
                            contentPadding = PaddingValues(
                                start = if (windowClass.isTablet) 20.dp else 14.dp,
                                end = if (windowClass.isTablet) 20.dp else 14.dp,
                                top = 16.dp,
                                bottom = 92.dp,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(filtered, key = { it.id }) { table ->
                                TableTileCard(
                                    table = table,
                                    isSelected = useSplitInspector && resolvedActiveTable?.id == table.id,
                                    currencyCode = currencyCode,
                                    lang = lang,
                                ) {
                                    activeTable = table
                                }
                            }
                        }
                    }
                }

                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = Navy900,
                    contentColor = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(18.dp)
                        .testTag("add_table_fab"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = tr(lang, "Nova Mesa", "New Table"))
                }
            }

            // Right Supporting Pane: Table Inspector on Expanded Tablets
            if (useSplitInspector) {
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .widthIn(min = 320.dp, max = 380.dp)
                        .fillMaxHeight(),
                ) {
                    val tbl = resolvedActiveTable
                    if (tbl == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.TableRestaurant,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(48.dp),
                                )
                                Text(
                                    tr(lang, "Selecione uma mesa", "Select a table"),
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                Text(
                                    tr(lang, "Toque em qualquer mesa para alterar estado, atribuir empregado, transferir ou abrir no POS.", "Tap any table to change status, assign waiter, transfer, or open in POS."),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        TableInspectorContent(
                            table = tbl,
                            allTables = tables,
                            currencyCode = currencyCode,
                            lang = lang,
                            showClose = false,
                            onDismiss = {},
                            onOpenPos = { onOpenTableInPos(tbl) },
                            onSetStatus = { status, waiter, guests ->
                                onUpdateStatus(tbl.id, status, waiter, guests)
                            },
                            onTransfer = { target ->
                                onTransferTable(tbl, target)
                                activeTable = target
                            },
                        )
                    }
                }
            }
        }
    }

    // Modal Dialog only on Compact/Medium phones & portrait tablets
    if (resolvedActiveTable != null) {
        BoxWithConstraints {
            val useSplit = windowClassForWidth(maxWidth).isExpanded
            if (!useSplit) {
                val tbl = resolvedActiveTable
                ResponsiveDialog(onDismissRequest = { activeTable = null }, maxWidth = 480.dp) {
                    TableInspectorContent(
                        table = tbl,
                        allTables = tables,
                        currencyCode = currencyCode,
                        lang = lang,
                        showClose = true,
                        onDismiss = { activeTable = null },
                        onOpenPos = {
                            activeTable = null
                            onOpenTableInPos(tbl)
                        },
                        onSetStatus = { status, waiter, guests ->
                            onUpdateStatus(tbl.id, status, waiter, guests)
                            activeTable = null
                        },
                        onTransfer = { target ->
                            onTransferTable(tbl, target)
                            activeTable = null
                        },
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddTableDialog(
            lang = lang,
            onDismiss = { showAddDialog = false },
            onCreate = { num, area, cap ->
                onAddTable(num, area, cap)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun TableTileCard(
    table: DiningTable,
    isSelected: Boolean,
    currencyCode: String,
    lang: AppLanguage,
    onClick: () -> Unit,
) {
    val (bg, borderColor) = when (table.status) {
        "AVAILABLE" -> Emerald100.copy(alpha = 0.45f) to Emerald700.copy(alpha = 0.45f)
        "OCCUPIED" -> Indigo100.copy(alpha = 0.65f) to Indigo700.copy(alpha = 0.55f)
        "AWAITING_FOOD", "AWAITING_PAYMENT", "RESERVED" -> Amber100.copy(alpha = 0.65f) to Amber700.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.surface to MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = BorderStroke(if (isSelected) 2.5.dp else 1.5.dp, if (isSelected) Navy900 else borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("table_card_${table.number}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    table.number,
                    style = MaterialTheme.typography.headlineMedium,
                    fontFamily = JetBrainsMonoFamily,
                    color = Navy900,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(Icons.Rounded.People, contentDescription = null, modifier = Modifier.size(14.dp), tint = Navy900)
                    Text("${table.capacity}", style = MaterialTheme.typography.labelLarge, color = Navy900)
                }
            }
            Text(table.area, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            StatusPill(
                label = when (table.status) {
                    "AVAILABLE" -> tr(lang, "Livre", "Free")
                    "OCCUPIED" -> tr(lang, "Ocupada", "Occupied")
                    "RESERVED" -> tr(lang, "Reservada", "Reserved")
                    "AWAITING_FOOD" -> tr(lang, "Aguarda Prato", "Waiting Food")
                    "AWAITING_PAYMENT" -> tr(lang, "Aguarda Conta", "Bill Req.")
                    else -> table.status
                },
                tone = table.status,
            )
            if (table.activeTotal > 0) {
                Text(
                    formatCurrency(table.activeTotal, currencyCode),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Navy900,
                )
            }
            if (table.waiterName.isNotBlank()) {
                Text(
                    "${tr(lang, "Empregado", "Waiter")}: ${table.waiterName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TableInspectorContent(
    table: DiningTable,
    allTables: List<DiningTable>,
    currencyCode: String,
    lang: AppLanguage,
    showClose: Boolean,
    onDismiss: () -> Unit,
    onOpenPos: () -> Unit,
    onSetStatus: (String, String?, Long?) -> Unit,
    onTransfer: (DiningTable) -> Unit,
) {
    var waiter by remember(table.id, table.waiterName) { mutableStateOf(table.waiterName) }
    var showTransferPicker by remember(table.id) { mutableStateOf(false) }
    val freeTables = allTables.filter { it.id != table.id && it.status == "AVAILABLE" }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${tr(lang, "Mesa", "Table")} ${table.number}", style = MaterialTheme.typography.headlineMedium)
            StatusPill(table.status.replace("_", " "), table.status)
        }
        val tableMeta = listOfNotNull(
            table.area.takeIf { it.isNotBlank() },
            "${table.capacity} ${tr(lang, "lugares", "seats")}",
        ).joinToString(" • ")
        Text(tableMeta, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (table.activeTotal > 0) {
            Text(formatCurrency(table.activeTotal, currencyCode), fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Navy900)
        }

        Button(
            onClick = onOpenPos,
            colors = ButtonDefaults.buttonColors(containerColor = Navy900),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("open_table_pos_button"),
        ) {
            Icon(Icons.Rounded.PointOfSale, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(tr(lang, "Abrir Pedido no POS", "Open Order in POS"))
        }

        OutlinedTextField(
            value = waiter,
            onValueChange = { waiter = it },
            label = { Text(tr(lang, "Empregado Atribuído", "Assigned Waiter")) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Text(tr(lang, "Alterar Estado", "Change Status"), style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf("AVAILABLE", "OCCUPIED", "RESERVED", "AWAITING_FOOD", "AWAITING_PAYMENT").forEach { st ->
                FilterChip(
                    selected = table.status == st,
                    onClick = { onSetStatus(st, waiter, table.capacity) },
                    label = { Text(st.replace("_", " ")) },
                )
            }
        }

        if (freeTables.isNotEmpty()) {
            OutlinedButton(
                onClick = { showTransferPicker = !showTransferPicker },
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(tr(lang, "Transferir Mesa", "Transfer Table"))
            }
            if (showTransferPicker) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    freeTables.forEach { target ->
                        OutlinedButton(onClick = { onTransfer(target) }) {
                            Text("→ ${target.number}")
                        }
                    }
                }
            }
        }

        if (showClose) {
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                Text(tr(lang, "Fechar", "Close"))
            }
        }
    }
}

@Composable
private fun AddTableDialog(
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onCreate: (String, String, Long) -> Unit,
) {
    var number by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("") }
    var capacity by remember { mutableStateOf("") }

    ResponsiveDialog(onDismissRequest = onDismiss, maxWidth = 460.dp) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(tr(lang, "Nova Mesa", "New Table"), style = MaterialTheme.typography.headlineMedium)
            OutlinedTextField(value = number, onValueChange = { number = it }, label = { Text(tr(lang, "Número", "Table number")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text(tr(lang, "Área", "Dining Area")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = capacity, onValueChange = { capacity = it }, label = { Text(tr(lang, "Capacidade", "Capacity")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) { Text(tr(lang, "Cancelar", "Cancel")) }
                Button(
                    onClick = {
                        val cap = capacity.toLongOrNull() ?: 0L
                        if (number.isNotBlank() && area.isNotBlank() && cap > 0L) {
                            onCreate(number.trim(), area.trim(), cap)
                        }
                    },
                    enabled = number.isNotBlank() && area.isNotBlank() && (capacity.toLongOrNull() ?: 0L) > 0L,
                    colors = ButtonDefaults.buttonColors(containerColor = Navy900),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) { Text(tr(lang, "Guardar", "Save")) }
            }
        }
    }
}
