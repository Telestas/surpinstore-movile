package cu.surpin.app.ui.reports

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cu.surpin.app.data.backup.Backup
import cu.surpin.app.data.backup.BackupRepository
import cu.surpin.app.data.backup.ImportMode
import cu.surpin.app.data.backup.ProductCsv
import cu.surpin.app.domain.repository.CatalogRepository
import cu.surpin.app.domain.repository.InventoryRepository
import cu.surpin.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel class ReportsViewModel @Inject constructor(@ApplicationContext private val context: Context, private val backup: BackupRepository, inventory: InventoryRepository, catalog: CatalogRepository, settings: SettingsRepository) : ViewModel() {
    val data = combine(inventory.products(), catalog.categories(), catalog.units(), settings.settings()) { products, categories, units, config -> ReportData(products, categories, units, config.lowStockThreshold, false, false) }.catch { emit(ReportData(loading = false, error = true)) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReportData())
    private val _preview = MutableStateFlow<Backup?>(null); val preview = _preview.asStateFlow()
    private val _busy = MutableStateFlow(false); val busy = _busy.asStateFlow()
    private val _error = MutableStateFlow(false); val error = _error.asStateFlow()
    private val _success = MutableStateFlow(false); val success = _success.asStateFlow()
    fun dismiss() { _error.value = false; _success.value = false }
    fun closePreview() { _preview.value = null }
    private fun work(block: suspend () -> Unit) { if (_busy.value) return; _busy.value = true; viewModelScope.launch { try { block() } catch (e: CancellationException) { throw e } catch (_: Exception) { _error.value = true } finally { _busy.value = false } } }
    fun exportBackup(uri: Uri) = work { val content = backup.export(); write(uri, content); _success.value = true }
    fun exportCsv(uri: Uri, selected: List<cu.surpin.app.domain.model.Product>) = work { val snapshot = data.value; write(uri, ProductCsv.export(selected, snapshot.categories, snapshot.units)); _success.value = true }
    fun load(uri: Uri) = work {
        val text = withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input)
            val output = java.io.ByteArrayOutputStream(); val buffer = ByteArray(8192)
            while (true) { val count = input.read(buffer); if (count < 0) break; require(output.size() + count <= 50_000_000); output.write(buffer, 0, count) }
            output.toString("UTF-8")
        } }
        _preview.value = withContext(Dispatchers.Default) { backup.preview(text) }
    }
    fun import(mode: ImportMode) { val item = _preview.value ?: return; work { backup.import(item, mode); _preview.value = null; _success.value = true } }
    private suspend fun write(uri: Uri, value: String) = withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(uri, "wt").use { stream -> requireNotNull(stream); stream.write(value.toByteArray(Charsets.UTF_8)) } }
}
data class ReportData(val products: List<cu.surpin.app.domain.model.Product> = emptyList(), val categories: List<cu.surpin.app.domain.model.Category> = emptyList(), val units: List<cu.surpin.app.domain.model.UnitOfMeasure> = emptyList(), val threshold: Long = 0, val loading: Boolean = true, val error: Boolean = false)
