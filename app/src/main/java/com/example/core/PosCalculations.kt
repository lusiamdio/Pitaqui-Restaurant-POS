package com.example.core

import com.example.data.model.Branch
import com.example.data.model.CartLine
import com.example.data.model.CashShift
import com.example.data.model.OrderRecord
import com.example.data.model.RestaurantProfile
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToLong

const val DEFAULT_TAX_RATE = 14.0
const val DEFAULT_SERVICE_CHARGE_RATE = 5.0
const val DEFAULT_DELIVERY_FEE = 1500.0
const val DEFAULT_PROMO_CODES = ""

data class PricingConfig(
    val taxRate: Double = DEFAULT_TAX_RATE,
    val serviceChargeRate: Double = DEFAULT_SERVICE_CHARGE_RATE,
    val deliveryFee: Double = DEFAULT_DELIVERY_FEE,
    val promoCodesRaw: String = DEFAULT_PROMO_CODES,
) {
    val promoCodes: Map<String, Double>
        get() = parsePromoCodes(promoCodesRaw)

    companion object {
        fun from(profile: RestaurantProfile?, activeBranch: Branch?): PricingConfig {
            val baseTax = activeBranch?.taxRate?.takeIf { it >= 0.0 }
                ?: profile?.taxRate?.takeIf { it >= 0.0 }
                ?: DEFAULT_TAX_RATE
            val baseService = activeBranch?.serviceChargeRate?.takeIf { it >= 0.0 }
                ?: profile?.serviceChargeRate?.takeIf { it >= 0.0 }
                ?: DEFAULT_SERVICE_CHARGE_RATE
            val baseDelivery = profile?.deliveryFee?.takeIf { it >= 0.0 } ?: DEFAULT_DELIVERY_FEE
            val rawPromos = profile?.promoCodes.orEmpty()
            return PricingConfig(
                taxRate = baseTax.coerceIn(0.0, 50.0),
                serviceChargeRate = baseService.coerceIn(0.0, 30.0),
                deliveryFee = baseDelivery.coerceAtLeast(0.0),
                promoCodesRaw = rawPromos,
            )
        }
    }
}

data class CartTotals(
    val subtotal: Double,
    val costTotal: Double,
    val discountAmount: Double,
    val taxableBase: Double,
    val taxAmount: Double,
    val serviceCharge: Double,
    val deliveryFee: Double,
    val total: Double,
)

/**
 * Parses promo codes stored as "CODE:PERCENT,CODE2:PERCENT2".
 * Invalid entries are skipped safely; percentages are clamped to 0..50%.
 */
fun parsePromoCodes(raw: String): Map<String, Double> {
    if (raw.isBlank()) return emptyMap()
    val map = linkedMapOf<String, Double>()
    raw.split(',', ';', '\n').forEach { entry ->
        val parts = entry.split(':', '=')
        if (parts.size == 2) {
            val code = parts[0].trim().uppercase(Locale.US)
            val pct = parts[1].trim().replace(',', '.').toDoubleOrNull()
            if (code.isNotEmpty() && pct != null && pct > 0.0) {
                map[code] = pct.coerceIn(0.0, 50.0)
            }
        }
    }
    return map
}

fun formatPromoCodes(codes: Map<String, Double>): String =
    codes.entries.joinToString(",") { (code, pct) ->
        val formatted = if (pct % 1.0 == 0.0) pct.toInt().toString() else String.format(Locale.US, "%.1f", pct)
        "${code.trim().uppercase(Locale.US)}:$formatted"
    }

fun calculateCartTotals(
    lines: List<CartLine>,
    orderType: String,
    discountPercent: Double,
    taxRatePercent: Double,
    serviceChargeRatePercent: Double,
    deliveryFeeAmount: Double,
): CartTotals {
    val subtotal = lines.sumOf { it.lineTotal }.coerceAtLeast(0.0)
    val costTotal = lines.sumOf { it.lineCost }.coerceAtLeast(0.0)
    val clampedDiscountPct = discountPercent.coerceIn(0.0, 50.0)
    val discountAmount = subtotal * (clampedDiscountPct / 100.0)
    val taxableBase = (subtotal - discountAmount).coerceAtLeast(0.0)
    val taxAmount = taxableBase * (taxRatePercent.coerceAtLeast(0.0) / 100.0)
    val serviceCharge = if (orderType == "DINE_IN") {
        taxableBase * (serviceChargeRatePercent.coerceAtLeast(0.0) / 100.0)
    } else {
        0.0
    }
    val deliveryFee = if (orderType == "DELIVERY" && lines.isNotEmpty()) {
        deliveryFeeAmount.coerceAtLeast(0.0)
    } else {
        0.0
    }
    val total = (taxableBase + taxAmount + serviceCharge + deliveryFee).coerceAtLeast(0.0)
    return CartTotals(
        subtotal = subtotal,
        costTotal = costTotal,
        discountAmount = discountAmount,
        taxableBase = taxableBase,
        taxAmount = taxAmount,
        serviceCharge = serviceCharge,
        deliveryFee = deliveryFee,
        total = total,
    )
}

