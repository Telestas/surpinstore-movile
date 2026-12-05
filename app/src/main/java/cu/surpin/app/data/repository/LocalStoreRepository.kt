package cu.surpin.app.data.repository

import androidx.room.withTransaction
import cu.surpin.app.data.local.*
import cu.surpin.app.domain.model.*
import cu.surpin.app.domain.repository.*
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.map

@Singleton class LocalStoreRepository @Inject constructor(private val db: StoreDatabase) : CatalogRepository, InventoryRepository, SalesRepository {
    private val dao = db.storeDao()
    override fun categories() = dao.categories().map { list -> list.map { Category(it.id, it.name, it.createdAt, it.updatedAt, it.isDeleted) } }
    override fun units() = dao.units().map { list -> list.map { UnitOfMeasure(it.id, it.name, it.abbreviation, it.createdAt, it.updatedAt, it.isDeleted) } }
    override fun containers() = dao.containers().map { list -> list.map { Container(it.id, it.number, it.arrivalDate, it.supplier, it.notes, it.createdAt, it.updatedAt, it.isDeleted) } }
    override fun products() = dao.products().map { list -> list.map { it.toDomain() } }
    override fun movements(productId: String) = dao.movements(productId).map { list -> list.map { StockMovement(it.id, it.productId, MovementType.valueOf(it.type), it.quantity, it.reason, it.referenceId, it.date, it.createdAt, it.updatedAt, it.isDeleted) } }
    override fun sales() = dao.sales().map { list -> list.map { it.toDomain() } }
    override fun saleItems(saleId: String) = dao.observeSaleItems(saleId).map { list -> list.map { SaleItem(it.id, it.saleId, it.productId, it.quantity, it.unitPrice, it.subtotal, it.createdAt, it.updatedAt, it.isDeleted) } }
    override suspend fun findByBarcode(barcode: String) = dao.byBarcode(barcode.trim())?.toDomain()

