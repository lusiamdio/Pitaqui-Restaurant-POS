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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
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
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AppLanguage
import com.example.core.formatCurrency
import com.example.core.tr
import com.example.data.model.CashShift
import com.example.data.model.Customer
import com.example.data.model.Employee
import com.example.data.model.PurchaseOrder
import com.example.data.model.Supplier
import com.example.ui.components.EmptyModuleState
import com.example.ui.components.ExecutiveCard
import com.example.ui.components.ResponsiveDialog
import com.example.ui.components.ResponsiveScreenBox
import com.example.ui.components.StatusPill
import com.example.ui.components.horizontalPaddingFor
import com.example.ui.components.windowClassForWidth
import com.example.ui.theme.Crimson700
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Gold100
import com.example.ui.theme.Gold500
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.Navy900

@Composable
fun SuppliersScreen(
    suppliers: List<Supplier>,
    purchaseOrders: List<PurchaseOrder>,
    currencyCode: String,
    lang: AppLanguage,
    onAddSupplier: (String, String, String, String) -> Unit,
    onAdvancePO: (PurchaseOrder, String) -> Unit,
) {
    var showAdd by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val windowClass = windowClassForWidth(maxWidth)
        val hPad = horizontalPaddingFor(windowClass)
        val useSplit = windowClass.isExpanded

        if (useSplit) {
            Row(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier.weight(0.48f).fillMaxHeight(),
                    contentPadding = PaddingValues(start = hPad, end = 16.dp, top = 20.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Text(tr(lang, "Fornecedores & Compras", "Suppliers & Procurement"), style = MaterialTheme.typography.headlineMedium)
                    }
                    if (suppliers.isEmpty()) {
                        item {
                            EmptyModuleState(
                                icon = Icons.Rounded.LocalShipping,
                                title = tr(lang, "Sem fornecedores", "No suppliers yet"),
                                description = tr(lang, "Cadastre fornecedores para gerar e aprovar ordens de compra.", "Register suppliers to issue and approve purchase orders."),
                                actionLabel = tr(lang, "Novo Fornecedor", "Add Supplier"),
                                onAction = { showAdd = true },
                            )
                        }
                    } else {
                        items(suppliers, key = { it.id }) { s ->
                            SupplierCard(s, currencyCode)
                        }
                    }
                }
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                LazyColumn(
                    modifier = Modifier.weight(0.52f).fillMaxHeight(),
                    contentPadding = PaddingValues(start = 16.dp, end = hPad, top = 20.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Text(tr(lang, "Ordens de Compra (PO)", "Purchase Orders"), style = MaterialTheme.typography.headlineMedium)
                    }
                    if (purchaseOrders.isEmpty()) {
                        item {
                            EmptyModuleState(
                                icon = Icons.Rounded.LocalShipping,
                                title = tr(lang, "Sem ordens de compra", "No purchase orders"),
                                description = tr(lang, "As ordens de compra criadas a partir do inventário aparecerão aqui.", "Purchase orders drafted from inventory alerts will appear here."),
                            )
                        }
                    } else {
                        items(purchaseOrders, key = { it.id }) { po ->
                            PurchaseOrderCard(po, currencyCode, lang) { next -> onAdvancePO(po, next) }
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
                    Text(tr(lang, "Fornecedores & Compras", "Suppliers & Procurement"), style = MaterialTheme.typography.headlineMedium)
                }
                if (suppliers.isEmpty()) {
                    item {
                        EmptyModuleState(
                            icon = Icons.Rounded.LocalShipping,
                            title = tr(lang, "Sem fornecedores", "No suppliers yet"),
                            description = tr(lang, "Cadastre fornecedores para gerar e aprovar ordens de compra.", "Register suppliers to issue and approve purchase orders."),
                            actionLabel = tr(lang, "Novo Fornecedor", "Add Supplier"),
                            onAction = { showAdd = true },
                        )
                    }
                } else {
                    items(suppliers, key = { it.id }) { s ->
                        SupplierCard(s, currencyCode)
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(tr(lang, "Ordens de Compra (PO)", "Purchase Orders"), style = MaterialTheme.typography.titleLarge)
                }
                if (purchaseOrders.isEmpty()) {
                    item {
                        Text(
                            tr(lang, "Sem ordens de compra registadas.", "No purchase orders recorded yet."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(purchaseOrders, key = { it.id }) { po ->
                        PurchaseOrderCard(po, currencyCode, lang) { next -> onAdvancePO(po, next) }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAdd = true },
            containerColor = Navy900,
            contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add Supplier")
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var contact by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("") }
        ResponsiveDialog(onDismissRequest = { showAdd = false }, maxWidth = 480.dp) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr(lang, "Novo Fornecedor", "New Supplier"), style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr(lang, "Empresa", "Company")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text(tr(lang, "Contacto", "Contact")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(tr(lang, "Telefone", "Phone")) }, placeholder = { Text("+244 ...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text(tr(lang, "Categoria", "Category")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { showAdd = false }, modifier = Modifier.weight(1f).height(48.dp)) { Text(tr(lang, "Cancelar", "Cancel")) }
                    Button(
                        onClick = { if (name.isNotBlank()) { onAddSupplier(name, contact, phone, category); showAdd = false } },
                        colors = ButtonDefaults.buttonColors(containerColor = Navy900),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) { Text(tr(lang, "Guardar", "Save")) }
                }
            }
        }
    }
}

@Composable
private fun SupplierCard(s: Supplier, currencyCode: String) {
    ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(s.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${s.category} • ${s.contactName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(s.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End) {
                StatusPill(s.status, s.status)
                Spacer(modifier = Modifier.height(4.dp))
                Text(formatCurrency(s.balance, currencyCode), fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PurchaseOrderCard(
    po: PurchaseOrder,
    currencyCode: String,
    lang: AppLanguage,
    onAdvance: (String) -> Unit,
) {
    val next = when (po.status) {
        "DRAFT" -> "APPROVED" to tr(lang, "Aprovar", "Approve")
        "APPROVED" -> "ORDERED" to tr(lang, "Encomendar", "Mark Ordered")
        "ORDERED" -> "RECEIVED" to tr(lang, "Receber Merc.", "Receive Goods")
        else -> "" to ""
    }
    ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(po.poNumber, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold)
                StatusPill(po.status, po.status)
            }
            Text(po.supplierName, style = MaterialTheme.typography.titleSmall)
            Text(po.itemsSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(formatCurrency(po.totalAmount, currencyCode), fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, color = Navy900)
                if (next.first.isNotBlank()) {
                    Button(onClick = { onAdvance(next.first) }, colors = ButtonDefaults.buttonColors(containerColor = Navy900), modifier = Modifier.height(48.dp)) {
                        Text(next.second)
                    }
                }
            }
        }
    }
}

@Composable
fun CustomersScreen(
    customers: List<Customer>,
    currencyCode: String,
    lang: AppLanguage,
    onAddCustomer: (String, String, String, String) -> Unit,
) {
    var showAdd by remember { mutableStateOf(false) }
    val vipCount = remember(customers) { customers.count { it.segment == "VIP" } }

    ResponsiveScreenBox(modifier = Modifier.background(MaterialTheme.colorScheme.background)) { windowClass, _ ->
        val hPad = horizontalPaddingFor(windowClass)
        val isTablet = windowClass.isTablet

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = if (isTablet) 310.dp else 360.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = hPad, end = hPad, top = if (isTablet) 20.dp else 16.dp, bottom = 92.dp),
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
                        Text(tr(lang, "CRM & Fidelização", "CRM & Loyalty"), style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "${customers.size} ${tr(lang, "clientes registados", "registered customers")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (isTablet && vipCount > 0) {
                        StatusPill("$vipCount VIP", "emerald")
                    }
                }
            }
            if (customers.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyModuleState(
                        icon = Icons.Rounded.People,
                        title = tr(lang, "Sem clientes no CRM", "No CRM customers"),
                        description = tr(lang, "Identifique clientes por telefone ou QR para atribuir pontos e promoções.", "Identify guests via phone or QR for loyalty points and rewards."),
                        actionLabel = tr(lang, "Novo Cliente", "New Customer"),
                        onAction = { showAdd = true },
                    )
                }
            } else {
                items(customers, key = { it.id }) { c ->
                    ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier.size(46.dp).clip(CircleShape).background(Gold100),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(c.name.take(2).uppercase(), fontWeight = FontWeight.Bold, color = Navy900)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(c.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    StatusPill(c.segment, c.segment)
                                }
                                Text(c.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "${c.loyaltyPoints} pts • ${c.ordersCount} ${tr(lang, "pedidos", "orders")} • LTV: ${formatCurrency(c.lifetimeValue, currencyCode)}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    color = Navy900,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(Icons.Rounded.QrCode2, contentDescription = "QR Member", tint = Gold500)
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { showAdd = true },
            containerColor = Navy900,
            contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp),
        ) {
            Icon(Icons.Rounded.PersonAdd, contentDescription = "Add Customer")
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var seg by remember { mutableStateOf("REGULAR") }
        ResponsiveDialog(onDismissRequest = { showAdd = false }, maxWidth = 480.dp) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr(lang, "Novo Cliente", "New Customer"), style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr(lang, "Nome", "Name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(tr(lang, "Telefone", "Phone")) }, placeholder = { Text("+244 ...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("NEW", "REGULAR", "VIP").forEach { s ->
                        FilterChip(selected = seg == s, onClick = { seg = s }, label = { Text(s) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { showAdd = false }, modifier = Modifier.weight(1f).height(48.dp)) { Text(tr(lang, "Cancelar", "Cancel")) }
                    Button(
                        onClick = { if (name.isNotBlank() && phone.isNotBlank()) { onAddCustomer(name, phone, email, seg); showAdd = false } },
                        colors = ButtonDefaults.buttonColors(containerColor = Navy900),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) { Text(tr(lang, "Guardar", "Save")) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmployeesShiftsScreen(
    employees: List<Employee>,
    shifts: List<CashShift>,
    currencyCode: String,
    lang: AppLanguage,
    onAddEmployee: (String, String, String) -> Unit,
    onToggleClock: (Employee) -> Unit,
    onOpenShift: (String, Double) -> Unit,
    onCloseShift: (CashShift, Double, String) -> Unit,
) {
    var showAddEmp by remember { mutableStateOf(false) }
    var showOpenShift by remember { mutableStateOf(false) }
    var closeShiftTarget by remember { mutableStateOf<CashShift?>(null) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val windowClass = windowClassForWidth(maxWidth)
        val hPad = horizontalPaddingFor(windowClass)
        val useSplit = windowClass.isExpanded

        if (useSplit) {
            Row(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier.weight(0.46f).fillMaxHeight(),
                    contentPadding = PaddingValues(start = hPad, end = 16.dp, top = 20.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(tr(lang, "Turnos de Caixa", "Cash Shifts"), style = MaterialTheme.typography.headlineMedium)
                            OutlinedButton(onClick = { showOpenShift = true }, modifier = Modifier.height(48.dp)) {
                                Text(tr(lang, "Abrir Turno", "Open Shift"))
                            }
                        }
                    }
                    if (shifts.isEmpty()) {
                        item {
                            EmptyModuleState(
                                icon = Icons.Rounded.Badge,
                                title = tr(lang, "Sem turnos abertos", "No cash shifts yet"),
                                description = tr(lang, "Abra um turno para registar fundo de caixa e reconciliação.", "Open a shift to track opening float and reconciliation."),
                                actionLabel = tr(lang, "Abrir Turno", "Open Shift"),
                                onAction = { showOpenShift = true },
                            )
                        }
                    } else {
                        items(shifts, key = { it.id }) { shift ->
                            CashShiftCard(shift, currencyCode, lang) { closeShiftTarget = shift }
                        }
                    }
                }
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                LazyColumn(
                    modifier = Modifier.weight(0.54f).fillMaxHeight(),
                    contentPadding = PaddingValues(start = 16.dp, end = hPad, top = 20.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Text(tr(lang, "Colaboradores & RBAC", "Employees & RBAC"), style = MaterialTheme.typography.headlineMedium)
                    }
                    if (employees.isEmpty()) {
                        item {
                            EmptyModuleState(
                                icon = Icons.Rounded.Badge,
                                title = tr(lang, "Sem colaboradores", "No staff added"),
                                description = tr(lang, "Adicione a equipa com funções RBAC e controlo de ponto.", "Add staff with RBAC roles and clock-in attendance."),
                            )
                        }
                    } else {
                        items(employees, key = { it.id }) { emp ->
                            EmployeeCard(emp, lang) { onToggleClock(emp) }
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
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(tr(lang, "Equipa & Turnos de Caixa", "Staff & Cash Shifts"), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { showOpenShift = true }) {
                            Text(tr(lang, "Abrir Turno", "Open Shift"))
                        }
                    }
                }
                if (shifts.isNotEmpty()) {
                    item { Text(tr(lang, "Reconciliação de Caixa", "Cash Register Shifts"), style = MaterialTheme.typography.titleLarge) }
                    items(shifts, key = { it.id }) { shift ->
                        CashShiftCard(shift, currencyCode, lang) { closeShiftTarget = shift }
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(tr(lang, "Colaboradores & RBAC", "Employees & RBAC"), style = MaterialTheme.typography.titleLarge)
                }
                if (employees.isEmpty()) {
                    item {
                        EmptyModuleState(
                            icon = Icons.Rounded.Badge,
                            title = tr(lang, "Sem colaboradores", "No staff added"),
                            description = tr(lang, "Adicione a equipa com funções RBAC e controlo de ponto.", "Add staff with RBAC roles and clock-in attendance."),
                        )
                    }
                } else {
                    items(employees, key = { it.id }) { emp ->
                        EmployeeCard(emp, lang) { onToggleClock(emp) }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddEmp = true },
            containerColor = Navy900,
            contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add Employee")
        }
    }

    if (showAddEmp) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var role by remember { mutableStateOf("CASHIER") }
        ResponsiveDialog(onDismissRequest = { showAddEmp = false }, maxWidth = 500.dp) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr(lang, "Novo Colaborador", "New Employee"), style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr(lang, "Nome", "Name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(tr(lang, "Telefone", "Phone")) }, placeholder = { Text("+244 ...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("GENERAL_MANAGER", "BRANCH_MANAGER", "CASHIER", "WAITER", "KITCHEN", "INVENTORY", "ACCOUNTANT").forEach { r ->
                        FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { showAddEmp = false }, modifier = Modifier.weight(1f).height(48.dp)) { Text(tr(lang, "Cancelar", "Cancel")) }
                    Button(onClick = { if (name.isNotBlank()) { onAddEmployee(name, role, phone); showAddEmp = false } }, colors = ButtonDefaults.buttonColors(containerColor = Navy900), modifier = Modifier.weight(1f).height(48.dp)) { Text(tr(lang, "Guardar", "Save")) }
                }
            }
        }
    }

    if (showOpenShift) {
        var cashier by remember { mutableStateOf("") }
        var opening by remember { mutableStateOf("") }
        ResponsiveDialog(onDismissRequest = { showOpenShift = false }, maxWidth = 460.dp) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr(lang, "Abrir Turno de Caixa", "Open Cash Shift"), style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(value = cashier, onValueChange = { cashier = it }, label = { Text(tr(lang, "Operador", "Cashier")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = opening, onValueChange = { opening = it }, label = { Text(tr(lang, "Fundo de Caixa ($currencyCode)", "Opening Cash ($currencyCode)")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { showOpenShift = false }, modifier = Modifier.weight(1f).height(48.dp)) { Text(tr(lang, "Cancelar", "Cancel")) }
                    Button(
                        onClick = {
                            if (cashier.isNotBlank()) {
                                onOpenShift(cashier.trim(), opening.replace(",", ".").toDoubleOrNull() ?: 0.0)
                                showOpenShift = false
                            }
                        },
                        enabled = cashier.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = Navy900),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) { Text(tr(lang, "Abrir", "Open")) }
                }
            }
        }
    }

    closeShiftTarget?.let { shift ->
        var declared by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        val declaredValue = declared.replace(",", ".").toDoubleOrNull()
        ResponsiveDialog(onDismissRequest = { closeShiftTarget = null }, maxWidth = 460.dp) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr(lang, "Fecho & Reconciliação", "Close & Reconcile"), style = MaterialTheme.typography.headlineMedium)
                Text(
                    "${tr(lang, "Esperado no sistema", "System expected")}: ${formatCurrency(shift.expectedCash, currencyCode)}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(value = declared, onValueChange = { declared = it }, label = { Text(tr(lang, "Valor Contado ($currencyCode)", "Declared Cash ($currencyCode)")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(tr(lang, "Notas / Justificação", "Notes")) }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { closeShiftTarget = null }, modifier = Modifier.weight(1f).height(48.dp)) { Text(tr(lang, "Cancelar", "Cancel")) }
                    Button(
                        onClick = {
                            if (declaredValue != null) {
                                onCloseShift(shift, declaredValue, notes.trim())
                                closeShiftTarget = null
                            }
                        },
                        enabled = declaredValue != null,
                        colors = ButtonDefaults.buttonColors(containerColor = Navy900),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) { Text(tr(lang, "Confirmar Fecho", "Confirm")) }
                }
            }
        }
    }
}

@Composable
private fun CashShiftCard(
    shift: CashShift,
    currencyCode: String,
    lang: AppLanguage,
    onClose: () -> Unit,
) {
    ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(shift.cashierName, style = MaterialTheme.typography.titleMedium)
                StatusPill(shift.status, if (shift.status == "OPEN") "emerald" else "slate")
            }
            Text(
                "${tr(lang, "Abertura", "Opening")}: ${formatCurrency(shift.openingCash, currencyCode)} • ${tr(lang, "Esperado", "Expected")}: ${formatCurrency(shift.expectedCash, currencyCode)}",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
            )
            if (shift.status != "OPEN") {
                Text(
                    "${tr(lang, "Declarado", "Declared")}: ${formatCurrency(shift.declaredCash, currencyCode)} • ${tr(lang, "Diferença", "Variance")}: ${formatCurrency(shift.discrepancy, currencyCode)}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    color = if (shift.discrepancy == 0.0) Emerald700 else Crimson700,
                    fontWeight = FontWeight.Bold,
                )
            } else {
                Button(
                    onClick = onClose,
                    colors = ButtonDefaults.buttonColors(containerColor = Navy900),
                    modifier = Modifier.height(48.dp),
                ) { Text(tr(lang, "Fechar & Reconciliar Caixa", "Close & Reconcile Shift")) }
            }
        }
    }
}

@Composable
private fun EmployeeCard(
    emp: Employee,
    lang: AppLanguage,
    onToggle: () -> Unit,
) {
    ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text(emp.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${emp.role} • ${emp.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (emp.clockedIn) tr(lang, "Em serviço", "On shift") else tr(lang, "Ausente", "Off"), style = MaterialTheme.typography.labelMedium, color = if (emp.clockedIn) Emerald700 else MaterialTheme.colorScheme.onSurfaceVariant)
                Switch(checked = emp.clockedIn, onCheckedChange = { onToggle() })
            }
        }
    }
}
