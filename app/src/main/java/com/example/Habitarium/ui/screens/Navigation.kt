package com.example.Habitarium.ui.screens

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.navigation.NavController
import com.example.Habitarium.R

sealed class Screen(val route: String, @StringRes val labelRes: Int, val icon: ImageVector) {
    object Home     : Screen("home",     R.string.nav_home,    Icons.Outlined.Home)
    object Search   : Screen("search",   R.string.nav_search,  Icons.Outlined.Search)
    object Compare  : Screen("compare",  R.string.nav_compare, Icons.AutoMirrored.Outlined.CompareArrows)
    object Budget   : Screen("budget",   R.string.nav_budget,  Icons.Outlined.Description)
    object Account  : Screen("account",  R.string.nav_account, Icons.Outlined.Person)
}

val bottomNavItems = listOf(
    Screen.Home, Screen.Search, Screen.Compare, Screen.Budget, Screen.Account
)
fun NavController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = route != Screen.Home.route
    }
}

@Composable
fun HabitariumNavHost(
    navController: NavHostController,
    state: CatalogState,
    auth: AuthState,
    modifier: Modifier = Modifier
) {
    NavHost(navController = navController, modifier = modifier, startDestination = Screen.Home.route) {
        composable(Screen.Home.route)    { HomeScreen(navController, state) }
        composable(Screen.Search.route)  { SearchScreen(navController, state) }
        composable(Screen.Compare.route) { CompareScreen(navController, state) }
        composable(Screen.Budget.route)  { BudgetScreen(navController, state) }
        composable(Screen.Account.route) { AccountScreen(auth) }
    }
}

@Composable
fun HabitariumBottomBar(navController: NavHostController) {
    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route

    NavigationBar {
        bottomNavItems.forEach { screen ->
            val label = stringResource(screen.labelRes)
            NavigationBarItem(
                selected = currentRoute == screen.route,
                onClick  = { navController.navigateToTab(screen.route) },
                icon  = { Icon(screen.icon, contentDescription = label) },
                label = { Text(label) }
            )
        }
    }
}
