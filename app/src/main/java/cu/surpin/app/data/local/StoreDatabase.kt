package cu.surpin.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.UUID

@Database(entities = [CategoryEntity::class, UnitEntity::class, ContainerEntity::class, ProductEntity::class, MovementEntity::class, SaleEntity::class, SaleItemEntity::class], version = 1, exportSchema = false)
abstract class StoreDatabase : RoomDatabase() {
    abstract fun storeDao(): StoreDao
    companion object {
        val seed = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                // Room does not expose partial indexes in its annotation API.
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS products_active_barcode ON products(barcode) WHERE isDeleted = 0")
                val now = System.currentTimeMillis()
                listOf("Unidad" to "u", "Caja" to "caja", "Paquete" to "paq", "Kilogramo" to "kg", "Libra" to "lb", "Litro" to "l", "Metro" to "m").forEach { (name, abbreviation) ->
                    db.execSQL("INSERT INTO units(id,name,abbreviation,createdAt,updatedAt,isDeleted) VALUES(?,?,?,?,?,0)", arrayOf(UUID.randomUUID().toString(), name, abbreviation, now, now))
                }
                listOf("Alimentos", "Hogar", "Otros").forEach { name ->
                    db.execSQL("INSERT INTO categories(id,name,createdAt,updatedAt,isDeleted) VALUES(?,?,?,?,0)", arrayOf(UUID.randomUUID().toString(), name, now, now))
                }
            }
        }
    }
}
