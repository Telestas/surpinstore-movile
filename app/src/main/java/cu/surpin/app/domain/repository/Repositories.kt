package cu.surpin.app.domain.repository

import cu.surpin.app.domain.model.*
import kotlinx.coroutines.flow.Flow

interface CatalogRepository {
    fun categories(): Flow<List<Category>>
    fun units(): Flow<List<UnitOfMeasure>>
    fun containers(): Flow<List<Container>>
    suspend fun saveCategory(category: Category)
    suspend fun saveUnit(unit: UnitOfMeasure)
    suspend fun saveContainer(container: Container)
}
interface InventoryRepository {
    fun products(): Flow<List<Product>>
    fun movements(productId: String): Flow<List<StockMovement>>
    suspend fun findByBarcode(barcode: String): Product?
    suspend fun createProduct(product: Product)
    suspend fun updateProduct(product: Product)
    /** delta is signed and in thousandths; zero changes are rejected. */
    suspend fun changeStock(productId: String, delta: Long, type: MovementType, reason: String)
}
interface SalesRepository {
    fun sales(): Flow<List<Sale>>
    fun saleItems(saleId: String): Flow<List<SaleItem>>
    suspend fun completeSale(number: String, customerName: String?, paymentMethod: String, discount: Long, lines: List<SaleLine>): Sale
    suspend fun cancelSale(saleId: String)
}
interface SettingsRepository {
    fun settings(): Flow<Settings>
    suspend fun saveSettings(settings: Settings)
}
