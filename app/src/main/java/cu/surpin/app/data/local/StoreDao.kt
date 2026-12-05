package cu.surpin.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao interface StoreDao {
    @Query("SELECT * FROM categories WHERE isDeleted = 0 ORDER BY name") fun categories(): Flow<List<CategoryEntity>>
    @Query("SELECT * FROM units WHERE isDeleted = 0 ORDER BY name") fun units(): Flow<List<UnitEntity>>
    @Query("SELECT * FROM containers WHERE isDeleted = 0 ORDER BY number") fun containers(): Flow<List<ContainerEntity>>
    @Query("SELECT * FROM products WHERE isDeleted = 0 ORDER BY description") fun products(): Flow<List<ProductEntity>>
    @Query("SELECT * FROM movements WHERE productId = :id AND isDeleted = 0 ORDER BY date DESC") fun movements(id: String): Flow<List<MovementEntity>>
    @Query("SELECT * FROM sales WHERE isDeleted = 0 ORDER BY date DESC") fun sales(): Flow<List<SaleEntity>>
    @Query("SELECT * FROM products WHERE barcode = :barcode AND isDeleted = 0 LIMIT 1") suspend fun byBarcode(barcode: String): ProductEntity?
    @Query("SELECT * FROM products WHERE id = :id AND isDeleted = 0") suspend fun product(id: String): ProductEntity?
    @Query("SELECT * FROM sales WHERE id = :id AND isDeleted = 0") suspend fun sale(id: String): SaleEntity?
    @Query("SELECT * FROM sale_items WHERE saleId = :id AND isDeleted = 0") suspend fun saleItems(id: String): List<SaleItemEntity>
    @Query("SELECT * FROM sale_items WHERE saleId = :id AND isDeleted = 0") fun observeSaleItems(id: String): Flow<List<SaleItemEntity>>
    @Query("SELECT COUNT(*) FROM products WHERE isDeleted = 0 AND categoryId = :id") suspend fun categoryUses(id: String): Int
    @Query("SELECT COUNT(*) FROM products WHERE isDeleted = 0 AND unitId = :id") suspend fun unitUses(id: String): Int
    @Query("SELECT COUNT(*) FROM products WHERE isDeleted = 0 AND containerId = :id") suspend fun containerUses(id: String): Int
    @Query("SELECT COUNT(*) FROM categories WHERE id = :id AND isDeleted = 0") suspend fun activeCategory(id: String): Int
    @Query("SELECT COUNT(*) FROM units WHERE id = :id AND isDeleted = 0") suspend fun activeUnit(id: String): Int
    @Query("SELECT COUNT(*) FROM containers WHERE id = :id AND isDeleted = 0") suspend fun activeContainer(id: String): Int
    @Upsert suspend fun save(category: CategoryEntity)
    @Upsert suspend fun save(unit: UnitEntity)
    @Upsert suspend fun save(container: ContainerEntity)
    @Insert suspend fun insert(product: ProductEntity)
    @Query("UPDATE products SET barcode = :barcode, description = :description, unitId = :unitId, categoryId = :categoryId, containerId = :containerId, photoPath = :photoPath, purchasePrice = :purchasePrice, salePrice = :salePrice, minStock = :minStock, updatedAt = :now WHERE id = :id AND isDeleted = 0")
    suspend fun updateProduct(id: String, barcode: String, description: String, unitId: String, categoryId: String, containerId: String?, photoPath: String?, purchasePrice: Long, salePrice: Long, minStock: Long, now: Long): Int
    @Insert suspend fun insert(movement: MovementEntity)
    @Insert suspend fun insert(sale: SaleEntity)
    @Insert suspend fun insert(item: SaleItemEntity)
    @Query("UPDATE products SET stock = :stock, updatedAt = :now WHERE id = :id AND isDeleted = 0") suspend fun setStock(id: String, stock: Long, now: Long): Int
    @Query("UPDATE sales SET status = :status, updatedAt = :now WHERE id = :id AND isDeleted = 0") suspend fun setSaleStatus(id: String, status: String, now: Long): Int
}
