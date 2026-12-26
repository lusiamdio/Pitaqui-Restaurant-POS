package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TableRestaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AppLanguage
import com.example.core.DEFAULT_SERVICE_CHARGE_RATE
import com.example.core.DEFAULT_TAX_RATE
import com.example.core.formatCurrency
import com.example.core.formatRateLabel
import com.example.core.tr
import com.example.data.model.OnboardingProductDraft
import com.example.data.model.OnboardingSubmission
import com.example.data.model.OnboardingTableDraft
import com.example.ui.components.ExecutiveCard
import com.example.ui.components.StatusPill
import com.example.ui.components.windowClassForWidth
import com.example.ui.theme.Crimson100
import com.example.ui.theme.Crimson700
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Gold400
import com.example.ui.theme.Gold500
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import java.util.UUID

private data class OnboardingStepMeta(
    val titlePt: String,
    val titleEn: String,
    val descPt: String,
    val descEn: String,
    val icon: ImageVector,
)

private val ONBOARDING_STEPS = listOf(
    OnboardingStepMeta("Negócio", "Business", "Mercado, identidade fiscal e contacto", "Market, legal profile & contact", Icons.Rounded.Restaurant),
    OnboardingStepMeta("Regional & Imp.", "Regional & Tax", "Moeda, idioma, taxas e cupões", "Currency, language, taxes & promos", Icons.Rounded.Public),
    OnboardingStepMeta("Filial Principal", "Primary Branch", "Primeira localização operacional", "Your first operating location", Icons.Rounded.Storefront),
    OnboardingStepMeta("Mesas & Menu", "Tables & Menu", "Opcional: adicione os primeiros itens", "Optional: add initial tables & items", Icons.Rounded.TableRestaurant),
    OnboardingStepMeta("Plano & Lançar", "Plan & Launch", "Subscrição, marketplace e revisão", "Plan, marketplace & launch review", Icons.Rounded.RocketLaunch),
)

private val BUSINESS_TYPES = listOf(
    "INDEPENDENT" to ("Restaurante" to "Restaurant"),
    "FAST_FOOD" to ("Fast-Food" to "Fast-Food"),
    "CAFE" to ("Café" to "Café"),
    "BAR" to ("Bar & Lounge" to "Bar & Lounge"),
    "BAKERY" to ("Padaria" to "Bakery"),
    "HOTEL" to ("Hotel" to "Hotel"),
    "CLOUD_KITCHEN" to ("Cloud Kitchen" to "Cloud Kitchen"),
    "FRANCHISE" to ("Franchise" to "Franchise"),
)

