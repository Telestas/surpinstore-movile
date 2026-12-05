package cu.surpin.app.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import cu.surpin.app.data.local.StoreDatabase
import cu.surpin.app.data.repository.LocalStoreRepository
import cu.surpin.app.domain.model.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LocalStoreRepositoryTest {
    private lateinit var db: StoreDatabase
    private lateinit var repository: LocalStoreRepository
    @Before fun setup() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), StoreDatabase::class.java).addCallback(StoreDatabase.seed).allowMainThreadQueries().build()
        repository = LocalStoreRepository(db)
    }
    @After fun close() = db.close()
    private suspend fun product(barcode: String, stock: Long): Product {
        val unit = repository.units().first().first()
        val category = repository.categories().first().first()
        return Product(barcode = barcode, description = "Producto", unitId = unit.id, categoryId = category.id, stock = stock, purchasePrice = 100, salePrice = 200)
    }
    @Test fun duplicateBarcodeIsRejectedAndInitialStockRecorded() = runTest {
        val first = product("123", 3000)
        repository.createProduct(first)
        try { repository.createProduct(product(" 123 ", 1000)); fail("Se aceptó un código duplicado") } catch (_: IllegalArgumentException) { }
        assertEquals(1, repository.products().first().size)
        assertEquals(3000L, repository.movements(first.id).first().single().quantity)
    }
    @Test fun saleAndCancellationUpdateStockAndMovementsOnce() = runTest {
        val product = product("456", 5000)
        repository.createProduct(product)
        val sale = repository.completeSale("V-1", null, "Efectivo", 50, listOf(SaleLine(product.id, 2000)))
        assertEquals(350L, sale.total)
        assertEquals(400L, repository.saleItems(sale.id).first().single().subtotal)
        assertEquals(3000L, repository.findByBarcode("456")?.stock)
        repository.cancelSale(sale.id)
        assertEquals(5000L, repository.findByBarcode("456")?.stock)
        assertEquals(3, repository.movements(product.id).first().size)
        assertEquals(SaleStatus.CANCELLED, repository.sales().first().single().status)
        try { repository.cancelSale(sale.id); fail("Se anuló dos veces") } catch (_: IllegalArgumentException) { }
        assertEquals(5000L, repository.findByBarcode("456")?.stock)
    }
    @Test fun insufficientStockDoesNotCreateSaleOrMovement() = runTest {
        val product = product("789", 1000)
        repository.createProduct(product)
        try { repository.completeSale("V-2", null, "Efectivo", 0, listOf(SaleLine(product.id, 2000))); fail("Se vendió sin existencias") } catch (_: IllegalArgumentException) { }
        assertTrue(repository.sales().first().isEmpty())
        assertEquals(1000L, repository.findByBarcode("789")?.stock)
        assertEquals(1, repository.movements(product.id).first().size)
    }
    @Test fun usedCatalogItemsCannotBeDeleted() = runTest {
        val product = product("catalogo", 0)
        repository.createProduct(product)
        val category = repository.categories().first().first { it.id == product.categoryId }
        val unit = repository.units().first().first { it.id == product.unitId }
        try { repository.saveCategory(category.copy(isDeleted = true)); fail("Se eliminó una categoría en uso") } catch (_: IllegalArgumentException) { }
        try { repository.saveUnit(unit.copy(isDeleted = true)); fail("Se eliminó una unidad en uso") } catch (_: IllegalArgumentException) { }
        assertTrue(repository.categories().first().any { it.id == category.id })
        assertTrue(repository.units().first().any { it.id == unit.id })
    }
    @Test fun editingProductCannotChangeStockWithoutMovement() = runTest {
        val product = product("edit", 3000)
        repository.createProduct(product)
        repository.updateProduct(product.copy(description = "Editado", stock = 9999))
        assertEquals(3000L, repository.findByBarcode("edit")?.stock)
        assertEquals(1, repository.movements(product.id).first().size)
    }
}
