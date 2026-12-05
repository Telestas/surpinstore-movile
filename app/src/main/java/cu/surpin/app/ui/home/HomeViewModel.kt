package cu.surpin.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cu.surpin.app.domain.model.Product
import cu.surpin.app.domain.model.Sale
import cu.surpin.app.domain.model.SaleStatus
import cu.surpin.app.domain.model.Settings
import cu.surpin.app.domain.repository.InventoryRepository
import cu.surpin.app.domain.repository.SalesRepository
import cu.surpin.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.*

data class HomeData(val currency: String = "CUP", val todaySales: String = "0.00", val lowCount: Int = 0, val inventoryValue: String = "0.00", val loading: Boolean = true, val error: Boolean = false)
object DashboardCalculator {
    fun calculate(products: List<Product>, sales: List<Sale>, settings: Settings, today: LocalDate, zone: ZoneId): HomeData {
        val total = sales.asSequence().filter { it.status == SaleStatus.COMPLETED && Instant.ofEpochMilli(it.date).atZone(zone).toLocalDate() == today }.fold(BigDecimal.ZERO) { sum, sale -> sum + BigDecimal.valueOf(sale.total, 2) }
        val low = products.count { it.stock <= maxOf(it.minStock, settings.lowStockThreshold) }
        val value = products.fold(BigDecimal.ZERO) { sum, product -> sum + BigDecimal.valueOf(product.purchasePrice, 2).multiply(BigDecimal.valueOf(product.stock, 3)) }
        return HomeData(settings.currency, total.setScale(2).toPlainString(), low, value.setScale(2, RoundingMode.HALF_UP).toPlainString(), false, false)
    }
}
@HiltViewModel class HomeViewModel @Inject constructor(inventory: InventoryRepository, sales: SalesRepository, settings: SettingsRepository) : ViewModel() {
    val data = combine(inventory.products(), sales.sales(), settings.settings()) { products, records, config -> DashboardCalculator.calculate(products, records, config, LocalDate.now(), ZoneId.systemDefault()) }.catch { emit(HomeData(loading = false, error = true)) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeData())
}