private val TIMEZONE_OPTIONS = com.example.core.SUPPORTED_TIMEZONES

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialDisplayName: String?,
    isSubmitting: Boolean,
    errorMessage: String?,
    onClearError: () -> Unit,
    onComplete: (OnboardingSubmission) -> Unit,
    onSignOut: () -> Unit,
) {
    var step by remember { mutableIntStateOf(0) }
    var selectedMarket by remember { mutableStateOf(com.example.core.AppMarket.AO) }
    var lang by remember { mutableStateOf(AppLanguage.PT_AO) }

    // Step 1: Business identity
    var businessName by remember { mutableStateOf("") }
    var businessType by remember { mutableStateOf("INDEPENDENT") }
    var nif by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }

    // Step 2: Regional & fiscal
    var currency by remember { mutableStateOf(selectedMarket.defaultCurrency) }
    var timezone by remember { mutableStateOf(selectedMarket.defaultTimezone) }
    var taxRateText by remember { mutableStateOf(selectedMarket.defaultTaxRate.toString()) }
    var serviceRateText by remember { mutableStateOf(selectedMarket.defaultServiceChargeRate.toString()) }
    var deliveryFeeText by remember { mutableStateOf("0") }
    var promoCodes by remember { mutableStateOf("") }

    val applyMarketPreset: (com.example.core.AppMarket) -> Unit = { mkt ->
        selectedMarket = mkt
        lang = mkt.defaultLanguage
        currency = mkt.defaultCurrency
        timezone = mkt.defaultTimezone
        taxRateText = mkt.defaultTaxRate.toString()
        serviceRateText = mkt.defaultServiceChargeRate.toString()
    }

    // Step 3: Primary branch
    var branchName by remember { mutableStateOf("") }
    var branchAddress by remember { mutableStateOf("") }
    var branchPhone by remember { mutableStateOf("") }
    var branchHours by remember { mutableStateOf("") }

    // Step 4: Optional starter tables & menu items (user-entered only — zero demo data)
    val starterTables = remember { mutableStateListOf<OnboardingTableDraft>() }
    val starterProducts = remember { mutableStateListOf<OnboardingProductDraft>() }
    var tblNumber by remember { mutableStateOf("") }
    var tblArea by remember { mutableStateOf("") }
    var tblCapacity by remember { mutableStateOf("") }
    var prodName by remember { mutableStateOf("") }
    var prodCategory by remember { mutableStateOf("") }
    var prodPrice by remember { mutableStateOf("") }
    var prodCost by remember { mutableStateOf("") }
    var prodStation by remember { mutableStateOf("MAIN") }

    // Step 5: Plan & Marketplace
    var selectedPlan by remember { mutableStateOf("ENTERPRISE") }
    var marketplaceEnabled by remember { mutableStateOf(true) }

    val taxRateVal = taxRateText.replace(",", ".").toDoubleOrNull()
    val serviceRateVal = serviceRateText.replace(",", ".").toDoubleOrNull()
    val deliveryFeeVal = deliveryFeeText.replace(",", ".").toDoubleOrNull()

    val canAdvance = when (step) {
        0 -> businessName.isNotBlank()
        1 -> taxRateVal != null && taxRateVal in 0.0..50.0 &&
            serviceRateVal != null && serviceRateVal in 0.0..30.0 &&
            deliveryFeeVal != null && deliveryFeeVal >= 0.0
        2 -> branchName.isNotBlank()
        else -> true
    }

    BackHandler(enabled = step > 0 && !isSubmitting) {
        onClearError()
        step -= 1
    }

    val buildSubmission = {
        OnboardingSubmission(
            businessName = businessName.trim(),
            businessType = businessType,
            nif = nif.trim(),
            phone = phone.trim(),
            address = address.trim(),
            countryCode = selectedMarket.code,
            currency = currency,
            language = lang.code,
            timezone = timezone,
            taxRate = (taxRateVal ?: DEFAULT_TAX_RATE).coerceIn(0.0, 50.0),
            serviceChargeRate = (serviceRateVal ?: DEFAULT_SERVICE_CHARGE_RATE).coerceIn(0.0, 30.0),
            deliveryFee = (deliveryFeeVal ?: 0.0).coerceAtLeast(0.0),
            promoCodes = promoCodes.trim(),
            branchName = branchName.trim(),
            branchAddress = branchAddress.trim(),
            branchPhone = branchPhone.trim(),
            branchHours = branchHours.trim(),
            plan = selectedPlan,
            marketplaceEnabled = marketplaceEnabled,
            starterTables = starterTables.toList(),
            starterProducts = starterProducts.toList(),
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val windowClass = windowClassForWidth(maxWidth)
        val isExpanded = windowClass.isExpanded
        val progress = (step + 1).toFloat() / ONBOARDING_STEPS.size.toFloat()

        Row(modifier = Modifier.fillMaxSize()) {
            // Left Executive Stepper Rail on Expanded Tablets
            if (isExpanded) {
                Surface(
                    color = Navy950,
                    modifier = Modifier
                        .width(320.dp)
                        .fillMaxHeight(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "PITAQUI OS",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    letterSpacing = 1.2.sp,
                                )
                                Text(
                                    text = tr(lang, "Configuração Inicial do Restaurante", "Restaurant Onboarding"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Gold400,
                                )
                                if (!initialDisplayName.isNullOrBlank()) {
                                    Text(
                                        text = initialDisplayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFF94A3B8),
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                ONBOARDING_STEPS.forEachIndexed { idx, meta ->
                                    val done = idx < step
                                    val active = idx == step
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (active) Navy900 else Color.Transparent)
                                            .padding(10.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        done -> Emerald700
                                                        active -> Gold500
                                                        else -> Color(0xFF1E293B)
                                                    },
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (done) {
                                                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                            } else {
                                                Text(
                                                    "${idx + 1}",
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (active) Navy950 else Color(0xFF94A3B8),
                                                    fontSize = 13.sp,
                                                )
                                            }
                                        }
                                        Column {
                                            Text(
                                                tr(lang, meta.titlePt, meta.titleEn),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (active || done) Color.White else Color(0xFF94A3B8),
                                            )
                                            Text(
                                                tr(lang, meta.descPt, meta.descEn),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF64748B),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        TextButton(
                            onClick = onSignOut,
                            enabled = !isSubmitting,
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr(lang, "Trocar de Conta", "Sign Out"), color = Color(0xFFFCA5A5))
                        }
                    }
                }
            }

            // Right Form Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .navigationBarsPadding(),
            ) {
                // Top header bar
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = if (isExpanded) 28.dp else 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    tr(
                                        lang,
                                        "Passo ${step + 1} de ${ONBOARDING_STEPS.size} • ${ONBOARDING_STEPS[step].titlePt}",
                                        "Step ${step + 1} of ${ONBOARDING_STEPS.size} • ${ONBOARDING_STEPS[step].titleEn}",
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Navy900,
                                )
                                Text(
                                    tr(lang, ONBOARDING_STEPS[step].descPt, ONBOARDING_STEPS[step].descEn),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                listOf(AppLanguage.PT_AO, AppLanguage.PT_MZ, AppLanguage.EN).forEach { opt ->
                                    FilterChip(
                                        selected = lang == opt,
                                        onClick = { lang = opt },
                                        label = { Text(opt.label) },
                                    )
                                }
                                if (!isExpanded) {
                                    IconButton(onClick = onSignOut, enabled = !isSubmitting) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.Logout,
                                            contentDescription = tr(lang, "Sair", "Sign Out"),
                                            tint = Crimson700,
                                        )
                                    }
                                }
                            }
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(4.dp),
                            color = Gold500,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                }

                // Scrollable Step Canvas
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = if (isExpanded) 28.dp else 16.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        if (!errorMessage.isNullOrBlank()) {
                            Surface(
                                color = Crimson100,
                                border = BorderStroke(1.dp, Crimson700.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = errorMessage,
                                    color = Crimson700,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }

                        when (step) {
                            0 -> ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        tr(lang, "Dados do Restaurante", "Restaurant Details"),
                                        style = MaterialTheme.typography.headlineSmall,
                                    )
                                    Text(
                                        tr(lang, "Mercado / País *", "Operating Market / Country *"),
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        com.example.core.AppMarket.entries.forEach { mkt ->
                                            FilterChip(
                                                selected = selectedMarket == mkt,
                                                onClick = { applyMarketPreset(mkt) },
                                                label = { Text("${mkt.displayName(lang)} (${mkt.defaultCurrency})") },
                                                modifier = Modifier.testTag("onboarding_market_${mkt.code.lowercase()}"),
                                            )
                                        }
                                    }
                                    Text(
                                        "${selectedMarket.taxLabel} ${formatRateLabel(selectedMarket.defaultTaxRate)} • ${selectedMarket.taxIdLabel(lang)} (${selectedMarket.taxAuthority}) • ${selectedMarket.defaultTimezone}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    OutlinedTextField(
                                        value = businessName,
                                        onValueChange = { businessName = it; onClearError() },
                                        label = { Text(tr(lang, "Nome do Restaurante *", "Restaurant Name *")) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("onboarding_business_name"),
                                    )
                                    Text(
                                        tr(lang, "Tipo de Estabelecimento", "Business Type"),
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        BUSINESS_TYPES.forEach { (code, labels) ->
                                            FilterChip(
                                                selected = businessType == code,
                                                onClick = { businessType = code },
                                                label = { Text(tr(lang, labels.first, labels.second)) },
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = nif,
                                        onValueChange = { nif = it },
                                        label = {
                                            Text(
                                                "${selectedMarket.taxIdLabel(lang)} / ${tr(lang, "Identificação Fiscal (opcional)", "Tax Registration (optional)")}",
                                            )
                                        },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    OutlinedTextField(
                                        value = phone,
                                        onValueChange = { phone = it },
                                        label = { Text(tr(lang, "Telefone", "Phone")) },
                                        placeholder = { Text(selectedMarket.phonePlaceholder) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    OutlinedTextField(
                                        value = address,
                                        onValueChange = { address = it },
                                        label = { Text(tr(lang, "Morada Principal", "Main Address")) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }

                            1 -> ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        tr(lang, "Moeda, Fuso Horário & Impostos", "Currency, Timezone & Taxes"),
                                        style = MaterialTheme.typography.headlineSmall,
                                    )
                                    Text(tr(lang, "Moeda Padrão", "Default Currency"), style = MaterialTheme.typography.labelLarge)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        com.example.core.SUPPORTED_CURRENCIES.forEach { curr ->
                                            FilterChip(
                                                selected = currency == curr,
                                                onClick = { currency = curr },
                                                label = { Text(curr) },
                                            )
                                        }
                                    }
                                    Text(tr(lang, "Fuso Horário", "Timezone"), style = MaterialTheme.typography.labelLarge)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        TIMEZONE_OPTIONS.forEach { tz ->
                                            FilterChip(
                                                selected = timezone == tz,
                                                onClick = { timezone = tz },
                                                label = { Text(tz) },
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedTextField(
                                            value = taxRateText,
                                            onValueChange = { taxRateText = it },
                                            label = { Text("${selectedMarket.taxLabel} (%)") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                        )
                                        OutlinedTextField(
                                            value = serviceRateText,
                                            onValueChange = { serviceRateText = it },
                                            label = { Text(tr(lang, "Serviço (%)", "Service (%)")) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    OutlinedTextField(
                                        value = deliveryFeeText,
                                        onValueChange = { deliveryFeeText = it },
                                        label = { Text(tr(lang, "Taxa de Entrega ($currency)", "Delivery Fee ($currency)")) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    OutlinedTextField(
                                        value = promoCodes,
                                        onValueChange = { promoCodes = it },
                                        label = { Text(tr(lang, "Cupões (opcional, CODIGO:%)", "Promo Codes (optional, CODE:%)")) },
                                        placeholder = { Text("CODE:10") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }

                            2 -> ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        tr(lang, "Primeira Filial", "Primary Branch"),
                                        style = MaterialTheme.typography.headlineSmall,
                                    )
                                    Text(
                                        tr(
                                            lang,
                                            "Todos os pedidos, mesas, turnos e stock serão associados a esta filial.",
                                            "Orders, tables, cash shifts, and stock will be scoped to this branch.",
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    OutlinedTextField(
                                        value = branchName,
                                        onValueChange = { branchName = it; onClearError() },
                                        label = { Text(tr(lang, "Nome da Filial *", "Branch Name *")) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("onboarding_branch_name"),
                                    )
                                    OutlinedTextField(
                                        value = branchAddress,
                                        onValueChange = { branchAddress = it },
                                        label = { Text(tr(lang, "Morada da Filial", "Branch Address")) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    OutlinedTextField(
                                        value = branchPhone,
                                        onValueChange = { branchPhone = it },
                                        label = { Text(tr(lang, "Telefone", "Phone")) },
                                        placeholder = { Text(selectedMarket.phonePlaceholder) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    OutlinedTextField(
                                        value = branchHours,
                                        onValueChange = { branchHours = it },
                                        label = { Text(tr(lang, "Horário de Funcionamento", "Opening Hours")) },
                                        placeholder = { Text("09:00 - 22:00") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }

                            3 -> {
                                // Starter Tables (optional)
                                ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(tr(lang, "Mesas Iniciais (opcional)", "Starter Tables (optional)"), style = MaterialTheme.typography.titleLarge)
                                            StatusPill("${starterTables.size}", "slate")
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            OutlinedTextField(
                                                value = tblNumber,
                                                onValueChange = { tblNumber = it },
                                                label = { Text(tr(lang, "Nº", "No.")) },
                                                singleLine = true,
                                                modifier = Modifier.weight(0.9f),
                                            )
                                            OutlinedTextField(
                                                value = tblArea,
                                                onValueChange = { tblArea = it },
                                                label = { Text(tr(lang, "Área", "Area")) },
                                                singleLine = true,
                                                modifier = Modifier.weight(1.4f),
                                            )
                                            OutlinedTextField(
                                                value = tblCapacity,
                                                onValueChange = { tblCapacity = it },
                                                label = { Text(tr(lang, "Lug.", "Seats")) },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                singleLine = true,
                                                modifier = Modifier.weight(0.8f),
                                            )
                                        }
                                        val canAddTable = tblNumber.isNotBlank() && tblArea.isNotBlank() && (tblCapacity.toLongOrNull() ?: 0L) > 0L
                                        OutlinedButton(
                                            onClick = {
                                                val cap = tblCapacity.toLongOrNull() ?: 0L
                                                if (canAddTable) {
                                                    starterTables.add(
                                                        OnboardingTableDraft(
                                                            id = UUID.randomUUID().toString(),
                                                            number = tblNumber.trim(),
                                                            area = tblArea.trim(),
                                                            capacity = cap.coerceIn(1L, 40L),
                                                        ),
                                                    )
                                                    tblNumber = ""
                                                    tblCapacity = ""
                                                }
                                            },
                                            enabled = canAddTable,
                                            modifier = Modifier.fillMaxWidth().height(48.dp),
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(tr(lang, "Adicionar Mesa", "Add Table"))
                                        }
                                        starterTables.forEach { t ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text("${t.number} • ${t.area} • ${t.capacity}", style = MaterialTheme.typography.bodyMedium)
                                                IconButton(onClick = { starterTables.remove(t) }) {
                                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove table", tint = Crimson700)
                                                }
                                            }
                                        }
                                    }
                                }

                                // Starter Menu Items (optional)
                                ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(tr(lang, "Itens do Menu (opcional)", "Starter Menu Items (optional)"), style = MaterialTheme.typography.titleLarge)
                                            StatusPill("${starterProducts.size}", "slate")
                                        }
                                        OutlinedTextField(
                                            value = prodName,
                                            onValueChange = { prodName = it },
                                            label = { Text(tr(lang, "Nome do Prato/Bebida", "Dish/Drink Name")) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        OutlinedTextField(
                                            value = prodCategory,
                                            onValueChange = { prodCategory = it },
                                            label = { Text(tr(lang, "Categoria", "Category")) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            OutlinedTextField(
                                                value = prodPrice,
                                                onValueChange = { prodPrice = it },
                                                label = { Text(tr(lang, "Preço ($currency)", "Price ($currency)")) },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                singleLine = true,
                                                modifier = Modifier.weight(1f),
                                            )
                                            OutlinedTextField(
                                                value = prodCost,
                                                onValueChange = { prodCost = it },
                                                label = { Text(tr(lang, "Custo ($currency)", "Cost ($currency)")) },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                singleLine = true,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf("MAIN", "GRILL", "DRINKS", "BAKERY", "DESSERTS").forEach { st ->
                                                FilterChip(
                                                    selected = prodStation == st,
                                                    onClick = { prodStation = st },
                                                    label = { Text(st) },
                                                )
                                            }
                                        }
                                        val pPrice = prodPrice.replace(",", ".").toDoubleOrNull()
                                        val canAddProd = prodName.isNotBlank() && prodCategory.isNotBlank() && pPrice != null && pPrice >= 0.0
                                        OutlinedButton(
                                            onClick = {
                                                if (canAddProd) {
                                                    starterProducts.add(
                                                        OnboardingProductDraft(
                                                            id = UUID.randomUUID().toString(),
                                                            name = prodName.trim(),
                                                            category = prodCategory.trim(),
                                                            price = pPrice,
                                                            costPrice = (prodCost.replace(",", ".").toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                                            station = prodStation,
                                                        ),
                                                    )
                                                    prodName = ""
                                                    prodPrice = ""
                                                    prodCost = ""
                                                }
                                            },
                                            enabled = canAddProd,
                                            modifier = Modifier.fillMaxWidth().height(48.dp),
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(tr(lang, "Adicionar Produto", "Add Menu Item"))
                                        }
                                        starterProducts.forEach { p ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    "${p.name} • ${p.category} • ${formatCurrency(p.price, currency)}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    modifier = Modifier.weight(1f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                IconButton(onClick = { starterProducts.remove(p) }) {
                                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove product", tint = Crimson700)
                                                }
                                            }
                                        }
                                        Text(
                                            tr(
                                                lang,
                                                "Pode saltar este passo e configurar mesas e cardápio mais tarde.",
                                                "You can skip this step and add tables or menu items later.",
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }

                            4 -> {
                                ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Text(
                                            tr(lang, "Plano & Integração Marketplace", "Plan & Marketplace"),
                                            style = MaterialTheme.typography.headlineSmall,
                                        )
                                        val plans = listOf(
                                            "STARTER" to tr(lang, "POS básico • 1 filial • Relatórios essenciais", "Basic POS • 1 branch • Core reports"),
                                            "PROFESSIONAL" to tr(lang, "POS completo • KDS • Inventário • CRM", "Complete POS • KDS • Inventory • CRM"),
                                            "ENTERPRISE" to tr(lang, "Multi-filiais • BI & IA • API • RBAC", "Multi-branch • BI & AI • API • RBAC"),
                                        )
                                        plans.forEach { (code, desc) ->
                                            Surface(
                                                onClick = { selectedPlan = code },
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (selectedPlan == code) Navy900.copy(alpha = 0.06f) else Color.Transparent,
                                                border = BorderStroke(
                                                    width = if (selectedPlan == code) 2.dp else 1.dp,
                                                    color = if (selectedPlan == code) Navy900 else MaterialTheme.colorScheme.outlineVariant,
                                                ),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(14.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(code, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Navy900)
                                                        Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                    if (selectedPlan == code) {
                                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Emerald700)
                                                    }
                                                }
                                            }
                                        }
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(tr(lang, "Ativar PITAQUI Marketplace", "Enable PITAQUI Marketplace"), style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    tr(lang, "Publicar cardápio quando o webhook estiver ligado", "Publish menu once webhook is connected"),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Switch(checked = marketplaceEnabled, onCheckedChange = { marketplaceEnabled = it })
                                        }
                                    }
                                }

                                // Summary card
                                ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(tr(lang, "Resumo Final", "Launch Summary"), style = MaterialTheme.typography.titleLarge)
                                        SummaryRow(tr(lang, "Restaurante", "Restaurant"), businessName.trim())
                                        SummaryRow(tr(lang, "Filial Principal", "Primary Branch"), branchName.trim())
                                        SummaryRow(tr(lang, "Mercado", "Market"), "${selectedMarket.displayName(lang)} (${selectedMarket.code})")
                                        SummaryRow(tr(lang, "Moeda / Fuso", "Currency / TZ"), "$currency • $timezone")
                                        SummaryRow(
                                            "${selectedMarket.taxLabel} / ${tr(lang, "Serviço", "Service")}",
                                            "${formatRateLabel(taxRateVal ?: selectedMarket.defaultTaxRate)} / ${formatRateLabel(serviceRateVal ?: selectedMarket.defaultServiceChargeRate)}",
                                        )
                                        SummaryRow(tr(lang, "Mesas Iniciais", "Starter Tables"), "${starterTables.size}")
                                        SummaryRow(tr(lang, "Produtos Iniciais", "Starter Menu"), "${starterProducts.size}")
                                        SummaryRow(tr(lang, "Plano", "Plan"), selectedPlan)
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Action Bar
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (isExpanded) 28.dp else 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (step > 0) {
                                OutlinedButton(
                                    onClick = { onClearError(); step -= 1 },
                                    enabled = !isSubmitting,
                                    modifier = Modifier.height(52.dp),
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(tr(lang, "Voltar", "Back"))
                                }
                            }
                            Button(
                                onClick = {
                                    if (step < ONBOARDING_STEPS.lastIndex) {
                                        onClearError()
                                        step += 1
                                    } else {
                                        onComplete(buildSubmission())
                                    }
                                },
                                enabled = canAdvance && !isSubmitting,
                                colors = ButtonDefaults.buttonColors(containerColor = Navy900),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag(if (step < ONBOARDING_STEPS.lastIndex) "onboarding_next_button" else "onboarding_launch_button"),
                            ) {
                                if (isSubmitting) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(tr(lang, "A guardar na cloud...", "Saving to cloud..."), fontWeight = FontWeight.Bold)
                                } else if (step < ONBOARDING_STEPS.lastIndex) {
                                    Text(tr(lang, "Continuar", "Continue"), fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                } else {
                                    Icon(Icons.Rounded.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(tr(lang, "Lançar Restaurante", "Launch Restaurant"), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value.ifBlank { "—" },
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = Navy900,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
