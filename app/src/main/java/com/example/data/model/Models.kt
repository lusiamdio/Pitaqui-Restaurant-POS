package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class RestaurantProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val businessName: String = "",
    val businessType: String = "",
    val nif: String = "",
    val phone: String = "",
    val address: String = "",
    val countryCode: String = "AO",
    val currency: String = "AOA",
    val language: String = "pt-AO",
    val timezone: String = "Africa/Luanda",
    val plan: String = "ENTERPRISE",
    val marketplaceEnabled: Boolean = true,
    val seeded: Boolean = false,
    val onboardingCompleted: Boolean = true,
    val taxRate: Double = 14.0,
    val serviceChargeRate: Double = 5.0,
    val deliveryFee: Double = 1500.0,
    val promoCodes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Branch(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val address: String = "",
    val phone: String = "",
    val taxRate: Double = 14.0,
    val serviceChargeRate: Double = 5.0,
    val openingHours: String = "",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sku: String = "",
    val barcode: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "",
    val price: Double = 0.0,
    val costPrice: Double = 0.0,
    val taxRate: Double = 14.0,
    val station: String = "MAIN",
    val available: Boolean = true,
    val favorite: Boolean = false,
    val stockTracked: Boolean = true,
    val marketplacePublished: Boolean = true,
    val imageKey: String = "moamba",
    val recipeSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OrderRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderNumber: String = "",
    val idempotencyKey: String = "",
    val orderType: String = "DINE_IN",
    val status: String = "NEW",
    val paymentStatus: String = "PAID",
    val paymentMethod: String = "CASH",
    val tableId: String = "",
    val tableName: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val branchId: String = "",
    val cashierName: String = "",
    val station: String = "MAIN",
    val priority: String = "NORMAL",
    val itemsSummary: String = "",
    val itemCount: Long = 0L,
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val tax: Double = 0.0,
    val serviceCharge: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val costTotal: Double = 0.0,
    val total: Double = 0.0,
    val amountPaid: Double = 0.0,
    val changeDue: Double = 0.0,
    val notes: String = "",
    val syncState: String = "SYNCED",
    val billable: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DiningTable(
    @DocumentId val id: String = "",
    val userId: String = "",
    val number: String = "",
    val area: String = "",
    val capacity: Long = 4L,
    val status: String = "AVAILABLE",
    val waiterName: String = "",
    val activeOrderId: String = "",
    val activeTotal: Double = 0.0,
    val guestCount: Long = 0L,
    val branchId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class InventoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sku: String = "",
    val name: String = "",
    val category: String = "",
    val unit: String = "kg",
    val currentQty: Double = 0.0,
    val minQty: Double = 0.0,
    val maxQty: Double = 0.0,
    val unitCost: Double = 0.0,
    val expiryDate: String = "",
    val supplierName: String = "",
    val branchId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StockMovement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemId: String = "",
    val itemName: String = "",
    val movementType: String = "IN",
    val qtyDelta: Double = 0.0,
    val reason: String = "",
    val actorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Supplier(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val contactName: String = "",
    val phone: String = "",
    val email: String = "",
    val category: String = "",
    val balance: Double = 0.0,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PurchaseOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val poNumber: String = "",
    val supplierName: String = "",
    val itemsSummary: String = "",
    val totalAmount: Double = 0.0,
    val status: String = "DRAFT",
    val branchId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Customer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val loyaltyPoints: Long = 0L,
    val lifetimeValue: Double = 0.0,
    val ordersCount: Long = 0L,
    val segment: String = "NEW",
    val favoriteItem: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Employee(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val role: String = "CASHIER",
    val branchId: String = "",
    val phone: String = "",
    val active: Boolean = true,
    val clockedIn: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CashShift(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cashierName: String = "",
    val branchId: String = "",
    val openingCash: Double = 0.0,
    val expectedCash: Double = 0.0,
    val declaredCash: Double = 0.0,
    val discrepancy: Double = 0.0,
    val status: String = "OPEN",
    val notes: String = "",
    @ServerTimestamp val openedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Expense(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "",
    val amount: Double = 0.0,
    val branchId: String = "",
    val recordedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val actorName: String = "",
    val role: String = "",
    val action: String = "",
    val entity: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

// Client-only POS cart & UI helper models
data class CartLine(
    val lineId: String,
    val product: Product,
    val quantity: Int = 1,
    val sizeLabel: String = "",
    val extraPrice: Double = 0.0,
    val modifiers: List<String> = emptyList(),
    val note: String = "",
) {
    val unitPrice: Double get() = product.price + extraPrice
    val lineTotal: Double get() = unitPrice * quantity
    val lineCost: Double get() = product.costPrice * quantity
}

data class SuspendedCart(
    val id: String,
    val label: String,
    val orderType: String,
    val tableName: String,
    val items: List<CartLine>,
    val total: Double,
    val createdAtMillis: Long,
)

data class ReceiptData(
    val orderNumber: String,
    val businessName: String,
    val nif: String,
    val branchName: String,
    val cashierName: String,
    val orderType: String,
    val tableName: String,
    val itemsSummary: String,
    val subtotal: Double,
    val discount: Double,
    val tax: Double,
    val serviceCharge: Double,
    val deliveryFee: Double,
    val total: Double,
    val paymentMethod: String,
    val amountPaid: Double,
    val changeDue: Double,
    val offlineRecorded: Boolean,
    val timestampLabel: String,
    val taxRatePercent: Double = 14.0,
    val serviceChargeRatePercent: Double = 5.0,
    val customerName: String = "",
    val countryCode: String = "AO",
    val taxLabel: String = "IVA",
    val taxIdLabel: String = "NIF",
)

data class OnboardingTableDraft(
    val id: String,
    val number: String,
    val area: String,
    val capacity: Long,
)

data class OnboardingProductDraft(
    val id: String,
    val name: String,
    val category: String,
    val price: Double,
    val costPrice: Double,
    val station: String,
)

data class OnboardingSubmission(
    val businessName: String,
    val businessType: String,
    val nif: String,
    val phone: String,
    val address: String,
    val countryCode: String = "AO",
    val currency: String,
    val language: String,
    val timezone: String,
    val taxRate: Double,
    val serviceChargeRate: Double,
    val deliveryFee: Double,
    val promoCodes: String,
    val branchName: String,
    val branchAddress: String,
    val branchPhone: String,
    val branchHours: String,
    val plan: String,
    val marketplaceEnabled: Boolean,
    val starterTables: List<OnboardingTableDraft> = emptyList(),
    val starterProducts: List<OnboardingProductDraft> = emptyList(),
)

