package cu.surpin.app.ui.home

import cu.surpin.app.domain.model.Product
import cu.surpin.app.domain.model.Sale
import cu.surpin.app.domain.model.SaleStatus
import cu.surpin.app.domain.model.Settings
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardCalculatorTest {
    @Test fun excludesCancelledSalesAndUsesLargerStockThreshold() {
        val date = LocalDate.of(2026, 12, 4); val epoch = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val product = Product(barcode = "1", description = "A", unitId = "u", categoryId = "c", purchasePrice = 250, salePrice = 300, stock = 1500, minStock = 1000)
        val sale = Sale(number = "1", date = epoch, paymentMethod = "Efectivo", discount = 0, total = 400)
        val result = DashboardCalculator.calculate(listOf(product), listOf(sale, sale.copy(id = "cancel", status = SaleStatus.CANCELLED)), Settings(lowStockThreshold = 2000), date, ZoneOffset.UTC)
        assertEquals("4.00", result.todaySales); assertEquals(1, result.lowCount); assertEquals("3.75", result.inventoryValue)
    }
}
