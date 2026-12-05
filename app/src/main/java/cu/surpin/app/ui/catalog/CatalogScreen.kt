package cu.surpin.app.ui.catalog

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import cu.surpin.app.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun CatalogScreen(onBack: () -> Unit, viewModel: CatalogViewModel = hiltViewModel()) {
    val data by viewModel.data.collectAsState()
    val form by viewModel.form.collectAsState()
    val invalid by viewModel.invalid.collectAsState()
    val operationError by viewModel.operationError.collectAsState()
    var selected by remember { mutableIntStateOf(0) }
    var deleting by remember { mutableStateOf<CatalogEntry?>(null) }
    val kind = CatalogKind.entries[selected]
    val labels = listOf(R.string.categories, R.string.units, R.string.containers)
    val entries = when (kind) {
        CatalogKind.CATEGORY -> data.categories.map { CatalogEntry(it.id, it.name, "", it.createdAt) }
        CatalogKind.UNIT -> data.units.map { CatalogEntry(it.id, it.name, it.abbreviation, it.createdAt) }
        CatalogKind.CONTAINER -> data.containers.map { CatalogEntry(it.id, it.number, it.supplier.orEmpty(), it.createdAt, it.arrivalDate, it.notes) }
    }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(stringResource(R.string.catalogs)) }, navigationIcon = { TextButton(onClick = onBack) { Text(stringResource(R.string.back)) } })
        TabRow(selectedTabIndex = selected) { labels.forEachIndexed { index, label -> Tab(selected = selected == index, onClick = { selected = index }, text = { Text(stringResource(label)) }) } }
        when {
            data.loading -> Box(Modifier.fillMaxWidth().padding(24.dp)) { CircularProgressIndicator() }
            data.error -> Text(stringResource(R.string.catalog_error), Modifier.padding(24.dp), color = MaterialTheme.colorScheme.error)
            else -> {
                Button(onClick = { viewModel.open(kind) }, modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 52.dp)) { Text(stringResource(R.string.add)) }
                if (entries.isEmpty()) Text(stringResource(R.string.empty_catalog), Modifier.padding(24.dp))
                LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(entries, key = { it.id }) { entry ->
                        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) {
                            Text(entry.title, style = MaterialTheme.typography.titleMedium)
                            if (entry.subtitle.isNotBlank()) Text(entry.subtitle, style = MaterialTheme.typography.bodyMedium)
                            Row { TextButton(onClick = { viewModel.open(kind, entry) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.edit)) }; TextButton(onClick = { deleting = entry }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.delete)) } }
                        } }
                    }
                }
            }
        }
    }
    form?.let { current ->
        AlertDialog(onDismissRequest = viewModel::close, title = { Text(stringResource(if (current.entry == null) R.string.new_entry else R.string.edit_entry)) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = current.title, onValueChange = { viewModel.update(current.copy(title = it)) }, label = { Text(stringResource(if (current.kind == CatalogKind.CONTAINER) R.string.container_number else R.string.name)) }, singleLine = true)
                if (current.kind != CatalogKind.CATEGORY) OutlinedTextField(value = current.subtitle, onValueChange = { viewModel.update(current.copy(subtitle = it)) }, label = { Text(stringResource(if (current.kind == CatalogKind.UNIT) R.string.abbreviation else R.string.supplier)) }, singleLine = true)
                if (current.kind == CatalogKind.CONTAINER) {
                    OutlinedTextField(value = current.date, onValueChange = { viewModel.update(current.copy(date = it)) }, label = { Text(stringResource(R.string.arrival_date)) }, singleLine = true)
                    OutlinedTextField(value = current.notes, onValueChange = { viewModel.update(current.copy(notes = it)) }, label = { Text(stringResource(R.string.notes)) })
                }
                if (invalid) Text(stringResource(R.string.required_fields), color = MaterialTheme.colorScheme.error)
            } }, confirmButton = { TextButton(onClick = viewModel::save) { Text(stringResource(R.string.save)) } }, dismissButton = { TextButton(onClick = viewModel::close) { Text(stringResource(R.string.cancel)) } })
    }
    deleting?.let { entry -> AlertDialog(onDismissRequest = { deleting = null }, title = { Text(stringResource(R.string.delete_title)) }, text = { Text(stringResource(R.string.delete_confirm, entry.title)) }, confirmButton = { TextButton(onClick = { viewModel.delete(kind, entry); deleting = null }) { Text(stringResource(R.string.delete)) } }, dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) } }) }
    if (operationError) AlertDialog(onDismissRequest = viewModel::dismissError, title = { Text(stringResource(R.string.catalog_error)) }, text = { Text(stringResource(R.string.save_error)) }, confirmButton = { TextButton(onClick = viewModel::dismissError) { Text(stringResource(android.R.string.ok)) } })
}
