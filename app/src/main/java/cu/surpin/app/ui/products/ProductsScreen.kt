package cu.surpin.app.ui.products

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import cu.surpin.app.R
import cu.surpin.app.domain.model.MovementType
import cu.surpin.app.domain.model.Product
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@androidx.camera.core.ExperimentalGetImage
@Composable fun ProductsScreen(initialNew: Boolean = false, vm: ProductViewModel = hiltViewModel()) {
    LaunchedEffect(initialNew) { if (initialNew) vm.edit() }
    val data by vm.data.collectAsState(); val form by vm.form.collectAsState(); val duplicate by vm.duplicate.collectAsState(); val selected by vm.selected.collectAsState(); val invalid by vm.invalid.collectAsState(); val error by vm.error.collectAsState(); val movements by vm.movements.collectAsState()
    val currentForm = form
    var scan by remember { mutableStateOf(false) }; var query by remember { mutableStateOf("") }; var filter by remember { mutableStateOf("") }; var adjusting by remember { mutableStateOf(false) }
    val product = data.products.firstOrNull { it.id == selected }
    if (scan) { BarcodeScanner(onResult = { value -> scan = false; currentForm?.let { vm.update(it.copy(barcode = value)) } }, onBack = { scan = false }); return }
    when {
        currentForm != null -> ProductFormScreen(currentForm, data, duplicate, invalid, onChange = vm::update, onSave = vm::save, onBack = vm::closeForm, onScan = { scan = true }, onViewDuplicate = { duplicate?.let { vm.showProduct(it.id) } }, onAddDuplicate = { duplicate?.let { vm.showProduct(it.id); adjusting = true } })
        product != null -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = { vm.showProduct(null) }) { Text(stringResource(R.string.back)) }
            Text(stringResource(R.string.product_detail), style = MaterialTheme.typography.headlineSmall)
            ProductPhoto(product.photoPath)
            Text(product.description, style = MaterialTheme.typography.headlineSmall)
            Text(product.barcode)
            Text(stringResource(R.string.stock_value, ProductViewModel.decimal(product.stock, 3)))
            if (product.stock <= maxOf(product.minStock, data.threshold)) Text(stringResource(R.string.low_stock), color = MaterialTheme.colorScheme.error)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Button(onClick = { vm.edit(product) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.edit)) }; OutlinedButton(onClick = { adjusting = true }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.adjust_stock)) } }
            Text(stringResource(R.string.movement_history), style = MaterialTheme.typography.titleLarge)
            if (movements.isEmpty()) Text(stringResource(R.string.no_movements))
            movements.forEach { movement -> Text("${DateFormat.getDateTimeInstance().format(Date(movement.date))} · ${ProductViewModel.decimal(movement.quantity, 3)} · ${movement.reason}") }
        }
        else -> Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.products), style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.search_product)) }, singleLine = true)
            Selector(stringResource(R.string.category), filter, listOf("" to stringResource(R.string.all_categories)) + data.categories.map { it.id to it.name }) { filter = it }
            Button(onClick = { vm.edit() }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(R.string.new_product)) }
            when { data.loading -> CircularProgressIndicator(); data.error -> Text(stringResource(R.string.catalog_error)); else -> {
                val filtered = data.products.filter { (filter.isBlank() || it.categoryId == filter) && (it.description.contains(query, true) || it.barcode.contains(query, true)) }
                if (filtered.isEmpty()) Text(stringResource(R.string.no_products))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) { items(filtered, key = { it.id }) { item -> Card(onClick = { vm.showProduct(item.id) }, modifier = Modifier.fillMaxWidth()) { Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) { ProductPhoto(item.photoPath, Modifier.size(64.dp)); Column { Text(item.description, style = MaterialTheme.typography.titleMedium); Text(stringResource(R.string.stock_value, ProductViewModel.decimal(item.stock, 3))); if (item.stock <= maxOf(item.minStock, data.threshold)) Text(stringResource(R.string.low_stock), color = MaterialTheme.colorScheme.error) } } } } }
            } }
        }
    }
    if (adjusting && product != null) AdjustmentDialog(invalid, onDismiss = { adjusting = false }, onConfirm = { amount, type, reason -> vm.adjust(product.id, amount, type, reason) { adjusting = false } })
    if (error) AlertDialog(onDismissRequest = vm::dismissError, title = { Text(stringResource(R.string.catalog_error)) }, text = { Text(stringResource(R.string.product_error)) }, confirmButton = { TextButton(onClick = vm::dismissError) { Text(stringResource(android.R.string.ok)) } })
}

