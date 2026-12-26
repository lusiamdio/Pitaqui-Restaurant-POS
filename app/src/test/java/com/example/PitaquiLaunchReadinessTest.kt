package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.AppLanguage
import com.example.core.PricingConfig
import com.example.core.buildReceiptShareText
import com.example.core.buildStationSplits
import com.example.core.calculateCartTotals
import com.example.core.calculateExpectedShiftCash
import com.example.core.formatPromoCodes
import com.example.core.loyaltyPointsForTotal
import com.example.core.parsePromoCodes
import com.example.data.local.CachedProductEntity
import com.example.data.local.PendingTransactionEntity
import com.example.data.local.PitaquiLocalDatabase
import com.example.data.model.Branch
import com.example.data.model.CartLine
import com.example.data.model.CashShift
import com.example.data.model.OrderRecord
import com.example.data.model.Product
import com.example.data.model.ReceiptData
import com.example.data.model.RestaurantProfile
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PitaquiLaunchReadinessTest {

    private lateinit var db: PitaquiLocalDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            PitaquiLocalDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun parsePromoCodes_handlesMixedDelimitersAndClampsPercentages() {
        val parsed = parsePromoCodes(" pitaqui10:10 , VIP20=20 ; BADENTRY ; OVER:90 ; ZERO:0 ")
        assertEquals(3, parsed.size)
        assertEquals(10.0, parsed["PITAQUI10"]!!, 0.001)
        assertEquals(20.0, parsed["VIP20"]!!, 0.001)
        assertEquals(50.0, parsed["OVER"]!!, 0.001)
        assertEquals("PITAQUI10:10,VIP20:20,OVER:50", formatPromoCodes(parsed))
    }

    @Test
    fun calculateCartTotals_respectsDynamicRatesAndOrderTypes() {
        val dish = Product(id = "p1", name = "Mufete", price = 10000.0, costPrice = 4000.0, station = "GRILL")
        val lines = listOf(CartLine(lineId = "l1", product = dish, quantity = 2))

        val dineIn = calculateCartTotals(
            lines = lines,
            orderType = "DINE_IN",
            discountPercent = 10.0,
            taxRatePercent = 14.0,
            serviceChargeRatePercent = 5.0,
            deliveryFeeAmount = 2000.0,
        )
        // Subtotal 20000, Discount 2000, Taxable 18000, Tax 2520, Service 900, Delivery 0 => 21420
        assertEquals(20000.0, dineIn.subtotal, 0.01)
        assertEquals(2000.0, dineIn.discountAmount, 0.01)
        assertEquals(2520.0, dineIn.taxAmount, 0.01)
        assertEquals(900.0, dineIn.serviceCharge, 0.01)
        assertEquals(0.0, dineIn.deliveryFee, 0.01)
        assertEquals(21420.0, dineIn.total, 0.01)

        val delivery = calculateCartTotals(
            lines = lines,
            orderType = "DELIVERY",
            discountPercent = 0.0,
            taxRatePercent = 10.0,
            serviceChargeRatePercent = 5.0,
            deliveryFeeAmount = 2500.0,
        )
        // Subtotal 20000, Tax 2000, Service 0, Delivery 2500 => 24500
        assertEquals(0.0, delivery.serviceCharge, 0.01)
        assertEquals(2500.0, delivery.deliveryFee, 0.01)
        assertEquals(24500.0, delivery.total, 0.01)
    }

    @Test
    fun pricingConfig_prefersBranchRatesOverProfile() {
        val profile = RestaurantProfile(taxRate = 14.0, serviceChargeRate = 5.0, deliveryFee = 1800.0, promoCodes = "LUANDA10:10")
        val branch = Branch(id = "b2", name = "Talatona", taxRate = 7.0, serviceChargeRate = 3.0)
        val cfg = PricingConfig.from(profile, branch)
        assertEquals(7.0, cfg.taxRate, 0.001)
        assertEquals(3.0, cfg.serviceChargeRate, 0.001)
        assertEquals(1800.0, cfg.deliveryFee, 0.001)
        assertEquals(10.0, cfg.promoCodes["LUANDA10"]!!, 0.001)
    }

    @Test
    fun buildStationSplits_separatesMultiStationCartAndBillsOnlyOnce() {
        val grill = Product(id = "g1", name = "Picanha", station = "GRILL", price = 15000.0)
        val drink = Product(id = "d1", name = "Sumo Múcua", station = "DRINKS", price = 2500.0)
        val splits = buildStationSplits(
            lines = listOf(
                CartLine("1", grill, quantity = 1),
                CartLine("2", drink, quantity = 2),
            ),
            baseOrderNumber = "PTQ-5001",
            baseIdempotencyKey = "ord_5001",
        )
        assertEquals(2, splits.size)
        assertEquals(1, splits.count { it.billable })
        assertEquals("GRILL", splits[0].station)
        assertEquals("PTQ-5001-GR", splits[0].orderNumber)
        assertTrue(splits[0].billable)
        assertEquals("DRINKS", splits[1].station)
        assertEquals("PTQ-5001-DR", splits[1].orderNumber)
        assertFalse(splits[1].billable)
    }

    @Test
    fun calculateExpectedShiftCash_scopesByBranchTimeMethodAndBillable() {
        val openedAt = Timestamp(1000L, 0)
        val shift = CashShift(
            id = "s1",
            branchId = "branch_ilha",
            openingCash = 50000.0,
            openedAt = openedAt,
        )
        val orders = listOf(
            // Should count: CASH + PAID + branch_ilha + after openedAt + billable
            OrderRecord(paymentMethod = "CASH", paymentStatus = "PAID", status = "COMPLETED", branchId = "branch_ilha", total = 12000.0, billable = true, createdAt = Timestamp(1200L, 0)),
            // Exclude: different branch
            OrderRecord(paymentMethod = "CASH", paymentStatus = "PAID", status = "COMPLETED", branchId = "branch_talatona", total = 9000.0, billable = true, createdAt = Timestamp(1300L, 0)),
            // Exclude: before shift openedAt
            OrderRecord(paymentMethod = "CASH", paymentStatus = "PAID", status = "COMPLETED", branchId = "branch_ilha", total = 8000.0, billable = true, createdAt = Timestamp(900L, 0)),
            // Exclude: Multicaixa (not cash)
            OrderRecord(paymentMethod = "MULTICAIXA", paymentStatus = "PAID", status = "COMPLETED", branchId = "branch_ilha", total = 15000.0, billable = true, createdAt = Timestamp(1400L, 0)),
            // Exclude: refunded/cancelled
            OrderRecord(paymentMethod = "CASH", paymentStatus = "REFUNDED", status = "CANCELLED", branchId = "branch_ilha", total = 7000.0, billable = true, createdAt = Timestamp(1500L, 0)),
            // Exclude: secondary non-billable KDS ticket
            OrderRecord(paymentMethod = "CASH", paymentStatus = "PAID", status = "READY", branchId = "branch_ilha", total = 5000.0, billable = false, createdAt = Timestamp(1600L, 0)),
        )
        assertEquals(62000.0, calculateExpectedShiftCash(shift, orders), 0.01)
    }

    @Test
    fun loyaltyPointsForTotal_awardsExpectedPoints() {
        assertEquals(0L, loyaltyPointsForTotal(0.0))
        assertEquals(1L, loyaltyPointsForTotal(500.0))
        assertEquals(10L, loyaltyPointsForTotal(9800.0))
    }

    @Test
    fun roomOfflineDb_isolatesAccountsByUserIdAndDeduplicatesPendingOrders() = runTest {
        val dao = db.offlineDao()
        dao.upsertProducts(
            listOf(
                CachedProductEntity(
                    id = "pA", userId = "userA", name = "Muamba", sku = "A1", category = "Trad",
                    price = 9000.0, costPrice = 3000.0, taxRate = 14.0, station = "MAIN",
                    available = true, favorite = true, imageKey = "moamba", description = "",
                    recipeSummary = "", marketplacePublished = true, cachedAtMillis = 1L,
                ),
                CachedProductEntity(
                    id = "pB", userId = "userB", name = "Calulu", sku = "B1", category = "Trad",
                    price = 8000.0, costPrice = 2500.0, taxRate = 14.0, station = "MAIN",
                    available = true, favorite = false, imageKey = "moamba", description = "",
                    recipeSummary = "", marketplacePublished = true, cachedAtMillis = 1L,
                ),
            ),
        )

        val userAProducts = dao.observeCachedProducts("userA").first()
        val userBProducts = dao.observeCachedProducts("userB").first()
        assertEquals(listOf("Muamba"), userAProducts.map { it.name })
        assertEquals(listOf("Calulu"), userBProducts.map { it.name })

        val tx = PendingTransactionEntity(
            idempotencyKey = "idem_1",
            userId = "userA",
            orderNumber = "PTQ-1",
            orderType = "DINE_IN",
            paymentMethod = "CASH",
            tableId = "",
            tableName = "M01",
            customerName = "",
            customerPhone = "",
            branchId = "b1",
            cashierName = "Ana",
            station = "MAIN",
            itemsSummary = "1x Muamba",
            itemCount = 1L,
            subtotal = 9000.0,
            discount = 0.0,
            tax = 1260.0,
            serviceCharge = 450.0,
            deliveryFee = 0.0,
            costTotal = 3000.0,
            total = 10710.0,
            amountPaid = 11000.0,
            changeDue = 290.0,
            notes = "",
            syncStatus = "PENDING",
            billable = true,
            createdAtMillis = 100L,
        )
        val firstInsert = dao.insertPendingTransaction(tx)
        val duplicateInsert = dao.insertPendingTransaction(tx)
        assertTrue(firstInsert > 0L)
        assertEquals(-1L, duplicateInsert)

        assertEquals(1, dao.getUnsyncedTransactions("userA").size)
        assertEquals(0, dao.getUnsyncedTransactions("userB").size)
    }

    @Test
    fun buildReceiptShareText_includesDynamicTaxCustomerAndOfflineNotice() {
        val receipt = ReceiptData(
            orderNumber = "PTQ-9001",
            businessName = "Pitaqui Ilha",
            nif = "5417208934",
            branchName = "Ilha Sede",
            cashierName = "Ana",
            orderType = "DINE_IN",
            tableName = "M02",
            itemsSummary = "2x Mufete",
            subtotal = 20000.0,
            discount = 0.0,
            tax = 1400.0,
            serviceCharge = 600.0,
            deliveryFee = 0.0,
            total = 22000.0,
            paymentMethod = "CASH",
            amountPaid = 25000.0,
            changeDue = 3000.0,
            offlineRecorded = true,
            timestampLabel = "25/12/2026 14:30",
            taxRatePercent = 7.0,
            serviceChargeRatePercent = 3.0,
            customerName = "Isabel Fernandes",
        )
        val text = buildReceiptShareText(receipt, "AOA", AppLanguage.PT_AO)
        assertTrue(text.contains("PITAQUI ILHA"))
        assertTrue(text.contains("5417208934"))
        assertTrue(text.contains("IVA (7%)"))
        assertTrue(text.contains("Isabel Fernandes"))
        assertTrue(text.contains("OFFLINE"))
    }

    @Test
    fun markets_angolaSouthAfricaMozambique_formatCurrencyTaxLoyaltyAndReceiptsCorrectly() {
        val ao = com.example.core.AppMarket.fromCode("AO")
        val za = com.example.core.AppMarket.fromCode("ZA")
        val mz = com.example.core.AppMarket.fromCode("MZ")

        assertEquals("AOA", ao.defaultCurrency)
        assertEquals(14.0, ao.defaultTaxRate, 0.001)
        assertEquals("NIF", ao.taxIdLabel(AppLanguage.PT_AO))
        assertTrue(ao.paymentMethods.any { it.code == "MULTICAIXA" })

        assertEquals("ZAR", za.defaultCurrency)
        assertEquals(15.0, za.defaultTaxRate, 0.001)
        assertEquals("VAT", za.taxLabel)
        assertEquals("VAT No.", za.taxIdLabel(AppLanguage.EN))
        assertEquals("Africa/Johannesburg", za.defaultTimezone)
        assertTrue(za.paymentMethods.any { it.code == "SNAPSCAN" })
        assertTrue(za.paymentMethods.any { it.code == "EFT" })

        assertEquals("MZN", mz.defaultCurrency)
        assertEquals(16.0, mz.defaultTaxRate, 0.001)
        assertEquals("IVA", mz.taxLabel)
        assertEquals("NUIT", mz.taxIdLabel(AppLanguage.PT_MZ))
        assertEquals("Africa/Maputo", mz.defaultTimezone)
        assertTrue(mz.paymentMethods.any { it.code == "MPESA" })
        assertTrue(mz.paymentMethods.any { it.code == "EMOLA" })

        assertEquals("R 1,250.50", com.example.core.formatCurrency(1250.5, "ZAR"))
        assertEquals("1 250,50 MT", com.example.core.formatCurrency(1250.5, "MZN"))
        assertEquals("1 250,50 Kz", com.example.core.formatCurrency(1250.5, "AOA"))

        assertEquals(10L, loyaltyPointsForTotal(200.0, "ZAR"))
        assertEquals(10L, loyaltyPointsForTotal(1000.0, "MZN"))
        assertEquals(10L, loyaltyPointsForTotal(10000.0, "AOA"))

        val zaReceipt = ReceiptData(
            orderNumber = "PTQ-2001",
            businessName = "Cape Grill",
            nif = "4123456789",
            branchName = "V&A Waterfront",
            cashierName = "Thabo",
            orderType = "DINE_IN",
            tableName = "T04",
            itemsSummary = "1x Boerewors",
            subtotal = 200.0,
            discount = 0.0,
            tax = 30.0,
            serviceCharge = 20.0,
            deliveryFee = 0.0,
            total = 250.0,
            paymentMethod = "SNAPSCAN",
            amountPaid = 250.0,
            changeDue = 0.0,
            offlineRecorded = false,
            timestampLabel = "26/12/2026 15:40",
            taxRatePercent = 15.0,
            serviceChargeRatePercent = 10.0,
            countryCode = "ZA",
            taxLabel = "VAT",
            taxIdLabel = "VAT No.",
        )
        val zaText = buildReceiptShareText(zaReceipt, "ZAR", AppLanguage.EN)
        assertTrue(zaText.contains("VAT No.: 4123456789"))
        assertTrue(zaText.contains("VAT (15%)"))
        assertTrue(zaText.contains("SnapScan"))
        assertTrue(zaText.contains("R 250.00"))

        val mzReceipt = zaReceipt.copy(
            businessName = "Maputo Mar",
            taxRatePercent = 16.0,
            paymentMethod = "MPESA",
            countryCode = "MZ",
            taxLabel = "IVA",
            taxIdLabel = "NUIT",
        )
        val mzText = buildReceiptShareText(mzReceipt, "MZN", AppLanguage.PT_MZ)
        assertTrue(mzText.contains("NUIT: 4123456789"))
        assertTrue(mzText.contains("IVA (16%)"))
        assertTrue(mzText.contains("M-Pesa"))
        assertTrue(mzText.contains("250,00 MT"))
    }
}

