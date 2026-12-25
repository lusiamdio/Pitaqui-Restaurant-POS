package com.example.core

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

enum class AppLanguage(val code: String, val label: String) {
    PT_AO("pt-AO", "PT-AO"),
    EN("en", "EN"),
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

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.PT_AO) displayPt else displayEn
}

fun formatCurrency(amount: Double, currencyCode: String = "AOA"): String {
    val symbols = DecimalFormatSymbols(Locale("pt", "AO")).apply {
        groupingSeparator = ' '
        decimalSeparator = ','
    }
    val formatter = DecimalFormat("#,##0.00", symbols)
    val value = formatter.format(amount)
    return when (currencyCode) {
        "AOA" -> "$value Kz"
        "USD" -> "$$value"
        "ZAR" -> "R $value"
        "EUR" -> "$value €"
        else -> "$value $currencyCode"
    }
}

fun tr(lang: AppLanguage, pt: String, en: String): String =
    if (lang == AppLanguage.PT_AO) pt else en