@Composable private fun ProductFormScreen(form: ProductForm, data: ProductLists, duplicate: Product?, invalid: Boolean, onChange: (ProductForm) -> Unit, onSave: () -> Unit, onBack: () -> Unit, onScan: () -> Unit, onViewDuplicate: () -> Unit, onAddDuplicate: () -> Unit) {
    val context = LocalContext.current; val scope = rememberCoroutineScope(); var photoError by remember { mutableStateOf(false) }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) scope.launch { try { onChange(form.copy(photoPath = ProductPhotos.save(context, uri))) } catch (_: Exception) { photoError = true } } }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap -> if (bitmap != null) scope.launch { try { onChange(form.copy(photoPath = ProductPhotos.save(context, bitmap))) } catch (_: Exception) { photoError = true } } }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> if (granted) camera.launch(null) else photoError = true }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
        Text(stringResource(if (form.original == null) R.string.new_product else R.string.edit_entry), style = MaterialTheme.typography.headlineSmall)
        if (data.categories.isEmpty() || data.units.isEmpty()) Text(stringResource(R.string.need_catalogs), color = MaterialTheme.colorScheme.error)
        OutlinedTextField(form.barcode, { onChange(form.copy(barcode = it)) }, label = { Text(stringResource(R.string.barcode)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedButton(onClick = onScan, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.scan)) }
        if (duplicate != null) { Text(stringResource(R.string.duplicate_code, duplicate.description), color = MaterialTheme.colorScheme.error); Row { TextButton(onClick = onViewDuplicate) { Text(stringResource(R.string.see_product)) }; TextButton(onClick = onAddDuplicate) { Text(stringResource(R.string.add_quantity)) } } }
        OutlinedTextField(form.description, { onChange(form.copy(description = it)) }, label = { Text(stringResource(R.string.description)) }, modifier = Modifier.fillMaxWidth())
        Selector(stringResource(R.string.category), form.categoryId, data.categories.map { it.id to it.name }) { onChange(form.copy(categoryId = it)) }
        Selector(stringResource(R.string.unit), form.unitId, data.units.map { it.id to it.name }) { onChange(form.copy(unitId = it)) }
        Selector(stringResource(R.string.container_optional), form.containerId.orEmpty(), listOf("" to stringResource(R.string.no_container)) + data.containers.map { it.id to it.number }) { onChange(form.copy(containerId = it.ifEmpty { null })) }
        if (form.original == null) NumberField(form.quantity, { onChange(form.copy(quantity = it)) }, R.string.quantity)
        NumberField(form.purchase, { onChange(form.copy(purchase = it)) }, R.string.purchase_price)
        NumberField(form.sale, { onChange(form.copy(sale = it)) }, R.string.sale_price)
        NumberField(form.minStock, { onChange(form.copy(minStock = it)) }, R.string.min_stock)
        ProductPhoto(form.photoPath)
        Row { TextButton(onClick = { gallery.launch("image/*") }) { Text(stringResource(R.string.gallery)) }; TextButton(onClick = { cameraPermission.launch(android.Manifest.permission.CAMERA) }) { Text(stringResource(R.string.camera_photo)) } }
        if (photoError) Text(stringResource(R.string.product_error), color = MaterialTheme.colorScheme.error)
        if (invalid) Text(stringResource(R.string.invalid_product), color = MaterialTheme.colorScheme.error)
        Button(onClick = onSave, enabled = duplicate == null, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(R.string.save)) }
    }
}
@Composable private fun NumberField(value: String, change: (String) -> Unit, label: Int, signed: Boolean = false) { OutlinedTextField(value, change, label = { Text(stringResource(label)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = if (signed) androidx.compose.ui.text.input.KeyboardType.Text else androidx.compose.ui.text.input.KeyboardType.Decimal)) }
@Composable private fun ProductPhoto(path: String?, modifier: Modifier = Modifier.size(120.dp)) { val bitmap = remember(path) { path?.let { BitmapFactory.decodeFile(it)?.asImageBitmap() } }; if (bitmap != null) Image(bitmap, contentDescription = stringResource(R.string.photo_description), modifier = modifier) else Box(modifier) { Text(stringResource(R.string.no_photo), style = MaterialTheme.typography.bodySmall) } }
@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun Selector(label: String, value: String, values: List<Pair<String, String>>, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(value = values.firstOrNull { it.first == value }?.second.orEmpty(), onValueChange = {}, readOnly = true, label = { Text(label) }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }, modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth())
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) { values.forEach { (id, name) -> DropdownMenuItem(text = { Text(name) }, onClick = { onSelect(id); expanded = false }) } }
    }
}
@Composable private fun AdjustmentDialog(invalid: Boolean, onDismiss: () -> Unit, onConfirm: (String, MovementType, String) -> Unit) {
    var amount by remember { mutableStateOf("") }; var reason by remember { mutableStateOf("") }; var type by remember { mutableStateOf(MovementType.ENTRY) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.adjust_stock)) }, text = { Column(Modifier.verticalScroll(rememberScrollState())) {
        Selector(stringResource(R.string.adjust_stock), type.name, listOf(MovementType.ENTRY.name to stringResource(R.string.entry), MovementType.LOSS.name to stringResource(R.string.loss), MovementType.ADJUSTMENT.name to stringResource(R.string.adjustment))) { type = MovementType.valueOf(it) }
        NumberField(amount, { amount = it }, R.string.quantity, signed = type == MovementType.ADJUSTMENT); Text(stringResource(R.string.stock_amount_hint), style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(reason, { reason = it }, label = { Text(stringResource(R.string.reason)) }); if (invalid) Text(stringResource(R.string.invalid_product), color = MaterialTheme.colorScheme.error)
    } }, confirmButton = { TextButton(onClick = { onConfirm(amount, type, reason) }) { Text(stringResource(R.string.save)) } }, dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } })
}
