package cu.surpin.app.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import cu.surpin.app.R
import cu.surpin.app.domain.model.SaleStatus
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable fun HomeScreen(onNewProduct: () -> Unit, onSell: () -> Unit, onReports: () -> Unit, vm: HomeViewModel = hiltViewModel()) {
    val state by vm.data.collectAsState()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Image(painterResource(R.drawable.surpin_logo), contentDescription = stringResource(R.string.logo_description), modifier = Modifier.width(180.dp).height(80.dp))
        Text(stringResource(R.string.dashboard_title), style = MaterialTheme.typography.headlineSmall)
        when { state.loading -> { CircularProgressIndicator(); Text(stringResource(R.string.data_is_loading)) }; state.error -> Text(stringResource(R.string.dashboard_error), color = MaterialTheme.colorScheme.error); else -> {
            MetricCard(stringResource(R.string.today_sales), "${state.currency} ${state.todaySales}")
            MetricCard(stringResource(R.string.low_stock_count), state.lowCount.toString())
            MetricCard(stringResource(R.string.inventory_value), "${state.currency} ${state.inventoryValue}")
        } }
        Text(stringResource(R.string.quick_actions), style = MaterialTheme.typography.titleLarge)
        Button(onClick = onNewProduct, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(R.string.new_product)) }
        OutlinedButton(onClick = onSell, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(R.string.sell)) }
        OutlinedButton(onClick = onReports, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(R.string.reports)) }
    }
}
@Composable private fun MetricCard(label: String, value: String) { Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { Text(label, style = MaterialTheme.typography.bodyLarge); Text(value, style = MaterialTheme.typography.headlineSmall) } } }
