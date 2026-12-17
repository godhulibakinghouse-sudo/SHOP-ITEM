package com.example

import com.example.data.backup.BackupManager
import com.example.data.local.ProductEntity
import com.example.data.local.PurchaseEntryEntity
import com.example.data.local.SaleEntryEntity
import com.example.data.local.ShopSettingsEntity
import com.example.ui.viewmodel.LedgerFilterState
import com.example.ui.viewmodel.LedgerPeriodFilter
import com.example.ui.viewmodel.LedgerSummary
import com.example.ui.viewmodel.matchesDateFilter
import com.example.util.BillLineItem
import com.example.util.BillSnapshot
import com.example.util.DiscountType
import com.example.util.DocumentType
import com.example.util.FormatUtils
import com.example.util.PriceMode
import com.example.util.WhatsAppHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShopBillLogicTest {

    @Test
    fun productPricingCalculationsAreAccurate() {
        val product = ProductEntity(
            id = 1L,
            code = "PRD-001",
            name = "Basmati Rice 5kg",
            costPrice = 400.0,
            retailProfitPercent = 25.0,
            wholesaleProfitPercent = 10.0
        )
        assertEquals(500.0, product.retailSellingPrice, 0.01)
        assertEquals(100.0, product.retailProfitAmount, 0.01)
        assertEquals(440.0, product.wholesaleSellingPrice, 0.01)
        assertEquals(40.0, product.wholesaleProfitAmount, 0.01)
    }

    @Test
    fun nextProductCodeIncrementsCorrectly() {
        assertEquals("PRD-001", FormatUtils.nextProductCode(emptyList()))
        val existing = listOf(
            ProductEntity(code = "PRD-001", name = "A", costPrice = 10.0, retailProfitPercent = 10.0, wholesaleProfitPercent = 5.0),
            ProductEntity(code = "PRD-004", name = "B", costPrice = 20.0, retailProfitPercent = 10.0, wholesaleProfitPercent = 5.0)
        )
        assertEquals("PRD-005", FormatUtils.nextProductCode(existing))
    }

    @Test
    fun billSnapshotCalculatesRetailWholesaleAndDiscounts() {
        val p1 = ProductEntity(id = 1, code = "PRD-001", name = "Sugar", costPrice = 100.0, retailProfitPercent = 20.0, wholesaleProfitPercent = 10.0)
        val p2 = ProductEntity(id = 2, code = "PRD-002", name = "Tea", costPrice = 200.0, retailProfitPercent = 25.0, wholesaleProfitPercent = 15.0)
        val items = listOf(BillLineItem(p1, 2), BillLineItem(p2, 1))

        val retailPctBill = BillSnapshot(
            shopSettings = ShopSettingsEntity(shopName = "A1 Mart"),
            documentType = DocumentType.BILL,
            priceMode = PriceMode.RETAIL,
            customerName = "Ramesh",
            customerWhatsApp = "9876543210",
            items = items,
            discountInput = 10.0,
            discountType = DiscountType.PERCENT
        )
        assertEquals(490.0, retailPctBill.subtotal, 0.01)
        assertEquals(49.0, retailPctBill.discountAmount, 0.01)
        assertEquals(441.0, retailPctBill.grandTotal, 0.01)

        val wholesaleFlatBill = retailPctBill.copy(
            priceMode = PriceMode.WHOLESALE,
            discountInput = 50.0,
            discountType = DiscountType.FLAT
        )
        assertEquals(450.0, wholesaleFlatBill.subtotal, 0.01)
        assertEquals(50.0, wholesaleFlatBill.discountAmount, 0.01)
        assertEquals(400.0, wholesaleFlatBill.grandTotal, 0.01)
    }

    @Test
    fun whatsAppFormatterHidesCostAndNormalizesPhone() {
        assertEquals("919876543210", WhatsAppHelper.normalizeIndianWhatsAppDigits("9876543210"))
        assertEquals("919876543210", WhatsAppHelper.normalizeIndianWhatsAppDigits("09876543210"))

        val p1 = ProductEntity(id = 1, code = "PRD-001", name = "Cooking Oil", costPrice = 137.0, retailProfitPercent = 19.0, wholesaleProfitPercent = 8.0)
        val snap = BillSnapshot(
            shopSettings = ShopSettingsEntity(shopName = "Kiran Store", phone = "+91 9876500000"),
            documentType = DocumentType.QUOTATION,
            priceMode = PriceMode.RETAIL,
            customerName = "Sita",
            customerWhatsApp = "9876543210",
            items = listOf(BillLineItem(p1, 2)),
            discountInput = 0.0,
            discountType = DiscountType.FLAT
        )
        val msg = WhatsAppHelper.formatBillMessage(snap)
        assertTrue(msg.contains("Kiran Store"))
        assertTrue(msg.contains("Cooking Oil"))
        assertTrue(msg.contains("Grand Total"))
        assertFalse(msg.contains("137"))
        assertFalse(msg.contains("19%"))
    }

    @Test
    fun ledgerDateFilterAndSummaryComputeNetDifference() {
        val customFilter = LedgerFilterState(
            period = LedgerPeriodFilter.CUSTOM,
            customStartDate = "2026-12-01",
            customEndDate = "2026-12-15"
        )
        assertTrue(matchesDateFilter("2026-12-10", customFilter))
        assertFalse(matchesDateFilter("2026-11-30", customFilter))
        assertFalse(matchesDateFilter("2026-12-20", customFilter))

        val summary = LedgerSummary(totalPurchases = 1250.0, totalSales = 1900.0)
        assertEquals(650.0, summary.netDifference, 0.01)
    }

    @Test
    fun backupJsonRoundTripPreservesShopProductsPurchasesAndSales() {
        val manager = BackupManager()
        val settings = ShopSettingsEntity(
            shopName = "Metro Traders",
            address = "12 MG Road",
            phone = "+91 9000012345",
            logoBase64 = "ABC123"
        )
        val products = listOf(
            ProductEntity(
                id = 1,
                code = "PRD-001",
                name = "Wheat Flour 10kg",
                imageBase64 = "IMGDATA",
                costPrice = 320.0,
                retailProfitPercent = 18.0,
                wholesaleProfitPercent = 9.0
            )
        )
        val purchases = listOf(
            PurchaseEntryEntity(
                id = 1,
                productName = "Wheat Flour 10kg",
                supplierName = "Agri Wholesale",
                purchaseDate = "2026-12-17",
                quantity = 10.0,
                unit = "pcs",
                unitPrice = 320.0,
                totalCost = 3200.0,
                note = "Batch A"
            )
        )
        val sales = listOf(
            SaleEntryEntity(
                id = 1,
                productName = "Wheat Flour 10kg",
                saleDate = "2026-12-17",
                quantitySold = 4.0,
                totalSaleAmount = 1520.0,
                customerOrNote = "Cash counter"
            )
        )
        val json = manager.exportToJson(settings, products, purchases, sales)
        val parsed = manager.parseBackupJson(json).getOrThrow()
        assertEquals("Metro Traders", parsed.shopSettings.shopName)
        assertEquals(1, parsed.products.size)
        assertEquals(1, parsed.purchases.size)
        assertEquals(3200.0, parsed.purchases.first().totalCost, 0.01)
        assertEquals(1, parsed.sales.size)
        assertEquals(1520.0, parsed.sales.first().totalSaleAmount, 0.01)
    }
}
