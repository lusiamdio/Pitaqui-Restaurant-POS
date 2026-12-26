package com.example.core

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

enum class AppLanguage(val code: String, val label: String) {
    PT_AO("pt-AO", "PT-AO"),
    PT_MZ("pt-MZ", "PT-MZ"),
    EN("en", "EN");

    val isPortuguese: Boolean
        get() = this == PT_AO || this == PT_MZ

    fun next(): AppLanguage = when (this) {
        PT_AO -> PT_MZ
        PT_MZ -> EN
        EN -> PT_AO
    }

    companion object {
        fun fromCode(code: String?): AppLanguage = when (code) {
            "pt-MZ" -> PT_MZ
            "en" -> EN
            else -> PT_AO
        }
    }
}

data class MarketPaymentMethod(
    val code: String,
    val labelPt: String,
    val labelEn: String,
) {
    fun label(lang: AppLanguage): String = if (lang.isPortuguese) labelPt else labelEn
}

enum class AppMarket(
    val code: String,
    val displayPt: String,
    val displayEn: String,
    val defaultCurrency: String,
    val defaultLanguage: AppLanguage,
    val defaultTimezone: String,
    val taxLabel: String,
    val defaultTaxRate: Double,
    val taxIdLabelPt: String,
    val taxIdLabelEn: String,
    val taxAuthority: String,
    val defaultServiceChargeRate: Double,
    val phonePlaceholder: String,
    val loyaltyUnitAmount: Double,
    val defaultPaymentMethod: String,
    val paymentMethods: List<MarketPaymentMethod>,
) {
    AO(
        code = "AO",
        displayPt = "Angola",
        displayEn = "Angola",
        defaultCurrency = "AOA",
        defaultLanguage = AppLanguage.PT_AO,
        defaultTimezone = "Africa/Luanda",
        taxLabel = "IVA",
        defaultTaxRate = 14.0,
        taxIdLabelPt = "NIF",
        taxIdLabelEn = "NIF",
        taxAuthority = "AGT",
        defaultServiceChargeRate = 5.0,
        phonePlaceholder = "+244 ...",
        loyaltyUnitAmount = 1000.0,
        defaultPaymentMethod = "MULTICAIXA",
        paymentMethods = listOf(
            MarketPaymentMethod("CASH", "Numerário", "Cash"),
            MarketPaymentMethod("MULTICAIXA", "Multicaixa", "Multicaixa"),
            MarketPaymentMethod("CARD", "Cartão / TPA", "Card / POS"),
            MarketPaymentMethod("TRANSFER", "Transf.", "Transfer"),
            MarketPaymentMethod("SPLIT", "Dividido", "Split"),
        ),
    ),
    ZA(
        code = "ZA",
        displayPt = "África do Sul",
        displayEn = "South Africa",
        defaultCurrency = "ZAR",
        defaultLanguage = AppLanguage.EN,
        defaultTimezone = "Africa/Johannesburg",
        taxLabel = "VAT",
        defaultTaxRate = 15.0,
        taxIdLabelPt = "VAT No.",
        taxIdLabelEn = "VAT No.",
        taxAuthority = "SARS",
        defaultServiceChargeRate = 10.0,
        phonePlaceholder = "+27 ...",
        loyaltyUnitAmount = 20.0,
        defaultPaymentMethod = "CARD",
        paymentMethods = listOf(
            MarketPaymentMethod("CASH", "Numerário", "Cash"),
            MarketPaymentMethod("CARD", "Cartão / Tap", "Card / Tap"),
            MarketPaymentMethod("SNAPSCAN", "SnapScan", "SnapScan"),
            MarketPaymentMethod("EFT", "EFT Imediato", "Instant EFT"),
            MarketPaymentMethod("SPLIT", "Dividido", "Split"),
        ),
    ),
    MZ(
        code = "MZ",
        displayPt = "Moçambique",
        displayEn = "Mozambique",
        defaultCurrency = "MZN",
        defaultLanguage = AppLanguage.PT_MZ,
        defaultTimezone = "Africa/Maputo",
        taxLabel = "IVA",
        defaultTaxRate = 16.0,
        taxIdLabelPt = "NUIT",
        taxIdLabelEn = "NUIT",
        taxAuthority = "AT",
        defaultServiceChargeRate = 5.0,
        phonePlaceholder = "+258 ...",
        loyaltyUnitAmount = 100.0,
        defaultPaymentMethod = "MPESA",
        paymentMethods = listOf(
            MarketPaymentMethod("CASH", "Numerário", "Cash"),
            MarketPaymentMethod("MPESA", "M-Pesa", "M-Pesa"),
            MarketPaymentMethod("EMOLA", "e-Mola", "e-Mola"),
            MarketPaymentMethod("CARD", "Cartão / POS", "Card / POS"),
            MarketPaymentMethod("TRANSFER", "Transf.", "Transfer"),
            MarketPaymentMethod("SPLIT", "Dividido", "Split"),
        ),
    );

    fun displayName(lang: AppLanguage): String = if (lang.isPortuguese) displayPt else displayEn
    fun taxIdLabel(lang: AppLanguage): String = if (lang.isPortuguese) taxIdLabelPt else taxIdLabelEn

    companion object {
        fun fromCode(code: String?): AppMarket = when (code?.uppercase(Locale.US)) {
            "ZA" -> ZA
            "MZ" -> MZ
            else -> AO
        }

        fun fromCurrency(currency: String?): AppMarket = when (currency?.uppercase(Locale.US)) {
            "ZAR" -> ZA
            "MZN" -> MZ
            else -> AO
        }

        fun resolve(
            countryCode: String?,
            currency: String? = null,
            timezone: String? = null,
        ): AppMarket = when (countryCode?.uppercase(Locale.US)) {
            "ZA" -> ZA
            "MZ" -> MZ
            "AO" -> AO
            else -> when {
                currency?.uppercase(Locale.US) == "ZAR" || timezone == "Africa/Johannesburg" -> ZA
                currency?.uppercase(Locale.US) == "MZN" || timezone == "Africa/Maputo" -> MZ
                else -> AO
            }
        }
    }
}