    override suspend fun saveCategory(category: Category) = db.withTransaction {
        require(category.name.isNotBlank())
        require(!category.isDeleted || dao.categoryUses(category.id) == 0) { "Categoría en uso" }
        dao.save(CategoryEntity(category.id, category.name.trim(), category.createdAt, System.currentTimeMillis(), category.isDeleted))
    }
    override suspend fun saveUnit(unit: UnitOfMeasure) = db.withTransaction {
        require(unit.name.isNotBlank() && unit.abbreviation.isNotBlank())
        require(!unit.isDeleted || dao.unitUses(unit.id) == 0) { "Unidad en uso" }
        dao.save(UnitEntity(unit.id, unit.name.trim(), unit.abbreviation.trim(), unit.createdAt, System.currentTimeMillis(), unit.isDeleted))
    }
    override suspend fun saveContainer(container: Container) = db.withTransaction {
        require(container.number.isNotBlank())
        require(!container.isDeleted || dao.containerUses(container.id) == 0) { "Contenedor en uso" }
        dao.save(ContainerEntity(container.id, container.number.trim(), container.arrivalDate, container.supplier, container.notes, container.createdAt, System.currentTimeMillis(), container.isDeleted))
    }
    override suspend fun createProduct(product: Product) = db.withTransaction {
        val barcode = product.barcode.trim()
        require(barcode.isNotEmpty() && product.description.isNotBlank())
        require(product.stock >= 0 && product.minStock >= 0 && product.purchasePrice >= 0 && product.salePrice >= 0 && !product.isDeleted)
        require(dao.byBarcode(barcode) == null) { "Código duplicado" }
        require(dao.activeCategory(product.categoryId) == 1 && dao.activeUnit(product.unitId) == 1)
        require(product.containerId == null || dao.activeContainer(product.containerId) == 1)
        val now = System.currentTimeMillis()
        dao.insert(ProductEntity(product.id, barcode, product.description.trim(), product.unitId, product.categoryId, product.containerId, product.photoPath, product.purchasePrice, product.salePrice, product.stock, product.minStock, now, now, false))
        if (product.stock > 0) record(product.id, MovementType.ENTRY, product.stock, "Existencia inicial", null, now)
    }
    override suspend fun changeStock(productId: String, delta: Long, type: MovementType, reason: String) = db.withTransaction {
        require(reason.isNotBlank() && delta != 0L)
        require((type == MovementType.ENTRY && delta > 0) || (type == MovementType.LOSS && delta < 0) || type == MovementType.ADJUSTMENT)
        change(productId, delta, type, reason.trim(), null, System.currentTimeMillis())
    }
    override suspend fun updateProduct(product: Product) = db.withTransaction {
        val barcode = product.barcode.trim()
        require(barcode.isNotEmpty() && product.description.isNotBlank())
        require(product.minStock >= 0 && product.purchasePrice >= 0 && product.salePrice >= 0 && !product.isDeleted)
        require(dao.byBarcode(barcode)?.id.let { it == null || it == product.id }) { "Código duplicado" }
        require(dao.activeCategory(product.categoryId) == 1 && dao.activeUnit(product.unitId) == 1)
        require(product.containerId == null || dao.activeContainer(product.containerId) == 1)
        check(dao.updateProduct(product.id, barcode, product.description.trim(), product.unitId, product.categoryId, product.containerId, product.photoPath, product.purchasePrice, product.salePrice, product.minStock, System.currentTimeMillis()) == 1)
    }
    override suspend fun completeSale(number: String, customerName: String?, paymentMethod: String, discount: Long, lines: List<SaleLine>): Sale = db.withTransaction {
        require(number.isNotBlank() && paymentMethod.isNotBlank() && lines.isNotEmpty())
        require(lines.all { it.quantity > 0 } && lines.map { it.productId }.toSet().size == lines.size)
        val products = lines.map { line -> requireNotNull(dao.product(line.productId)) { "Producto no encontrado" }.also { require(it.stock >= line.quantity) { "Existencias insuficientes" } } }
        val subtotals = lines.zip(products).map { (line, product) -> Money.subtotal(product.salePrice, line.quantity) }
        val total = Money.total(subtotals, discount)
        val now = System.currentTimeMillis()
        val sale = Sale(number = number.trim(), date = now, customerName = customerName?.trim()?.takeIf { it.isNotEmpty() }, paymentMethod = paymentMethod.trim(), discount = discount, total = total)
        dao.insert(SaleEntity(sale.id, sale.number, now, sale.customerName, sale.paymentMethod, discount, total, sale.status.name, now, now, false))
        lines.forEachIndexed { index, line ->
            val item = SaleItem(saleId = sale.id, productId = line.productId, quantity = line.quantity, unitPrice = products[index].salePrice, subtotal = subtotals[index], createdAt = now)
            dao.insert(SaleItemEntity(item.id, item.saleId, item.productId, item.quantity, item.unitPrice, item.subtotal, now, now, false))
            change(line.productId, -line.quantity, MovementType.SALE, "Venta", sale.id, now)
        }
        sale
    }
    override suspend fun cancelSale(saleId: String) = db.withTransaction {
        val sale = requireNotNull(dao.sale(saleId)) { "Venta no encontrada" }
        require(sale.status == SaleStatus.COMPLETED.name) { "La venta ya está anulada" }
        val now = System.currentTimeMillis()
        dao.saleItems(saleId).forEach { change(it.productId, it.quantity, MovementType.ENTRY, "Anulación de venta", saleId, now) }
        check(dao.setSaleStatus(saleId, SaleStatus.CANCELLED.name, now) == 1)
    }
    private suspend fun change(id: String, delta: Long, type: MovementType, reason: String, reference: String?, now: Long) {
        val product = requireNotNull(dao.product(id)) { "Producto no encontrado" }
        val stock = Math.addExact(product.stock, delta)
        require(stock >= 0) { "Existencias insuficientes" }
        check(dao.setStock(id, stock, now) == 1)
        record(id, type, delta, reason, reference, now)
    }
    private suspend fun record(id: String, type: MovementType, quantity: Long, reason: String, reference: String?, now: Long) {
        dao.insert(MovementEntity(newId(), id, type.name, quantity, reason, reference, now, now, now, false))
    }
}
private fun ProductEntity.toDomain() = Product(id, barcode, description, unitId, categoryId, containerId, photoPath, purchasePrice, salePrice, stock, minStock, createdAt, updatedAt, isDeleted)
private fun SaleEntity.toDomain() = Sale(id, number, date, customerName, paymentMethod, discount, total, SaleStatus.valueOf(status), createdAt, updatedAt, isDeleted)
