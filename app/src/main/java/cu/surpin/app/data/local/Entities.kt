package cu.surpin.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "categories") data class CategoryEntity(@PrimaryKey val id: String, val name: String, val createdAt: Long, val updatedAt: Long, val isDeleted: Boolean)
@Entity(tableName = "units") data class UnitEntity(@PrimaryKey val id: String, val name: String, val abbreviation: String, val createdAt: Long, val updatedAt: Long, val isDeleted: Boolean)
@Entity(tableName = "containers") data class ContainerEntity(@PrimaryKey val id: String, val number: String, val arrivalDate: Long?, val supplier: String?, val notes: String?, val createdAt: Long, val updatedAt: Long, val isDeleted: Boolean)
@Entity(tableName = "products", foreignKeys = [ForeignKey(entity = UnitEntity::class, parentColumns = ["id"], childColumns = ["unitId"]), ForeignKey(entity = CategoryEntity::class, parentColumns = ["id"], childColumns = ["categoryId"]), ForeignKey(entity = ContainerEntity::class, parentColumns = ["id"], childColumns = ["containerId"])], indices = [Index("unitId"), Index("categoryId"), Index("containerId"), Index("barcode")])
data class ProductEntity(@PrimaryKey val id: String, val barcode: String, val description: String, val unitId: String, val categoryId: String, val containerId: String?, val photoPath: String?, val purchasePrice: Long, val salePrice: Long, val stock: Long, val minStock: Long, val createdAt: Long, val updatedAt: Long, val isDeleted: Boolean)
@Entity(tableName = "movements", foreignKeys = [ForeignKey(entity = ProductEntity::class, parentColumns = ["id"], childColumns = ["productId"])], indices = [Index("productId"), Index("referenceId"), Index("date")])
data class MovementEntity(@PrimaryKey val id: String, val productId: String, val type: String, val quantity: Long, val reason: String, val referenceId: String?, val date: Long, val createdAt: Long, val updatedAt: Long, val isDeleted: Boolean)
@Entity(tableName = "sales", indices = [Index(value = ["number"], unique = true), Index("date")])
data class SaleEntity(@PrimaryKey val id: String, val number: String, val date: Long, val customerName: String?, val paymentMethod: String, val discount: Long, val total: Long, val status: String, val createdAt: Long, val updatedAt: Long, val isDeleted: Boolean)
@Entity(tableName = "sale_items", foreignKeys = [ForeignKey(entity = SaleEntity::class, parentColumns = ["id"], childColumns = ["saleId"]), ForeignKey(entity = ProductEntity::class, parentColumns = ["id"], childColumns = ["productId"])], indices = [Index("saleId"), Index("productId")])
data class SaleItemEntity(@PrimaryKey val id: String, val saleId: String, val productId: String, val quantity: Long, val unitPrice: Long, val subtotal: Long, val createdAt: Long, val updatedAt: Long, val isDeleted: Boolean)
