package cu.surpin.app.ui.sales

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cu.surpin.app.domain.model.*
import cu.surpin.app.domain.repository.*
import cu.surpin.app.ui.products.ProductViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@HiltViewModel class SalesViewModel @Inject constructor(private val sales: SalesRepository, private val inventory: InventoryRepository, settings: SettingsRepository) : ViewModel() {
    val products = inventory.products().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val history = sales.sales().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val settings = settings.settings().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Settings())
    private val _cart = MutableStateFlow<Map<String, String>>(emptyMap()); val cart = _cart.asStateFlow()
    private val _saleId = MutableStateFlow<String?>(null); val saleId = _saleId.asStateFlow()
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val items = _saleId.flatMapLatest { it?.let(sales::saleItems) ?: flowOf(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private val _error = MutableStateFlow(false); val error = _error.asStateFlow()
    private val _invalid = MutableStateFlow(false); val invalid = _invalid.asStateFlow()
    private val _missing = MutableStateFlow(false); val missing = _missing.asStateFlow()
    private val _busy = MutableStateFlow(false); val busy = _busy.asStateFlow()
    fun clearError() { _error.value = false; _missing.value = false }
    fun setQuantity(id: String, quantity: String) { _cart.value = _cart.value + (id to quantity); _invalid.value = false }
    fun remove(id: String) { _cart.value = _cart.value - id }
    fun selectSale(id: String?) { _saleId.value = id }
    fun add(product: Product) { if (!_cart.value.containsKey(product.id)) _cart.value = _cart.value + (product.id to "1") }
    fun addCode(code: String) { viewModelScope.launch { try { val product = inventory.findByBarcode(code); if (product == null) _missing.value = true else add(product) } catch (e: CancellationException) { throw e } catch (_: Exception) { _error.value = true } } }
    fun total(discount: String): Long? = try {
        val lines = _cart.value.map { (id, value) ->
            val product = products.value.first { it.id == id }
            val quantity = requireNotNull(ProductViewModel.parse(value, 3)); require(quantity > 0 && quantity <= product.stock)
            Money.subtotal(product.salePrice, quantity)
        }
        if (lines.isEmpty()) null else Money.total(lines, requireNotNull(ProductViewModel.parse(discount, 2)))
    } catch (_: Exception) { null }
    fun complete(customer: String, payment: String, discount: String, onDone: () -> Unit) {
        if (_busy.value) return
        val total = total(discount); if (total == null) { _invalid.value = true; return }
        val lines = _cart.value.map { (id, value) -> SaleLine(id, requireNotNull(ProductViewModel.parse(value, 3))) }
        val discountCents = requireNotNull(ProductViewModel.parse(discount, 2))
        _busy.value = true
        viewModelScope.launch { try {
            val number = UUID.randomUUID().toString()
            val sale = sales.completeSale(number, customer.ifBlank { null }, payment, discountCents, lines)
            _cart.value = emptyMap(); _saleId.value = sale.id; _invalid.value = false; onDone()
        } catch (e: CancellationException) { throw e } catch (_: Exception) { _error.value = true } finally { _busy.value = false } }
    }
    fun cancel(id: String) { viewModelScope.launch { try { sales.cancelSale(id) } catch (e: CancellationException) { throw e } catch (_: Exception) { _error.value = true } } }
}