val SUPPORTED_CURRENCIES = listOf("AOA", "ZAR", "MZN", "USD", "EUR")

val SUPPORTED_TIMEZONES = listOf(
    "Africa/Luanda",
    "Africa/Johannesburg",
    "Africa/Maputo",
    "Europe/Lisbon",
    "UTC",
)

fun formatPaymentMethodLabel(code: String, lang: AppLanguage): String = when (code.uppercase(Locale.US)) {
    "CASH" -> tr(lang, "Numerário", "Cash")
    "MULTICAIXA" -> "Multicaixa"
    "MPESA" -> "M-Pesa"
    "EMOLA" -> "e-Mola"
    "SNAPSCAN" -> "SnapScan"
    "EFT" -> tr(lang, "EFT Imediato", "Instant EFT")
    "CARD" -> tr(lang, "Cartão", "Card")
    "TRANSFER" -> tr(lang, "Transf.", "Transfer")
    "SPLIT" -> tr(lang, "Dividido", "Split")
    "GIFT_CARD" -> tr(lang, "Voucher", "Gift Card")
    else -> code
}

enum class StaffRole(
    val displayPt: String,
    val displayEn: String,
    val canRefund: Boolean,
    val canDiscount: Boolean,
    val canManageMenu: Boolean,
    val canManageInventory: Boolean,
    val canApprovePO: Boolean,
    val canViewFinance: Boolean,
    val canAccessAdmin: Boolean,
) {
    SUPER_ADMIN("Super Admin", "Super Admin", true, true, true, true, true, true, true),
    OWNER("Proprietário", "Owner", true, true, true, true, true, true, false),
    GENERAL_MANAGER("Gerente Geral", "General Manager", true, true, true, true, true, true, false),
    BRANCH_MANAGER("Gerente de Filial", "Branch Manager", true, true, true, true, true, false, false),
    CASHIER("Caixa", "Cashier", false, true, false, false, false, false, false),
    WAITER("Empregado de Mesa", "Waiter", false, false, false, false, false, false, false),
    KITCHEN("Equipa de Cozinha", "Kitchen Staff", false, false, false, false, false, false, false),
    INVENTORY("Gestor de Stock", "Inventory Manager", false, false, false, true, true, false, false),
    ACCOUNTANT("Contabilista", "Accountant", false, false, false, false, false, true, false);

    fun label(lang: AppLanguage): String = if (lang.isPortuguese) displayPt else displayEn
}

fun formatCurrency(amount: Double, currencyCode: String = "AOA"): String {
    val useCommaDecimal = currencyCode in setOf("AOA", "MZN", "EUR")
    val symbols = if (useCommaDecimal) {
        DecimalFormatSymbols(Locale("pt", "AO")).apply {
            groupingSeparator = ' '
            decimalSeparator = ','
        }
    } else {
        DecimalFormatSymbols(Locale.US).apply {
            groupingSeparator = ','
            decimalSeparator = '.'
        }
    }
    val formatter = DecimalFormat("#,##0.00", symbols)
    val value = formatter.format(amount)
    return when (currencyCode) {
        "AOA" -> "$value Kz"
        "MZN" -> "$value MT"
        "ZAR" -> "R $value"
        "USD" -> "$$value"
        "EUR" -> "$value €"
        else -> "$value $currencyCode"
    }
}

fun tr(lang: AppLanguage, pt: String, en: String): String =
    if (lang.isPortuguese) pt else en
