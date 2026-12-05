package cu.surpin.app.data.backup

import android.content.Context
import android.util.Base64
import androidx.room.withTransaction
import com.google.gson.Gson
import com.google.gson.JsonParser
import cu.surpin.app.data.local.*
import cu.surpin.app.domain.model.Settings
import cu.surpin.app.domain.model.Money
import cu.surpin.app.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

data class Backup(val schemaVersion: Int, val categories: List<CategoryEntity>, val units: List<UnitEntity>, val containers: List<ContainerEntity>, val products: List<ProductEntity>, val movements: List<MovementEntity>, val sales: List<SaleEntity>, val saleItems: List<SaleItemEntity>, val settings: Settings, val photos: Map<String, String>, val companyLogo: String?)
enum class ImportMode { MERGE, REPLACE }

@Singleton class BackupRepository @Inject constructor(@ApplicationContext private val context: Context, private val db: StoreDatabase, private val settings: SettingsRepository) {
    private val gson = Gson()
    private val dao get() = db.storeDao()
    suspend fun export(): String = withContext(Dispatchers.IO) {
        val setting = settings.settings().first()
        val backup = db.withTransaction {
            val products = dao.allProducts()
            val photoDir = File(context.filesDir, "product-photos").canonicalFile
            val photos = products.mapNotNull { p -> p.photoPath?.let { path ->
                val file = File(path).canonicalFile
                require(file.parentFile == photoDir && file.isFile) { "Foto no disponible" }
                require(file.length() <= 8 * 1024 * 1024)
                p.id to Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
            } }.toMap()
            val companyLogo = setting.logoPath?.let { path ->
                val file = File(path).canonicalFile
                require(file.path.startsWith(context.filesDir.canonicalPath + File.separator) && file.isFile && file.length() <= 8 * 1024 * 1024)
                Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
            }
            Backup(1, dao.allCategories(), dao.allUnits(), dao.allContainers(), products, dao.allMovements(), dao.allSales(), dao.allSaleItems(), setting, photos, companyLogo)
        }
        gson.toJson(backup)
    }
    fun preview(json: String): Backup {
        require(json.length <= 50_000_000) { "Copia demasiado grande" }
        val root = JsonParser.parseString(json).asJsonObject
        require(root.has("schemaVersion") && root.get("schemaVersion").asInt == 1) { "Versión incompatible" }
        listOf("categories", "units", "containers", "products", "movements", "sales", "saleItems", "settings", "photos").forEach { require(root.has(it) && !root.get(it).isJsonNull) }
        val backup = gson.fromJson(root, Backup::class.java)
        validate(backup)
        return backup
    }
    private fun validate(b: Backup) {
        fun ids(ids: List<String>) { require(ids.distinct().size == ids.size); ids.forEach { require(UUID.fromString(it).toString() == it.lowercase()) } }
        ids(b.categories.map { it.id }); ids(b.units.map { it.id }); ids(b.containers.map { it.id }); ids(b.products.map { it.id }); ids(b.movements.map { it.id }); ids(b.sales.map { it.id }); ids(b.saleItems.map { it.id })
        require(b.categories.all { it.name.isNotBlank() } && b.units.all { it.name.isNotBlank() && it.abbreviation.isNotBlank() } && b.containers.all { it.number.isNotBlank() })
        val categoryIds = b.categories.map { it.id }.toSet(); val unitIds = b.units.map { it.id }.toSet(); val containerIds = b.containers.map { it.id }.toSet(); val productIds = b.products.map { it.id }.toSet(); val saleIds = b.sales.map { it.id }.toSet()
        require(b.products.all { it.barcode.isNotBlank() && it.barcode == it.barcode.trim() && it.description.isNotBlank() && it.categoryId in categoryIds && it.unitId in unitIds && (it.containerId == null || it.containerId in containerIds) && it.stock >= 0 && it.minStock >= 0 && it.salePrice >= 0 && it.purchasePrice >= 0 })
        val barcodes = b.products.filterNot { it.isDeleted }.map { it.barcode }; require(barcodes.distinct().size == barcodes.size)
        require(b.movements.all { it.productId in productIds && it.type in setOf("ENTRY", "SALE", "ADJUSTMENT", "LOSS") && it.quantity != 0L && (it.type != "ENTRY" || it.quantity > 0) && (it.type !in setOf("SALE", "LOSS") || it.quantity < 0) })
        require(b.sales.all { it.number.isNotBlank() && it.paymentMethod.isNotBlank() && it.total >= 0 && it.discount >= 0 && it.status in setOf("COMPLETED", "CANCELLED") })
        require(b.sales.map { it.number }.distinct().size == b.sales.size)
        require(b.saleItems.all { it.saleId in saleIds && it.productId in productIds && it.quantity > 0 && it.unitPrice >= 0 && it.subtotal == Money.subtotal(it.unitPrice, it.quantity) })
        b.sales.filterNot { it.isDeleted }.forEach { sale ->
            val items = b.saleItems.filter { it.saleId == sale.id && !it.isDeleted }
            require(items.isNotEmpty() && sale.total == Money.total(items.map { it.subtotal }, sale.discount))
        }
        b.products.forEach { product ->
            val stock = b.movements.filter { it.productId == product.id && !it.isDeleted }.fold(0L) { total, movement -> Math.addExact(total, movement.quantity) }
            require(product.stock == stock)
        }
        require(b.settings.companyName.isNotBlank() && b.settings.currency.isNotBlank() && b.settings.lowStockThreshold >= 0 && (b.settings.exchangeRate.toBigDecimalOrNull()?.signum() ?: 0) > 0)
        require(b.photos.keys.all { it in productIds } && b.products.filter { it.photoPath != null }.all { b.photos.containsKey(it.id) })
        b.photos.values.forEach { require(Base64.decode(it, Base64.DEFAULT).size <= 8 * 1024 * 1024) }
        require(b.settings.logoPath == null || b.companyLogo != null)
        b.companyLogo?.let { require(Base64.decode(it, Base64.DEFAULT).size <= 8 * 1024 * 1024) }
    }
    suspend fun import(backup: Backup, mode: ImportMode) = withContext(Dispatchers.IO) {
        validate(backup)
        val newFiles = mutableListOf<File>()
        try {
            db.withTransaction {
                fun <T> compatible(existing: List<T>, incoming: List<T>, id: (T) -> String) {
                    val old = existing.associateBy(id)
                    incoming.forEach { item -> old[id(item)]?.let { require(it == item) { "Conflicto en copia" } } }
                }
                val oldProducts = dao.allProducts()
                if (mode == ImportMode.MERGE) {
                    compatible(dao.allCategories(), backup.categories) { it.id }; compatible(dao.allUnits(), backup.units) { it.id }; compatible(dao.allContainers(), backup.containers) { it.id }
                    compatible(oldProducts.map { it.copy(photoPath = null) }, backup.products.map { it.copy(photoPath = null) }) { it.id }
                    compatible(dao.allMovements(), backup.movements) { it.id }; compatible(dao.allSales(), backup.sales) { it.id }; compatible(dao.allSaleItems(), backup.saleItems) { it.id }
                    val activeBarcodes = oldProducts.filterNot { it.isDeleted }.associateBy { it.barcode }
                    backup.products.filterNot { it.isDeleted }.forEach { p -> require(activeBarcodes[p.barcode]?.id.let { it == null || it == p.id }) { "Código duplicado" } }
                    val numbers = dao.allSales().associateBy { it.number }; backup.sales.forEach { s -> require(numbers[s.number]?.id.let { it == null || it == s.id }) }
                } else {
                    dao.clearSaleItems(); dao.clearMovements(); dao.clearSales(); dao.clearProducts(); dao.clearContainers(); dao.clearUnits(); dao.clearCategories()
                }
                val existingIds = if (mode == ImportMode.MERGE) oldProducts.map { it.id }.toSet() else emptySet()
                val products = backup.products.map { p ->
                    if (p.id in existingIds) oldProducts.first { it.id == p.id } else {
                        val encoded = backup.photos[p.id]
                        val path = if (encoded == null) null else {
                            val dir = File(context.filesDir, "product-photos").apply { mkdirs() }
                            val file = File(dir, "${UUID.randomUUID()}.jpg"); newFiles.add(file); file.writeBytes(Base64.decode(encoded, Base64.DEFAULT)); file.absolutePath
                        }
                        p.copy(photoPath = path)
                    }
                }
                dao.insertCategories(backup.categories); dao.insertUnits(backup.units); dao.insertContainers(backup.containers); dao.insertProducts(products); dao.insertSales(backup.sales); dao.insertMovements(backup.movements); dao.insertSaleItems(backup.saleItems)
                val allMovements = dao.allMovements().filterNot { it.isDeleted }.groupBy { it.productId }
                dao.allProducts().forEach { product ->
                    val recorded = allMovements[product.id].orEmpty().fold(0L) { sum, movement -> Math.addExact(sum, movement.quantity) }
                    require(recorded == product.stock) { "Los movimientos no coinciden con las existencias" }
                }
                if (mode == ImportMode.REPLACE) {
                    val logo = backup.companyLogo?.let { encoded ->
                        val dir = File(context.filesDir, "company-logos").apply { mkdirs() }
                        val file = File(dir, "${UUID.randomUUID()}.jpg"); newFiles.add(file); file.writeBytes(Base64.decode(encoded, Base64.DEFAULT)); file.absolutePath
                    }
                    settings.saveSettings(backup.settings.copy(logoPath = logo))
                }
            }
        } catch (e: Exception) { newFiles.forEach { it.delete() }; throw e }
    }
}
