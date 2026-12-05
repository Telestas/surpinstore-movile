package cu.surpin.app.ui.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cu.surpin.app.domain.model.Category
import cu.surpin.app.domain.model.Container
import cu.surpin.app.domain.model.UnitOfMeasure
import cu.surpin.app.domain.repository.CatalogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.ZoneOffset
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CatalogKind { CATEGORY, UNIT, CONTAINER }
data class CatalogData(val categories: List<Category> = emptyList(), val units: List<UnitOfMeasure> = emptyList(), val containers: List<Container> = emptyList(), val loading: Boolean = true, val error: Boolean = false)
data class CatalogEntry(val id: String, val title: String, val subtitle: String, val createdAt: Long, val date: Long? = null, val notes: String? = null)
data class EntryForm(val kind: CatalogKind, val entry: CatalogEntry? = null, val title: String = "", val subtitle: String = "", val date: String = "", val notes: String = "")
@HiltViewModel class CatalogViewModel @Inject constructor(private val repository: CatalogRepository) : ViewModel() {
    val data: StateFlow<CatalogData> = combine(repository.categories(), repository.units(), repository.containers()) { categories, units, containers -> CatalogData(categories, units, containers, loading = false) }
        .catch { emit(CatalogData(loading = false, error = true)) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CatalogData())
    private val _operationError = MutableStateFlow(false)
    val operationError = _operationError.asStateFlow()
    private val _form = MutableStateFlow<EntryForm?>(null)
    val form = _form.asStateFlow()
    private val _invalid = MutableStateFlow(false)
    val invalid = _invalid.asStateFlow()
    fun open(kind: CatalogKind, entry: CatalogEntry? = null) {
        _operationError.value = false; _invalid.value = false
        _form.value = EntryForm(kind, entry, entry?.title.orEmpty(), entry?.subtitle.orEmpty(), entry?.date?.let { java.time.Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString() }.orEmpty(), entry?.notes.orEmpty())
    }
    fun update(form: EntryForm) { _form.value = form; _invalid.value = false }
    fun close() { _form.value = null; _invalid.value = false }
    fun dismissError() { _operationError.value = false }
    fun save() {
        val form = _form.value ?: return
        val parsedDate = try { form.date.trim().takeIf { it.isNotEmpty() }?.let { LocalDate.parse(it).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() } } catch (_: java.time.DateTimeException) { _invalid.value = true; return }
        if (form.title.isBlank() || (form.kind == CatalogKind.UNIT && form.subtitle.isBlank())) { _invalid.value = true; return }
        viewModelScope.launch {
            try {
                val old = form.entry
                when (form.kind) {
                    CatalogKind.CATEGORY -> repository.saveCategory(if (old == null) Category(name = form.title) else Category(id = old.id, name = form.title, createdAt = old.createdAt))
                    CatalogKind.UNIT -> repository.saveUnit(if (old == null) UnitOfMeasure(name = form.title, abbreviation = form.subtitle) else UnitOfMeasure(id = old.id, name = form.title, abbreviation = form.subtitle, createdAt = old.createdAt))
                    CatalogKind.CONTAINER -> repository.saveContainer(if (old == null) Container(number = form.title, arrivalDate = parsedDate, supplier = form.subtitle.ifBlank { null }, notes = form.notes.ifBlank { null }) else Container(id = old.id, number = form.title, arrivalDate = parsedDate, supplier = form.subtitle.ifBlank { null }, notes = form.notes.ifBlank { null }, createdAt = old.createdAt))
                }
                close()
            } catch (e: CancellationException) { throw e } catch (_: Exception) { _operationError.value = true }
        }
    }
    fun delete(kind: CatalogKind, entry: CatalogEntry) { viewModelScope.launch {
        try {
            when (kind) {
                CatalogKind.CATEGORY -> repository.saveCategory(Category(id = entry.id, name = entry.title, createdAt = entry.createdAt, isDeleted = true))
                CatalogKind.UNIT -> repository.saveUnit(UnitOfMeasure(id = entry.id, name = entry.title, abbreviation = entry.subtitle, createdAt = entry.createdAt, isDeleted = true))
                CatalogKind.CONTAINER -> repository.saveContainer(Container(id = entry.id, number = entry.title, arrivalDate = entry.date, supplier = entry.subtitle.ifBlank { null }, notes = entry.notes, createdAt = entry.createdAt, isDeleted = true))
            }
        } catch (e: CancellationException) { throw e } catch (_: Exception) { _operationError.value = true }
    } }
}
