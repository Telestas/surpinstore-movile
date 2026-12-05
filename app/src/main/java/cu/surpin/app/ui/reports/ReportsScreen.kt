package cu.surpin.app.ui.reports

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import cu.surpin.app.data.backup.ImportMode
import cu.surpin.app.ui.products.ProductViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun ReportsScreen(vm: ReportsViewModel = hiltViewModel()) {
    val data by vm.data.collectAsState(); val preview by vm.preview.collectAsState(); val busy by vm.busy.collectAsState(); val error by vm.error.collectAsState(); val success by vm.success.collectAsState()
    var showReport by remember { mutableStateOf(false) }; var category by remember { mutableStateOf("") }; var filter by remember { mutableIntStateOf(0) }; var replaceConfirm by remember { mutableStateOf(false) }
    val selected = data.products.filter { (category.isEmpty() || it.categoryId == category) && when (filter) { 1 -> it.stock <= maxOf(it.minStock, data.threshold); 2 -> it.stock == 0L; else -> true } }
    val createJson = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> if (uri != null) vm.exportBackup(uri) }
    val createCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri -> if (uri != null) vm.exportCsv(uri, selected) }
    val openJson = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.load(uri) }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!showReport) {
            Text(stringResource(R.string.reports), style = MaterialTheme.typography.headlineSmall)
            Button(onClick = { showReport = true }, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(R.string.inventory_report)) }
            OutlinedButton(onClick = { createJson.launch("surpin-respaldo.json") }, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(R.string.export_backup)) }
            OutlinedButton(onClick = { openJson.launch(arrayOf("application/json", "text/plain")) }, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(R.string.import_backup)) }
            if (busy) { CircularProgressIndicator(); Text(stringResource(R.string.operation_in_progress)) }
        } else {
            TextButton(onClick = { showReport = false }) { Text(stringResource(R.string.back)) }
            Text(stringResource(R.string.inventory_report), style = MaterialTheme.typography.headlineSmall)
            var expanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded, onExpandedChange = { expanded = it }) {
                OutlinedTextField(value = data.categories.firstOrNull { it.id == category }?.name ?: stringResource(R.string.all_categories), onValueChange = {}, readOnly = true, label = { Text(stringResource(R.string.category)) }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }, modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth())
                ExposedDropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.all_categories)) }, onClick = { category = ""; expanded = false })
                    data.categories.forEach { item -> DropdownMenuItem(text = { Text(item.name) }, onClick = { category = item.id; expanded = false }) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { listOf(R.string.all_stock, R.string.low_stock, R.string.out_of_stock).forEachIndexed { index, label -> FilterChip(selected = filter == index, onClick = { filter = index }, label = { Text(stringResource(label)) }) } }
            Button(onClick = { createCsv.launch("surpin-existencias.csv") }, enabled = !busy && !data.loading && !data.error, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.export_csv)) }
            when { data.loading -> CircularProgressIndicator(); data.error -> Text(stringResource(R.string.catalog_error)); selected.isEmpty() -> Text(stringResource(R.string.no_products)); else -> LazyColumn { items(selected, key = { it.id }) { p -> ListItem(headlineContent = { Text(p.description) }, supportingContent = { Text(data.categories.firstOrNull { it.id == p.categoryId }?.name.orEmpty()) }, trailingContent = { Text(ProductViewModel.decimal(p.stock, 3) + " " + data.units.firstOrNull { it.id == p.unitId }?.abbreviation.orEmpty()) }) } } }
        }
    }
    preview?.let { copy -> AlertDialog(onDismissRequest = vm::closePreview, title = { Text(stringResource(R.string.backup_preview_title)) }, text = { Text(stringResource(R.string.backup_preview, copy.products.size, copy.categories.size, copy.units.size, copy.containers.size, copy.sales.size, copy.movements.size)) }, confirmButton = { TextButton(onClick = { vm.import(ImportMode.MERGE) }, enabled = !busy) { Text(stringResource(R.string.merge_backup)) } }, dismissButton = { Row { TextButton(onClick = vm::closePreview) { Text(stringResource(R.string.cancel)) }; TextButton(onClick = { replaceConfirm = true }, enabled = !busy) { Text(stringResource(R.string.replace_backup)) } } }) }
    if (replaceConfirm) AlertDialog(onDismissRequest = { replaceConfirm = false }, title = { Text(stringResource(R.string.replace_title)) }, text = { Text(stringResource(R.string.replace_warning)) }, confirmButton = { TextButton(onClick = { replaceConfirm = false; vm.import(ImportMode.REPLACE) }) { Text(stringResource(R.string.replace_backup)) } }, dismissButton = { TextButton(onClick = { replaceConfirm = false }) { Text(stringResource(R.string.cancel)) } })
    if (error || success) AlertDialog(onDismissRequest = vm::dismiss, text = { Text(stringResource(if (error) R.string.backup_error else R.string.backup_success)) }, confirmButton = { TextButton(onClick = vm::dismiss) { Text(stringResource(android.R.string.ok)) } })
}
