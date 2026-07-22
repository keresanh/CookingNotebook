package cz.cvut.fel.zan.cookingnotebook.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import cz.cvut.fel.zan.cookingnotebook.CookingNotebookApplication
import cz.cvut.fel.zan.cookingnotebook.R
import cz.cvut.fel.zan.cookingnotebook.ui.navigation.AppNavGraph
import cz.cvut.fel.zan.cookingnotebook.ui.navigation.BottomNavigationBar
import cz.cvut.fel.zan.cookingnotebook.ui.navigation.Routes
import cz.cvut.fel.zan.cookingnotebook.ui.shared.SharedRecipeViewModel
import cz.cvut.fel.zan.cookingnotebook.ui.theme.CookingNotebookTheme
import kotlinx.coroutines.launch
import kotlin.collections.contains

/**
 * Routes that display the bottom navigation bar.
 * Used to determine whether the bottom navigation should be visible for the current destination.
 */
private val bottomBarRoutes = setOf(
    Routes.HOME,
    Routes.SEARCH,
    Routes.FAVORITES,
    Routes.SETTINGS
)

/**
 * Extension property for safely extracting a recipe ID from a [NavBackStackEntry].
 *
 * Returns:
 * - recipe ID if it exists and is greater than 0
 * - `null` otherwise
 */
private val NavBackStackEntry?.longArg: Long?
    get() = this?.arguments?.getLong("recipeId")?.takeIf { it > 0L }

/**
 * Main application composable responsible for:
 * - applying the app theme
 * - configuring navigation
 * - displaying scaffold components
 * - handling global selection mode
 * - showing snackbars
 * - processing deep links
 *
 * Features:
 * - Bottom navigation
 * - Top app bar
 * - Undo delete snackbar
 * - Recipe selection mode
 * - Floating action button for editing
 * - Deep link navigation support
 *
 * @param deepLinkRecipeId optional recipe ID received from a deep link
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CookingNotebookApp(
    deepLinkRecipeId: Long? = null
) {
    val app = LocalContext.current.applicationContext as CookingNotebookApplication

    val isDarkMode by app.container.themePreferencesManager.isDarkMode
        .collectAsStateWithLifecycle(initialValue = false)

    val context = LocalContext.current

    CookingNotebookTheme(darkTheme = isDarkMode) {
        val navController = rememberNavController()
        val snackbarState = remember { SnackbarHostState() }
        val coroutineScope = rememberCoroutineScope()
        val sharedVm: SharedRecipeViewModel = viewModel(
            factory = SharedRecipeViewModel.factory(app)
        )

        val snackbarDeletedMsg = stringResource(R.string.snackbar_deleted, sharedVm.selectedCount)
        val snackbarUndoLabel  = stringResource(R.string.snackbar_undo)

        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route
        val showBottomBar = currentRoute in bottomBarRoutes
        val showUpButton = !showBottomBar && !sharedVm.isSelectionMode
        val isOnDetail = currentRoute == Routes.DETAIL
        val detailRecipeId = if (isOnDetail) navBackStackEntry.longArg else null

        BackHandler(enabled = sharedVm.isSelectionMode) {
            sharedVm.clearSelection()
        }

        LaunchedEffect(deepLinkRecipeId) {
            if (deepLinkRecipeId != null) {
                navController.navigate(Routes.detail(deepLinkRecipeId))
            }
        }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarState) },
            topBar = {
                TopAppBar(
                    title = {
                        if (sharedVm.isSelectionMode) {
                            Text(stringResource(R.string.selection_count, sharedVm.selectedCount))
                        } else {
                            Text(stringResource(R.string.app_name))
                        }
                    },
                    navigationIcon = {
                        when {
                            sharedVm.isSelectionMode -> {
                                IconButton(onClick = { sharedVm.clearSelection() }) {
                                    Icon(
                                        painter = painterResource(R.drawable.close_24dp_e3e3e3_fill0_wght400_grad0_opsz24),
                                        contentDescription = stringResource(R.string.selection_clear)
                                    )
                                }
                            }

                            showUpButton -> {
                                IconButton(
                                    onClick = {
                                        if (currentRoute == Routes.DETAIL && detailRecipeId == null) {
                                            sharedVm.clearRandomRecipe()
                                        }

                                        navController.navigateUp()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringResource(R.string.action_back)
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        if (sharedVm.isSelectionMode) {
                            IconButton(onClick = {
                                val deleted = sharedVm.deleteSelectedAndGetDeleted()
                                coroutineScope.launch {
                                    val result = snackbarState.showSnackbar(
                                        message = snackbarDeletedMsg,
                                        actionLabel = snackbarUndoLabel,
                                        duration = SnackbarDuration.Short
                                    )

                                    when (result) {
                                        SnackbarResult.ActionPerformed -> {
                                            sharedVm.restoreRecipes(deleted)
                                        }
                                        SnackbarResult.Dismissed -> {
                                        }
                                    }
                                }
                            }) {
                                Icon(
                                    painter = painterResource(R.drawable.delete_24dp_e3e3e3_fill0_wght400_grad0_opsz24),
                                    contentDescription = stringResource(R.string.selection_delete)
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (showBottomBar) BottomNavigationBar(navController = navController)
            },
            floatingActionButton = {
                if (isOnDetail && detailRecipeId != null && !sharedVm.isSelectionMode) {
                    FloatingActionButton(onClick = {
                        navController.navigate(
                            Routes.editorEdit(
                                detailRecipeId
                            )
                        )
                    }) {
                        Icon(
                            painter = painterResource(R.drawable.edit_24dp_e3e3e3_fill0_wght400_grad0_opsz24),
                            contentDescription = stringResource(R.string.action_edit)
                        )
                    }
                }
            }
        ) { innerPadding ->
            AppNavGraph(
                navController = navController,
                sharedVm = sharedVm,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}