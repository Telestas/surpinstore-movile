package cu.surpin.app.di

import android.content.Context
import androidx.room.Room
import cu.surpin.app.data.local.StoreDatabase
import cu.surpin.app.data.repository.LocalStoreRepository
import cu.surpin.app.data.settings.LocalSettingsRepository
import cu.surpin.app.domain.repository.CatalogRepository
import cu.surpin.app.domain.repository.InventoryRepository
import cu.surpin.app.domain.repository.SalesRepository
import cu.surpin.app.domain.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module @InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides @Singleton fun database(@ApplicationContext context: Context): StoreDatabase = Room.databaseBuilder(context, StoreDatabase::class.java, "surpin.db").addCallback(StoreDatabase.seed).build()
    @Provides fun dao(database: StoreDatabase) = database.storeDao()
}
@Module @InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds abstract fun catalog(repository: LocalStoreRepository): CatalogRepository
    @Binds abstract fun inventory(repository: LocalStoreRepository): InventoryRepository
    @Binds abstract fun sales(repository: LocalStoreRepository): SalesRepository
    @Binds abstract fun settings(repository: LocalSettingsRepository): SettingsRepository
}
