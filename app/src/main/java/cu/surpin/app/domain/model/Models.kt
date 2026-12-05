package cu.surpin.app.domain.model

import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()

data class Category(val id: String = newId(), val name: String, val createdAt: Long = System.currentTimeMillis(), val updatedAt: Long = createdAt, val isDeleted: Boolean = false)
data class UnitOfMeasure(val id: String = newId(), val name: String, val abbreviation: String, val createdAt: Long = System.currentTimeMillis(), val updatedAt: Long = createdAt, val isDeleted: Boolean = false)
data class Container(val id: String = newId(), val number: String, val arrivalDate: Long?, val supplier: String?, val notes: String?, val createdAt: Long = System.currentTimeMillis(), val updatedAt: Long = createdAt, val isDeleted: Boolean = false)
/** Amounts are thousandths of a unit; prices are cents per unit. */
data class Product(val id: String = newId(), val barcode: String, val description: String, val unitId: String, val categoryId: String, val containerId: String? = null, val photoPath: String? = null, val purchasePrice: Long, val salePrice: Long, val stock: Long = 0, val minStock: Long = 0, val createdAt: Long = System.currentTimeMillis(), val updatedAt: Long = createdAt, val isDeleted: Boolean = false)
enum class MovementType { ENTRY, SALE, ADJUSTMENT, LOSS }
data class StockMovement(val id: String = newId(), val productId: String, val type: MovementType, val quantity: Long, val reason: String, val referenceId: String? = null, val date: Long = System.currentTimeMillis(), val createdAt: Long = date, val updatedAt: Long = createdAt, val isDeleted: Boolean = false)
enum class SaleStatus { COMPLETED, CANCELLED }
data class Sale(val id: String = newId(), val number: String, val date: Long = System.currentTimeMillis(), val customerName: String? = null, val paymentMethod: String, val discount: Long, val total: Long, val status: SaleStatus = SaleStatus.COMPLETED, val createdAt: Long = date, val updatedAt: Long = createdAt, val isDeleted: Boolean = false)
data class SaleItem(val id: String = newId(), val saleId: String, val productId: String, val quantity: Long, val unitPrice: Long, val subtotal: Long, val createdAt: Long = System.currentTimeMillis(), val updatedAt: Long = createdAt, val isDeleted: Boolean = false)
data class SaleLine(val productId: String, val quantity: Long)
/** Exchange rate uses a decimal string to avoid floating point rounding. */
data class Settings(val companyName: String = "Surpin", val phone: String = "", val address: String = "", val logoPath: String? = null, val currency: String = "CUP", val exchangeRate: String = "1", val lowStockThreshold: Long = 0)