/**
 * Calculates expected drawer cash for a specific shift by scoping to:
 * - CASH + PAID + non-cancelled + billable (avoiding double counting multi-station KDS splits)
 * - matching branch (when shift.branchId is specified)
 * - created at or after shift.openedAt (when openedAt is known)
 */
fun calculateExpectedShiftCash(shift: CashShift, orders: List<OrderRecord>): Double {
    val shiftStartSec = shift.openedAt?.seconds
    val cashSales = orders.filter { order ->
        val matchesMethod = order.paymentMethod == "CASH" &&
            order.paymentStatus == "PAID" &&
            order.status != "CANCELLED" &&
            order.billable
        val matchesBranch = shift.branchId.isBlank() || order.branchId.isBlank() || order.branchId == shift.branchId
        val orderSec = order.createdAt?.seconds
        val matchesTime = shiftStartSec == null || orderSec == null || orderSec >= shiftStartSec
        matchesMethod && matchesBranch && matchesTime
    }.sumOf { it.total }
    return (shift.openingCash + cashSales).coerceAtLeast(0.0)
}

/**
 * Awards 1 loyalty point per market unit spent (1,000 AOA, 20 ZAR, or 100 MZN; minimum 1 point for positive orders).
 */
fun loyaltyPointsForTotal(total: Double, currencyCode: String = "AOA"): Long {
    if (total <= 0.0) return 0L
    val unit = AppMarket.fromCurrency(currencyCode).loyaltyUnitAmount.coerceAtLeast(1.0)
    return max(1L, (total / unit).roundToLong())
}

fun formatRateLabel(rate: Double): String =
    if (rate % 1.0 == 0.0) "${rate.toInt()}%" else String.format(Locale.US, "%.1f%%", rate)

/**
 * Groups cart lines by KDS station so multi-station orders fan out cleanly to Grill, Main, Drinks, etc.
 */
data class StationTicketSplit(
    val station: String,
    val lines: List<CartLine>,
    val itemsSummary: String,
    val itemCount: Long,
    val orderNumber: String,
    val idempotencyKey: String,
    val billable: Boolean,
)

fun buildStationSplits(
    lines: List<CartLine>,
    baseOrderNumber: String,
    baseIdempotencyKey: String,
): List<StationTicketSplit> {
    if (lines.isEmpty()) return emptyList()
    val grouped = lines.groupBy { it.product.station.ifBlank { "MAIN" } }
    if (grouped.size == 1) {
        val (station, stationLines) = grouped.entries.first()
        return listOf(
            StationTicketSplit(
                station = station,
                lines = stationLines,
                itemsSummary = formatLinesSummary(stationLines),
                itemCount = stationLines.sumOf { it.quantity }.toLong(),
                orderNumber = baseOrderNumber,
                idempotencyKey = baseIdempotencyKey,
                billable = true,
            ),
        )
    }
    return grouped.entries.mapIndexed { idx, (station, stationLines) ->
        val suffix = station.take(2).uppercase(Locale.US)
        StationTicketSplit(
            station = station,
            lines = stationLines,
            itemsSummary = formatLinesSummary(stationLines),
            itemCount = stationLines.sumOf { it.quantity }.toLong(),
            orderNumber = "$baseOrderNumber-$suffix",
            idempotencyKey = "${baseIdempotencyKey}_${station.lowercase(Locale.US)}",
            billable = idx == 0,
        )
    }
}

fun formatLinesSummary(lines: List<CartLine>): String =
    lines.joinToString(", ") { line ->
        val mods = if (line.modifiers.isNotEmpty()) " (${line.modifiers.joinToString("+")})" else ""
        "${line.quantity}x ${line.product.name}$mods"
    }.take(580)
