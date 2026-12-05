package cu.surpin.app.data.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cu.surpin.app.domain.model.Settings
import cu.surpin.app.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.math.BigDecimal
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore(name = "settings")
@Singleton class LocalSettingsRepository @Inject constructor(@ApplicationContext private val context: Context) : SettingsRepository {
    private object Keys {
        val company = stringPreferencesKey("company")
        val phone = stringPreferencesKey("phone")
        val address = stringPreferencesKey("address")
        val logo = stringPreferencesKey("logo")
        val currency = stringPreferencesKey("currency")
        val rate = stringPreferencesKey("rate")
        val threshold = longPreferencesKey("threshold")
    }
    override fun settings() = context.settingsStore.data.map { p ->
        Settings(p[Keys.company] ?: "Surpin", p[Keys.phone] ?: "", p[Keys.address] ?: "", p[Keys.logo], p[Keys.currency] ?: "CUP", p[Keys.rate] ?: "1", p[Keys.threshold] ?: 0)
    }
    override suspend fun saveSettings(settings: Settings) {
        require(settings.companyName.isNotBlank() && settings.currency.isNotBlank() && settings.lowStockThreshold >= 0)
        require(settings.exchangeRate.toBigDecimalOrNull()?.let { it > BigDecimal.ZERO } == true)
        context.settingsStore.edit { p ->
            p[Keys.company] = settings.companyName.trim(); p[Keys.phone] = settings.phone.trim(); p[Keys.address] = settings.address.trim()
            if (settings.logoPath == null) p.remove(Keys.logo) else p[Keys.logo] = settings.logoPath
            p[Keys.currency] = settings.currency.trim(); p[Keys.rate] = settings.exchangeRate; p[Keys.threshold] = settings.lowStockThreshold
        }
    }
}
