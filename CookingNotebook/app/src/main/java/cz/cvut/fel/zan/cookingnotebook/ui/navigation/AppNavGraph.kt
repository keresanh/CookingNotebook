package cz.cvut.fel.zan.cookingnotebook.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import cz.cvut.fel.zan.cookingnotebook.ui.screens.detail.DetailScreen
import cz.cvut.fel.zan.cookingnotebook.ui.screens.editor.EditorScreen
import cz.cvut.fel.zan.cookingnotebook.ui.screens.favorites.FavoritesScreen
import cz.cvut.fel.zan.cookingnotebook.ui.screens.home.HomeScreen
import cz.cvut.fel.zan.cookingnotebook.ui.screens.search.SearchScreen
import cz.cvut.fel.zan.cookingnotebook.ui.screens.settings.SettingsScreen
import cz.cvut.fel.zan.cookingnotebook.ui.shared.SharedRecipeViewModel

/**
 * Main navigation graph of the application.
 * Handles navigation between all screens including home, search,
 * favorites, settings, recipe editor, and recipe details.
 *
 * @param navController Controller used to manage navigation and the back stack.
 * @param sharedVm Shared ViewModel used to share recipe state between screens.
 * @param modifier Modifier applied to the navigation host container.
 */
@Composable
fun AppNavGraph(
    navController: NavHostController,
    sharedVm: SharedRecipeViewModel,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        modifier = modifier
    ) {

        composable(Routes.HOME) {
            HomeScreen(
                sharedVm = sharedVm,
                onNavigateToDetail = { id ->
                    navController.navigate(Routes.detail(id)) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Routes.SEARCH) {
            SearchScreen(
                sharedVm = sharedVm,
                onNavigateToDetail = {
                    navController.navigate(Routes.detail(it))
                }
            )
        }

        composable(Routes.FAVORITES) {
            FavoritesScreen(
                sharedVm = sharedVm,
                onNavigateToDetail = {
                    navController.navigate(Routes.detail(it))
                }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen()
        }

        composable(Routes.EDITOR) {
            EditorScreen(
                recipeId = null,
                sharedVm = sharedVm,
                onNavigateUp = {
                    navController.navigateUp()
                }
            )
        }

        composable(
            route = Routes.EDITOR_EDIT,
            arguments = listOf(navArgument("recipeId") {
                type = NavType.LongType
            })
        ) { back ->
            EditorScreen(
                recipeId = back.arguments?.getLong("recipeId"),
                sharedVm = sharedVm,
                onNavigateUp = {
                    navController.navigateUp()
                }
            )
        }

        composable(
            route = Routes.DETAIL,
            arguments = listOf(navArgument("recipeId") { type = NavType.LongType })
        ) { backStackEntry ->
            DetailScreen(
                recipeId = backStackEntry.arguments?.getLong("recipeId") ?: 0L,
                sharedVm = sharedVm,
                onNavigateToEditor = { id ->
                    navController.navigate(Routes.editorEdit(id))
                    },
                onNavigateUp = {
                    navController.navigateUp()
                }
            )
        }
    }
}