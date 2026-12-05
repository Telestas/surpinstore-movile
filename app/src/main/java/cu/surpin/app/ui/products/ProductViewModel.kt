package cu.surpin.app.ui.products

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cu.surpin.app.domain.model.*
import cu.surpin.app.domain.repository.CatalogRepository
import cu.surpin.app.domain.repository.InventoryRepository
import cu.surpin.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.math.BigDecimal
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ProductForm(val original: Product? = null, val barcode: String = "", val description: String = "", val quantity: String = "0", val purchase: String = "0", val sale: String = "0", val minStock: String = "0", val categoryId: String = "", val unitId: String = "", val containerId: String? = null, val photoPath: String? = null)
data class ProductLists(val products: List<Product> = emptyList(), val categories: List<Category> = emptyList(), val units: List<UnitOfMeasure> = emptyList(), val containers: List<Container> = emptyList(), val threshold: Long = 0, val loading: Boolean = true, val error: Boolean = false)
@HiltViewModel class ProductViewModel @Inject constructor(private val inventory: InventoryRepository, catalog: CatalogRepository, settings: SettingsRepository) : ViewModel() {
    val data = combine(inventory.products(), catalog.categories(), catalog.units(), catalog.containers(), settings.settings()) { products, categories, units, containers, config -> ProductLists(products, categories, units, containers, config.lowStockThreshold, false) }.catch { emit(ProductLists(loading = false, error = true)) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProductLists())
    private val _form = MutableStateFlow<ProductForm?>(null); val form = _form.asStateFlow()
    private val _duplicate = MutableStateFlow<Product?>(null); val duplicate = _duplicate.asStateFlow()
    private val _error = MutableStateFlow(false); val error = _error.asStateFlow()
    private val _invalid = MutableStateFlow(false); val invalid = _invalid.asStateFlow()
    private val _selected = MutableStateFlow<String?>(null); val selected = _selected.asStateFlow()
    private var lookup: Job? = null
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val movements = _selected.flatMapLatest { id -> if (id == null) flowOf(emptyList()) else inventory.movements(id) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun showProduct(id: String?) { _selected.value = id; _form.value = null; _duplicate.value = null }
    fun edit(product: Product? = null) {
        _selected.value = null; _duplicate.value = null; _invalid.value = false
        _form.value = if (product == null) ProductForm() else ProductForm(product, product.barcode, product.description, "0", decimal(product.purchasePrice, 2), decimal(product.salePrice, 2), decimal(product.minStock, 3), product.categoryId, product.unitId, product.containerId, product.photoPath)
    }
    fun update(form: ProductForm) {
        _form.value = form; _invalid.value = false; lookup?.cancel(); _duplicate.value = null
        val code = form.barcode.trim(); if (code.isEmpty()) return
        lookup = viewModelScope.launch { delay(350); try { _duplicate.value = inventory.findByBarcode(code)?.takeIf { it.id != form.original?.id } } catch (e: CancellationException) { throw e } catch (_: Exception) { _error.value = true } }
    }
    fun closeForm() { lookup?.cancel(); _form.value = null; _duplicate.value = null }
    fun dismissError() { _error.value = false }
    fun save() {
        val f = _form.value ?: return
        val quantity = parse(f.quantity, 3); val purchase = parse(f.purchase, 2); val sale = parse(f.sale, 2); val min = parse(f.minStock, 3)
        if (f.barcode.isBlank() || f.description.isBlank() || f.categoryId.isBlank() || f.unitId.isBlank() || quantity == null || quantity < 0 || purchase == null || purchase < 0 || sale == null || sale < 0 || min == null || min < 0) { _invalid.value = true; return }
        viewModelScope.launch {
            try {
                val duplicate = inventory.findByBarcode(f.barcode)?.takeIf { it.id != f.original?.id }
                if (duplicate != null) { _duplicate.value = duplicate; return@launch }
                val product = (f.original ?: Product(barcode = f.barcode, description = f.description, unitId = f.unitId, categoryId = f.categoryId, purchasePrice = purchase, salePrice = sale, stock = quantity)).copy(barcode = f.barcode, description = f.description, unitId = f.unitId, categoryId = f.categoryId, containerId = f.containerId, photoPath = f.photoPath, purchasePrice = purchase, salePrice = sale, minStock = min)
                if (f.original == null) inventory.createProduct(product) else inventory.updateProduct(product)
                closeForm(); _selected.value = product.id
            } catch (e: CancellationException) { throw e } catch (_: Exception) { _error.value = true }
        }
    }
    fun adjust(id: String, value: String, type: MovementType, reason: String, onSuccess: () -> Unit) {
        val amount = parse(value, 3)
        if (amount == null || amount == 0L || reason.isBlank() || (type != MovementType.ADJUSTMENT && amount < 0)) { _invalid.value = true; return }
        viewModelScope.launch { try { inventory.changeStock(id, if (type == MovementType.LOSS) -amount else amount, type, reason); _invalid.value = false; onSuccess() } catch (e: CancellationException) { throw e } catch (_: Exception) { _error.value = true } }
    }
    companion object {
        fun decimal(value: Long, scale: Int): String = BigDecimal.valueOf(value, scale).stripTrailingZeros().toPlainString()
        fun parse(value: String, scale: Int): Long? = try { value.trim().replace(',', '.').toBigDecimal().movePointRight(scale).longValueExact() } catch (_: Exception) { null }
    }
}
