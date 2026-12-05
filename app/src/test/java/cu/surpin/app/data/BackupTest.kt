package cu.surpin.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import cu.surpin.app.data.backup.BackupRepository
import cu.surpin.app.data.backup.ImportMode
import cu.surpin.app.data.backup.ProductCsv
import cu.surpin.app.data.local.StoreDatabase
import cu.surpin.app.data.repository.LocalStoreRepository
import cu.surpin.app.domain.model.Product
import cu.surpin.app.domain.model.Settings
import cu.surpin.app.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class) @Config(sdk = [34])
class BackupTest {
    private lateinit var db: StoreDatabase
    private lateinit var store: LocalStoreRepository
    private lateinit var backups: BackupRepository
    private val preferences = object : SettingsRepository {
        val data = MutableStateFlow(Settings())
        override fun settings() = data
        override suspend fun saveSettings(settings: Settings) { data.value = settings }
    }
    @Before fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, StoreDatabase::class.java).addCallback(StoreDatabase.seed).allowMainThreadQueries().build()
        store = LocalStoreRepository(db); backups = BackupRepository(context, db, preferences)
    }
    @After fun close() = db.close()
    @Test fun exportAndReplaceRoundTripRestoresStock() = runTest {
        val unit = store.units().first().first(); val category = store.categories().first().first()
        store.createProduct(Product(barcode = "back", description = "Arroz", unitId = unit.id, categoryId = category.id, purchasePrice = 100, salePrice = 200, stock = 2500))
        val json = backups.export(); val snapshot = backups.preview(json)
        store.changeStock(snapshot.products.single().id, 1000, cu.surpin.app.domain.model.MovementType.ENTRY, "Ingreso")
        backups.import(snapshot, ImportMode.REPLACE)
        assertEquals(2500L, store.findByBarcode("back")?.stock)
        assertEquals(1, store.movements(snapshot.products.single().id).first().size)
    }
    @Test fun rejectInvalidSchema() = runTest {
        val json = backups.export().replace("\"schemaVersion\":1", "\"schemaVersion\":999")
        try { backups.preview(json); fail("Se aceptó una versión desconocida") } catch (_: IllegalArgumentException) { }
    }
    @Test fun mergeRejectsConflictingRecordsWithoutChangingData() = runTest {
        val unit = store.units().first().first(); val category = store.categories().first().first()
        val product = Product(barcode = "merge", description = "Arroz", unitId = unit.id, categoryId = category.id, purchasePrice = 100, salePrice = 200, stock = 1000)
        store.createProduct(product); val snapshot = backups.preview(backups.export())
        store.changeStock(product.id, 1000, cu.surpin.app.domain.model.MovementType.ENTRY, "Ingreso")
        try { backups.import(snapshot, ImportMode.MERGE); fail("Se aceptó un conflicto") } catch (_: IllegalArgumentException) { }
        assertEquals(2000L, store.findByBarcode("merge")?.stock)
    }
    @Test fun csvUsesBomSemicolonAndProtectsFormulas() {
        val product = Product(barcode = "123", description = "=1+1", unitId = "u", categoryId = "c", purchasePrice = 0, salePrice = 0, stock = 1500)
        val csv = ProductCsv.export(listOf(product), emptyList(), emptyList())
        assertTrue(csv.startsWith("\uFEFF")); assertTrue(csv.contains(";'=1+1\";") || csv.contains(";\"'=1+1\";")); assertTrue(csv.contains("\"1,5\"")); assertTrue(csv.contains("\r\n"))
    }
}
