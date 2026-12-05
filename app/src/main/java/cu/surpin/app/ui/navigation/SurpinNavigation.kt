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
import cu.surpin.app.ui.home.HomeScreen
import cu.surpin.app.ui.settings.SettingsScreen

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
            Destination.entries.forEach { item -> composable(item.route) { when (item) { Destination.Home -> HomeScreen(onNewProduct = { nav.navigate("new_product") }, onSell = { nav.navigate("new_sale") }, onReports = { nav.navigate("reports") }); Destination.Products -> ProductsScreen(); Destination.Sales -> SalesScreen(); Destination.Reports -> ReportsScreen(); Destination.Settings -> SettingsScreen(onCatalogs = { nav.navigate("catalogs") }, onBackups = { nav.navigate("reports") }) } } }
            composable("new_product") { ProductsScreen(initialNew = true) }
            composable("new_sale") { SalesScreen(initialNew = true) }
            composable("catalogs") { CatalogScreen(onBack = { nav.popBackStack() }) }
        }
    }
}
