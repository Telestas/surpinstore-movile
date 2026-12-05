package cu.surpin.app.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import android.content.Intent
import android.provider.Settings as AndroidSettings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import cu.surpin.app.R
import cu.surpin.app.domain.model.Settings
import cu.surpin.app.ui.products.ProductPhotos
import cu.surpin.app.ui.products.ProductViewModel
import kotlinx.coroutines.launch

@Composable fun SettingsScreen(onCatalogs: () -> Unit, onBackups: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val state by vm.state.collectAsState(); val error by vm.error.collectAsState(); val saved by vm.saved.collectAsState(); val invalid by vm.invalid.collectAsState()
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineSmall)
        Button(onClick = onCatalogs, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(R.string.catalogs)) }
        OutlinedButton(onClick = onBackups, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(R.string.backup_access)) }
        Text(stringResource(R.string.update_notification_description), style = MaterialTheme.typography.bodyMedium)
        OutlinedButton(onClick = { context.startActivity(Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(R.string.update_notification_settings)) }
        when { state.loading -> { CircularProgressIndicator(); Text(stringResource(R.string.data_is_loading)) }; state.error -> Text(stringResource(R.string.settings_error), color = MaterialTheme.colorScheme.error); state.settings != null -> SettingsForm(state.settings, invalid, vm::save) }
    }
    if (error || saved) AlertDialog(onDismissRequest = vm::dismiss, text = { Text(stringResource(if (error) R.string.settings_error else R.string.settings_saved)) }, confirmButton = { TextButton(onClick = vm::dismiss) { Text(stringResource(android.R.string.ok)) } })
}
@Composable private fun SettingsForm(initial: Settings?, invalid: Boolean, save: (String, String, String, String?, String, String, String) -> Unit) {
    val value = initial ?: return
    var name by rememberSaveable { mutableStateOf(value.companyName) }; var phone by rememberSaveable { mutableStateOf(value.phone) }; var address by rememberSaveable { mutableStateOf(value.address) }; var logo by rememberSaveable { mutableStateOf(value.logoPath) }; var currency by rememberSaveable { mutableStateOf(value.currency) }; var rate by rememberSaveable { mutableStateOf(value.exchangeRate) }; var threshold by rememberSaveable { mutableStateOf(ProductViewModel.decimal(value.lowStockThreshold, 3)) }; var photoError by remember { mutableStateOf(false) }
    val context = LocalContext.current; val scope = rememberCoroutineScope()
    val chooser = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) scope.launch { try { logo = ProductPhotos.save(context, uri) } catch (_: Exception) { photoError = true } } }
    Text(stringResource(R.string.company_data), style = MaterialTheme.typography.titleLarge)
    OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.company_name)) }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(phone, { phone = it }, label = { Text(stringResource(R.string.phone)) }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(address, { address = it }, label = { Text(stringResource(R.string.address)) }, modifier = Modifier.fillMaxWidth())
    Text(stringResource(R.string.company_logo)); Row { TextButton(onClick = { chooser.launch("image/*") }) { Text(stringResource(R.string.choose_logo)) }; if (logo != null) TextButton(onClick = { logo = null }) { Text(stringResource(R.string.remove_logo)) } }
    if (photoError) Text(stringResource(R.string.settings_error), color = MaterialTheme.colorScheme.error)
    OutlinedTextField(currency, { currency = it }, label = { Text(stringResource(R.string.currency)) }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(rate, { rate = it }, label = { Text(stringResource(R.string.exchange_rate)) }, modifier = Modifier.fillMaxWidth(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal))
    OutlinedTextField(threshold, { threshold = it }, label = { Text(stringResource(R.string.stock_threshold)) }, modifier = Modifier.fillMaxWidth(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal))
    Text(stringResource(R.string.stock_threshold_help), style = MaterialTheme.typography.bodySmall)
    if (invalid) Text(stringResource(R.string.settings_invalid), color = MaterialTheme.colorScheme.error)
    Button(onClick = { save(name, phone, address, logo, currency, rate, threshold) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(R.string.save)) }
}
