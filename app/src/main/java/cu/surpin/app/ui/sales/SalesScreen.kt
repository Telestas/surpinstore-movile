package cu.surpin.app.ui.sales

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import cu.surpin.app.R
import cu.surpin.app.domain.model.SaleStatus
import cu.surpin.app.ui.products.BarcodeScanner
import cu.surpin.app.ui.products.ProductViewModel
import java.text.DateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import kotlinx.coroutines.launch

@androidx.camera.core.ExperimentalGetImage
@Composable fun SalesScreen(initialNew: Boolean = false, vm: SalesViewModel = hiltViewModel()) {
    val products by vm.products.collectAsState(); val history by vm.history.collectAsState(); val cart by vm.cart.collectAsState(); val id by vm.saleId.collectAsState(); val items by vm.items.collectAsState(); val settings by vm.settings.collectAsState(); val error by vm.error.collectAsState(); val invalid by vm.invalid.collectAsState(); val missing by vm.missing.collectAsState()
    val busy by vm.busy.collectAsState()
    var mode by remember { mutableStateOf(if (initialNew) "cart" else "home") }; var query by remember { mutableStateOf("") }; var scan by remember { mutableStateOf(false) }; var customer by remember { mutableStateOf("") }; var payment by remember { mutableStateOf("") }; var discount by remember { mutableStateOf("0") }; var confirmCancel by remember { mutableStateOf(false) }; var invoiceError by remember { mutableStateOf(false) }; var dateFrom by remember { mutableStateOf("") }; var dateTo by remember { mutableStateOf("") }
    val context = LocalContext.current; val scope = rememberCoroutineScope(); val sale = history.firstOrNull { it.id == id }
    if (scan) { BarcodeScanner(onResult = { scan = false; vm.addCode(it) }, onBack = { scan = false }); return }
    if (sale != null && mode == "detail") {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = { vm.selectSale(null); mode = "history" }) { Text(stringResource(R.string.back)) }
            Text(stringResource(R.string.sale_number, sale.number), style = MaterialTheme.typography.headlineSmall)
            Text(DateFormat.getDateTimeInstance().format(Date(sale.date)))
            Text(stringResource(if (sale.status == SaleStatus.CANCELLED) R.string.sale_cancelled else R.string.sale_complete))
            sale.customerName?.let { Text(stringResource(R.string.invoice_client, it)) }
            Text(stringResource(R.string.invoice_payment, sale.paymentMethod))
            items.forEach { item -> val product = products.firstOrNull { it.id == item.productId }; Text(product?.description ?: stringResource(R.string.missing_product)); Text(stringResource(R.string.invoice_item, ProductViewModel.decimal(item.quantity, 3), money(settings.currency, item.unitPrice), money(settings.currency, item.subtotal))) }
            Text(stringResource(R.string.invoice_discount, money(settings.currency, sale.discount)))
            Text(stringResource(R.string.invoice_total, money(settings.currency, sale.total)), style = MaterialTheme.typography.titleLarge)
            Button(onClick = { scope.launch { try { InvoicePdf.share(context, sale, items, products, settings) } catch (_: Exception) { invoiceError = true } } }, enabled = items.isNotEmpty(), modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(R.string.share_invoice)) }
            if (sale.status == SaleStatus.COMPLETED) OutlinedButton(onClick = { confirmCancel = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(R.string.cancel_sale)) }
        }
    } else when (mode) {
        "home" -> Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.sales), style = MaterialTheme.typography.headlineSmall)
            Button(onClick = { mode = "cart" }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(stringResource(R.string.new_sale)) }
            OutlinedButton(onClick = { mode = "history" }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(stringResource(R.string.sales_history)) }
        }
        "history" -> Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { mode = "home" }) { Text(stringResource(R.string.back)) }
            Text(stringResource(R.string.sales_history), style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(dateFrom, { dateFrom = it }, label = { Text(stringResource(R.string.filter_from)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(dateTo, { dateTo = it }, label = { Text(stringResource(R.string.filter_to)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            val from = parseDate(dateFrom); val to = parseDate(dateTo); val datesInvalid = (dateFrom.isNotBlank() && from == null) || (dateTo.isNotBlank() && to == null) || (from != null && to != null && from > to)
            if (datesInvalid) Text(stringResource(R.string.required_fields), color = MaterialTheme.colorScheme.error)
            val entries = if (datesInvalid) emptyList() else history.filter { saleItem -> val date = Instant.ofEpochMilli(saleItem.date).atZone(ZoneId.systemDefault()).toLocalDate(); (from == null || date >= from) && (to == null || date <= to) }
            if (entries.isEmpty() && !datesInvalid) Text(stringResource(R.string.empty_sales))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) { items(entries, key = { it.id }) { entry -> Card(onClick = { vm.selectSale(entry.id); mode = "detail" }, modifier = Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { Text(stringResource(R.string.sale_number, entry.number)); Text(DateFormat.getDateTimeInstance().format(Date(entry.date))); Text(money(settings.currency, entry.total)); if (entry.status == SaleStatus.CANCELLED) Text(stringResource(R.string.sale_cancelled)) } } } }
        }
        "picker" -> Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { mode = "cart" }) { Text(stringResource(R.string.back)) }
            Text(stringResource(R.string.select_product), style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(query, { query = it }, label = { Text(stringResource(R.string.search_product)) }, modifier = Modifier.fillMaxWidth())
            OutlinedButton(onClick = { scan = true }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.scan_product)) }
            LazyColumn { items(products.filter { it.description.contains(query, true) || it.barcode.contains(query, true) }, key = { it.id }) { p -> ListItem(headlineContent = { Text(p.description) }, supportingContent = { Text(stringResource(R.string.stock_value, ProductViewModel.decimal(p.stock, 3))) }, trailingContent = { TextButton(onClick = { vm.add(p); mode = "cart" }, enabled = p.stock > 0) { Text(stringResource(R.string.add)) } }) } }
        }
        "cart" -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TextButton(onClick = { mode = "home" }) { Text(stringResource(R.string.back)) }
            Text(stringResource(R.string.cart), style = MaterialTheme.typography.headlineSmall)
            if (cart.isEmpty()) Text(stringResource(R.string.empty_cart))
            cart.forEach { (productId, amount) -> val product = products.firstOrNull { it.id == productId }; if (product != null) { Card { Column(Modifier.fillMaxWidth().padding(12.dp)) { Text(product.description, style = MaterialTheme.typography.titleMedium); Text(money(settings.currency, product.salePrice)); OutlinedTextField(amount, { vm.setQuantity(productId, it) }, label = { Text(stringResource(R.string.quantity)) }, singleLine = true, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)); TextButton(onClick = { vm.remove(productId) }) { Text(stringResource(R.string.remove)) } } } } }
            OutlinedButton(onClick = { mode = "picker" }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.select_product)) }
            OutlinedTextField(customer, { customer = it }, label = { Text(stringResource(R.string.customer_optional)) }, modifier = Modifier.fillMaxWidth())
            val cash = stringResource(R.string.cash); val transfer = stringResource(R.string.transfer); val other = stringResource(R.string.other_payment)
            Text(stringResource(R.string.payment_method)); Row { listOf(cash, transfer, other).forEach { method -> FilterChip(selected = payment == method, onClick = { payment = method }, label = { Text(method) }, modifier = Modifier.padding(end = 4.dp)) } }
            OutlinedTextField(discount, { discount = it }, label = { Text(stringResource(R.string.discount)) }, modifier = Modifier.fillMaxWidth(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal))
            val total = vm.total(discount); Text(stringResource(R.string.total) + ": " + (total?.let { money(settings.currency, it) } ?: "—"), style = MaterialTheme.typography.titleLarge)
            if (invalid) Text(stringResource(R.string.invalid_sale), color = MaterialTheme.colorScheme.error)
            Button(onClick = { vm.complete(customer, payment, discount) { mode = "detail"; customer = ""; payment = ""; discount = "0" } }, enabled = !busy && cart.isNotEmpty() && payment.isNotBlank(), modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(R.string.confirm_sale)) }
        }
    }
    if (confirmCancel && sale != null) AlertDialog(onDismissRequest = { confirmCancel = false }, title = { Text(stringResource(R.string.cancel_sale)) }, text = { Text(stringResource(R.string.confirm_cancel_sale)) }, confirmButton = { TextButton(onClick = { vm.cancel(sale.id); confirmCancel = false }) { Text(stringResource(R.string.cancel_sale)) } }, dismissButton = { TextButton(onClick = { confirmCancel = false }) { Text(stringResource(R.string.cancel)) } })
    if (error || missing || invoiceError) AlertDialog(onDismissRequest = { vm.clearError(); invoiceError = false }, text = { Text(stringResource(if (invoiceError) R.string.invoice_error else if (missing) R.string.not_found else R.string.sale_error)) }, confirmButton = { TextButton(onClick = { vm.clearError(); invoiceError = false }) { Text(stringResource(android.R.string.ok)) } })
}
private fun money(currency: String, amount: Long) = "$currency ${ProductViewModel.decimal(amount, 2)}"
private fun parseDate(value: String): LocalDate? = try { value.trim().takeIf { it.isNotEmpty() }?.let(LocalDate::parse) } catch (_: java.time.DateTimeException) { null }
