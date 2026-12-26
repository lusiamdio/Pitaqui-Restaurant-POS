package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppLanguage
import com.example.core.formatCurrency
import com.example.core.formatPaymentMethodLabel
import com.example.core.formatRateLabel
import com.example.core.printReceiptPdf
import com.example.core.shareReceiptText
import com.example.core.tr
import com.example.data.model.ReceiptData
import com.example.ui.theme.Amber100
import com.example.ui.theme.Amber700
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.Crimson100
import com.example.ui.theme.Crimson700
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Gold500
import com.example.ui.theme.Indigo100
import com.example.ui.theme.Indigo700
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.Navy900
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate700

fun dishDrawableRes(imageKey: String): Int = when (imageKey.lowercase()) {
    "grill" -> R.drawable.img_dish_grill
    "drink" -> R.drawable.img_dish_drink
    else -> R.drawable.img_dish_moamba
}

@Composable
fun AsyncLocalDrawable(
    resId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val preview = if (LocalInspectionMode.current) painterResource(resId) else null
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = preview,
        error = preview,
        modifier = modifier,
        contentScale = contentScale,
    )
}

@Composable
fun ExecutiveCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        content()
    }
}

@Composable
fun KpiMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color = Gold500,
    modifier: Modifier = Modifier,
) {
    ExecutiveCard(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    tone: String = "slate",
) {
    val (bg, fg) = when (tone) {
        "emerald", "PAID", "READY", "COMPLETED", "AVAILABLE", "ACTIVE", "RECEIVED", "VIP", "SYNCED" ->
            Emerald100 to Emerald700
        "amber", "PREPARING", "PENDING", "PARTIAL", "RESERVED", "AWAITING_FOOD", "AWAITING_PAYMENT", "DRAFT", "HIGH", "REGULAR" ->
            Amber100 to Amber700
        "crimson", "CANCELLED", "REFUNDED", "RUSH", "PAUSED", "LOW" ->
            Crimson100 to Crimson700
        "indigo", "NEW", "ACCEPTED", "OCCUPIED", "APPROVED", "ORDERED", "MARKETPLACE", "DINE_IN" ->
            Indigo100 to Indigo700
        else -> Slate100 to Slate700
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
fun ConnectivityBadge(
    isOnline: Boolean,
    pendingCount: Int,
    onSyncClick: () -> Unit,
    lang: AppLanguage,
) {
    Surface(
        onClick = onSyncClick,
        shape = RoundedCornerShape(999.dp),
        color = if (isOnline) Emerald100 else Amber100,
        modifier = Modifier.testTag("connectivity_sync_badge"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = when {
                    pendingCount > 0 -> Icons.Rounded.Sync
                    isOnline -> Icons.Rounded.CloudDone
                    else -> Icons.Rounded.CloudOff
                },
                contentDescription = tr(lang, "Estado de ligação", "Connection status"),
                tint = if (isOnline) Emerald700 else Amber700,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = when {
                    pendingCount > 0 -> "$pendingCount ${tr(lang, "pendentes", "pending")}"
                    isOnline -> tr(lang, "Online", "Online")
                    else -> tr(lang, "Offline", "Offline")
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (isOnline) Emerald700 else Amber700,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
fun EmptyModuleState(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    ExecutiveCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onAction, modifier = Modifier.testTag("empty_state_action")) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun SparklineTrendChart(
    values: List<Float>,
    modifier: Modifier = Modifier,
    lineColor: Color = Navy900,
    accentColor: Color = Gold500,
) {
    if (values.size < 2) {
        Box(modifier = modifier)
        return
    }
    Canvas(modifier = modifier) {
        val maxVal = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)
        val w = size.width
        val h = size.height
        val stepX = w / (values.size - 1).coerceAtLeast(1)

        val linePath = Path()
        val fillPath = Path()
        values.forEachIndexed { idx, v ->
            val x = idx * stepX
            val y = h - ((v / maxVal) * (h * 0.82f)) - (h * 0.08f)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, h)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            if (idx == values.lastIndex) {
                fillPath.lineTo(x, h)
                fillPath.close()
            }
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(accentColor.copy(alpha = 0.28f), accentColor.copy(alpha = 0.02f)),
            ),
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 5f, cap = StrokeCap.Round),
        )
        values.forEachIndexed { idx, v ->
            val x = idx * stepX
            val y = h - ((v / maxVal) * (h * 0.82f)) - (h * 0.08f)
            drawCircle(color = Color.White, radius = 8f, center = Offset(x, y))
            drawCircle(color = accentColor, radius = 5f, center = Offset(x, y))
        }
    }
}

@Composable
fun HorizontalBarDistributionChart(
    items: List<Pair<String, Double>>,
    currencyCode: String,
    modifier: Modifier = Modifier,
) {
    val maxVal = (items.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(1.0)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEach { (label, value) ->
            val ratio = (value / maxVal).toFloat().coerceIn(0.03f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text(
                        formatCurrency(value, currencyCode),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                ) {
                    drawRoundRect(
                        color = BorderSubtle,
                        size = size,
                        cornerRadius = CornerRadius(12f, 12f),
                    )
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(Navy900, Gold500)),
                        size = Size(size.width * ratio, size.height),
                        cornerRadius = CornerRadius(12f, 12f),
                    )
                }
            }
        }
    }
}

@Composable
fun ReceiptModalDialog(
    receipt: ReceiptData,
    currencyCode: String,
    lang: AppLanguage,
    onDismiss: () -> Unit,
) {
    ResponsiveDialog(
        onDismissRequest = onDismiss,
        maxWidth = 460.dp,
        containerColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BorderSubtle, RoundedCornerShape(22.dp))
                .verticalScroll(rememberScrollState())
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (receipt.offlineRecorded) Amber100 else Emerald100),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (receipt.offlineRecorded) Icons.Rounded.CloudOff else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (receipt.offlineRecorded) Amber700 else Emerald700,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (receipt.offlineRecorded) {
                        tr(lang, "Registado Offline", "Recorded Offline")
                    } else {
                        tr(lang, "Fatura-Recibo Confirmada", "Receipt Confirmed")
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = Navy900,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = receipt.businessName,
                    style = MaterialTheme.typography.titleMedium,
                    color = Navy900,
                )
                val receiptHeaderMeta = listOfNotNull(
                    receipt.nif.takeIf { it.isNotBlank() && it != "—" }?.let { "${receipt.taxIdLabel}: $it" },
                    receipt.branchName.takeIf { it.isNotBlank() },
                ).joinToString(" • ")
                if (receiptHeaderMeta.isNotBlank()) {
                    Text(
                        text = receiptHeaderMeta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "${receipt.orderNumber} • ${receipt.timestampLabel}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = BorderSubtle)
                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ReceiptRow(tr(lang, "Operador", "Cashier"), receipt.cashierName)
                    ReceiptRow(tr(lang, "Tipo", "Type"), receipt.orderType + if (receipt.tableName.isNotBlank()) " • ${receipt.tableName}" else "")
                    if (receipt.customerName.isNotBlank()) {
                        ReceiptRow(tr(lang, "Cliente", "Customer"), receipt.customerName)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = receipt.itemsSummary,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        color = Navy900,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    HorizontalDivider(color = BorderSubtle)
                    ReceiptRow(tr(lang, "Subtotal", "Subtotal"), formatCurrency(receipt.subtotal, currencyCode), mono = true)
                    if (receipt.discount > 0) {
                        ReceiptRow(tr(lang, "Desconto", "Discount"), "-${formatCurrency(receipt.discount, currencyCode)}", mono = true)
                    }
                    ReceiptRow("${receipt.taxLabel} (${formatRateLabel(receipt.taxRatePercent)})", formatCurrency(receipt.tax, currencyCode), mono = true)
                    if (receipt.serviceCharge > 0) {
                        ReceiptRow(
                            "${tr(lang, "Taxa Serviço", "Service Charge")} (${formatRateLabel(receipt.serviceChargeRatePercent)})",
                            formatCurrency(receipt.serviceCharge, currencyCode),
                            mono = true,
                        )
                    }
                    if (receipt.deliveryFee > 0) {
                        ReceiptRow(tr(lang, "Entrega", "Delivery Fee"), formatCurrency(receipt.deliveryFee, currencyCode), mono = true)
                    }
                    HorizontalDivider(color = Navy900, thickness = 1.dp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("TOTAL", fontWeight = FontWeight.Bold, color = Navy900, fontSize = 16.sp)
                        Text(
                            formatCurrency(receipt.total, currencyCode),
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = Navy900,
                            fontSize = 16.sp,
                        )
                    }
                    ReceiptRow(tr(lang, "Pagamento", "Payment"), formatPaymentMethodLabel(receipt.paymentMethod, lang))
                    ReceiptRow(tr(lang, "Valor Pago", "Amount Paid"), formatCurrency(receipt.amountPaid, currencyCode), mono = true)
                    if (receipt.changeDue > 0) {
                        ReceiptRow(tr(lang, "Troco", "Change Due"), formatCurrency(receipt.changeDue, currencyCode), mono = true)
                    }
                }

                val context = LocalContext.current
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = { printReceiptPdf(context, receipt, currencyCode, lang) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("print_receipt_button"),
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr(lang, "PDF/Térmica", "Print/PDF"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    androidx.compose.material3.IconButton(
                        onClick = { shareReceiptText(context, receipt, currencyCode, lang) },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                            .testTag("share_receipt_button"),
                    ) {
                        Icon(
                            Icons.Rounded.Share,
                            contentDescription = tr(lang, "Partilhar recibo", "Share receipt"),
                            tint = Navy900,
                        )
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Navy900),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("close_receipt_button"),
                    ) {
                        Text(tr(lang, "Concluir", "Done"), maxLines = 1)
                    }
                }
            }
        }
    }

@Composable
private fun ReceiptRow(label: String, value: String, mono: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = if (mono) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
            fontWeight = FontWeight.SemiBold,
            color = Navy900,
        )
    }
}
