package cu.surpin.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cu.surpin.app.domain.model.Settings
import cu.surpin.app.domain.repository.SettingsRepository
import cu.surpin.app.ui.products.ProductViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class SettingsState(val settings: Settings? = null, val loading: Boolean = true, val error: Boolean = false)
@HiltViewModel class SettingsViewModel @Inject constructor(private val repository: SettingsRepository) : ViewModel() {
    val state = repository.settings().map { SettingsState(it, false, false) }.catch { emit(SettingsState(loading = false, error = true)) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsState())
    private val _invalid = MutableStateFlow(false); val invalid = _invalid.asStateFlow()
    private val _error = MutableStateFlow(false); val error = _error.asStateFlow()
    private val _saved = MutableStateFlow(false); val saved = _saved.asStateFlow()
    fun dismiss() { _error.value = false; _saved.value = false }
    fun save(name: String, phone: String, address: String, logo: String?, currency: String, rate: String, threshold: String) {
        val parsed = ProductViewModel.parse(threshold, 3)
        if (name.isBlank() || currency.isBlank() || rate.replace(',', '.').toBigDecimalOrNull()?.signum() != 1 || parsed == null || parsed < 0) { _invalid.value = true; return }
        _invalid.value = false
        viewModelScope.launch { try { repository.saveSettings(Settings(name, phone, address, logo, currency, rate.replace(',', '.'), parsed)); _saved.value = true } catch (e: CancellationException) { throw e } catch (_: Exception) { _error.value = true } }
    }
}
