package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ProductThumbnail
import com.example.ui.theme.MonoFontFamily
import com.example.util.BillSnapshot
import com.example.util.DiscountType
import com.example.util.DocumentType
import com.example.util.FormatUtils
import com.example.util.ImageUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerPreviewSheet(
    snapshot: BillSnapshot,
    onDismiss: () -> Unit,
    onDownloadPng: () -> Unit,
    onPrintOrPdf: () -> Unit,
    onSavePdfFile: () -> Unit,
    onSharePng: () -> Unit,
    onSendWhatsApp: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Customer Preview",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_preview_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close preview",
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Clean Paper Bill Surface (Strictly hides Cost Price & Profit %)
            Surface(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                tonalElevation = 2.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Shop Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val logoBmp = remember(snapshot.shopSettings.logoBase64) {
                            ImageUtils.decodeBase64ToBitmap(snapshot.shopSettings.logoBase64)
                        }
                        if (logoBmp != null) {
                            Image(
                                bitmap = logoBmp.asImageBitmap(),
                                contentDescription = "Shop Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = snapshot.shopSettings.shopName.ifBlank { "My Shop" },
                                style = MaterialTheme.typography.titleLarge,
                                color = Color(0xFF0F172A),
                                fontWeight = FontWeight.Bold
                            )
                            if (snapshot.shopSettings.address.isNotBlank()) {
                                Text(
                                    text = snapshot.shopSettings.address,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF475569)
                                )
                            }
                            if (snapshot.shopSettings.phone.isNotBlank()) {
                                Text(
                                    text = "Ph / WhatsApp: ${snapshot.shopSettings.phone}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF475569)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFE6F4F1)
                        ) {
                            Text(
                                text = if (snapshot.documentType == DocumentType.QUOTATION) "QUOTATION" else "BILL",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F4E5F),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0xFFE2E8F0))

                    // Customer & Date Info
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF8FAFC)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CUSTOMER",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF64748B)
                                )
                                Text(
                                    text = snapshot.customerName.ifBlank { "Walk-in Customer" },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color(0xFF0F172A)
                                )
                                if (snapshot.customerWhatsApp.isNotBlank()) {
                                    Text(
                                        text = snapshot.customerWhatsApp,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF475569)
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = FormatUtils.formatDateOnly(snapshot.billDateMillis),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF0F172A),
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = snapshot.billReference,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = MonoFontFamily,
                                    color = Color(0xFF64748B)
                                )
                                Text(
                                    text = snapshot.priceMode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF0F4E5F)
                                )
                            }
                        }
                    }

                    // Table Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF0F4E5F))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Item",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Qty",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(36.dp)
                        )
                        Text(
                            text = "Rate",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(70.dp)
                        )
                        Text(
                            text = "Total",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(78.dp)
                        )
                    }

                    // Line Items (Strictly NO Cost Price or Profit %)
                    snapshot.items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ProductThumbnail(
                                imageBase64 = item.product.imageBase64,
                                productName = item.product.name,
                                size = 38.dp,
                                cornerRadius = 8.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.product.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF0F172A),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.product.code,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = MonoFontFamily,
                                    color = Color(0xFF64748B)
                                )
                            }
                            Text(
                                text = "${item.quantity}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = MonoFontFamily,
                                color = Color(0xFF0F172A),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(32.dp)
                            )
                            Text(
                                text = FormatUtils.formatInr(item.unitPrice(snapshot.priceMode)),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = MonoFontFamily,
                                color = Color(0xFF334155),
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(68.dp)
                            )
                            Text(
                                text = FormatUtils.formatInr(item.lineTotal(snapshot.priceMode)),
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A),
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(76.dp)
                            )
                        }
                        HorizontalDivider(color = Color(0xFFF1F5F9))
                    }

                    // Totals
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Subtotal", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF475569))
                            Text(
                                text = FormatUtils.formatInr(snapshot.subtotal),
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = MonoFontFamily,
                                color = Color(0xFF0F172A)
                            )
                        }
                        if (snapshot.discountAmount > 0.0) {
                            val discLabel = if (snapshot.discountType == DiscountType.PERCENT) {
                                "Discount (${FormatUtils.formatPlainNumber(snapshot.discountInput)}%)"
                            } else {
                                "Discount"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(discLabel, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFB45309))
                                Text(
                                    text = "-${FormatUtils.formatInr(snapshot.discountAmount)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontFamily = MonoFontFamily,
                                    color = Color(0xFFB45309)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF0F4E5F)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Grand Total",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = FormatUtils.formatInr(snapshot.grandTotal),
                                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                                    fontFamily = MonoFontFamily,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Export & Share Action Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDownloadPng,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("preview_download_png"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save PNG")
                }
                OutlinedButton(
                    onClick = onSavePdfFile,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("preview_save_pdf"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save PDF")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPrintOrPdf,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("preview_print_pdf"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Print / PDF")
                }
                OutlinedButton(
                    onClick = onSharePng,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("preview_share_png"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share PNG")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onSendWhatsApp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("preview_send_whatsapp"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF0D7A5F),
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Outlined.Chat, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Send via WhatsApp", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
        }
    }
}
