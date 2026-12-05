package cu.surpin.app.ui.navigation
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import cu.surpin.app.R
import cu.surpin.app.ui.catalog.CatalogScreen
import cu.surpin.app.ui.products.ProductsScreen
import cu.surpin.app.ui.sales.SalesScreen
import cu.surpin.app.ui.reports.ReportsScreen

private enum class Destination(val route: String, @StringRes val label: Int, val icon: ImageVector) {
    Home("home", R.string.home, Icons.Default.Home), Products("products", R.string.products, Icons.Default.Inventory2),
    Sales("sales", R.string.sales, Icons.Default.ShoppingCart), Reports("reports", R.string.reports, Icons.Default.Assessment), Settings("settings", R.string.settings, Icons.Default.Settings)
}
@androidx.camera.core.ExperimentalGetImage
@Composable fun SurpinNavigation() {
    val nav = rememberNavController()
    val current = nav.currentBackStackEntryAsState().value?.destination?.route
    Scaffold(bottomBar = { NavigationBar { Destination.entries.forEach { item ->
        NavigationBarItem(selected = current == item.route, onClick = { nav.navigate(item.route) { popUpTo(nav.graph.startDestinationId) { saveState = true }; launchSingleTop = true; restoreState = true } },
            icon = { Icon(item.icon, contentDescription = null) }, label = { Text(stringResource(item.label)) })
    } } }) { padding ->
        NavHost(navController = nav, startDestination = Destination.Home.route, modifier = Modifier.padding(padding)) {
            Destination.entries.forEach { item -> composable(item.route) { when (item) { Destination.Products -> ProductsScreen(); Destination.Sales -> SalesScreen(); Destination.Reports -> ReportsScreen(); else -> DestinationScreen(item, onCatalogs = { nav.navigate("catalogs") }) } } }
            composable("catalogs") { CatalogScreen(onBack = { nav.popBackStack() }) }
        }
    }
}
@Composable private fun DestinationScreen(destination: Destination, onCatalogs: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        if (destination == Destination.Home) {
            Image(painterResource(R.drawable.surpin_logo), contentDescription = stringResource(R.string.logo_description), modifier = Modifier.fillMaxWidth(0.7f).height(140.dp))
            Text(stringResource(R.string.home_title), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.home_description), style = MaterialTheme.typography.bodyLarge)
        } else if (destination == Destination.Settings) {
            Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(20.dp))
            Button(onClick = onCatalogs, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(stringResource(R.string.catalogs)) }
            Text(stringResource(R.string.catalogs_description), modifier = Modifier.padding(top = 8.dp))
        } else {
            Text(stringResource(destination.label), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.coming_soon), style = MaterialTheme.typography.bodyLarge)
        }
    }
}
