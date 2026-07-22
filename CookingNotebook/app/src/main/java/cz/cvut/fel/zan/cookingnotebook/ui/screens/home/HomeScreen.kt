package cz.cvut.fel.zan.cookingnotebook.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cz.cvut.fel.zan.cookingnotebook.ui.components.RecipeCard
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cz.cvut.fel.zan.cookingnotebook.R
import cz.cvut.fel.zan.cookingnotebook.ui.shared.SharedRecipeViewModel

/**
 * Main application screen displaying the list of saved recipes.
 *
 * Supports paginated recipe loading, random recipe fetching,
 * recipe selection mode, and navigation to recipe details.
 * Also displays loading, empty, and error states.
 *
 * @param sharedVm Shared ViewModel used for global recipe actions
 * and selection state management.
 * @param onNavigateToDetail Callback triggered when opening
 * the recipe details screen.
 * @param modifier Modifier for customizing the screen layout.
 */
@Composable
fun HomeScreen(
    sharedVm: SharedRecipeViewModel,
    onNavigateToDetail: (recipeId: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: HomeViewModel = viewModel(factory = HomeViewModel.factory(sharedVm))

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isLoadingRandom by sharedVm.isLoadingRandom.collectAsStateWithLifecycle()
    val randomRecipe by sharedVm.randomRecipe.collectAsStateWithLifecycle()
    val randomError by sharedVm.randomError.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    /**
     * Navigates to the temporary recipe details screen
     * when a random recipe is successfully loaded.
     */
    LaunchedEffect(randomRecipe) {
        if (randomRecipe != null) {
            onNavigateToDetail(0L)
        }
    }

    LaunchedEffect(randomError) {
        if (randomError != null) {
            snackbarHostState.showSnackbar(
                message = randomError!!
            )
            sharedVm.clearRandomError()
        }
    }

    /**
     * Observes list scroll position and loads more recipes
     * when the user approaches the end of the list.
     */
    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
            .collect { lastIndex ->
                val content = uiState as? HomeUiState.Content ?: return@collect
                if (lastIndex != null
                    && lastIndex >= content.recipes.size - 2
                    && content.canLoadMore
                ) {
                    viewModel.loadMore()
                }
            }
    }

    Box(modifier = modifier.fillMaxSize()) {
        when (val state = uiState) {
            is HomeUiState.Loading -> {
                Box(
                    modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            is HomeUiState.Error -> {
                Box(
                    modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.error_loading_recipes),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = { viewModel.retry() }
                        ) {
                            Text(stringResource(R.string.retry))
                        }
                    }
                }
            }

            is HomeUiState.Content -> {
                if (state.recipes.isEmpty()) {
                    Box(
                        modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.home_empty),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Spacer(Modifier.height(8.dp))

                            Button(
                                onClick = { sharedVm.fetchRandomRecipe() },
                                enabled = !isLoadingRandom,
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,

                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White
                                )
                            ) {
                                if (isLoadingRandom) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )

                                    Spacer(Modifier.width(8.dp))
                                    Text("Fetching…")
                                } else {
                                    Text(
                                        text = stringResource(R.string.home_fetch_random),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        items(
                            items = state.recipes,
                            key = { it.id }
                        ) { recipe ->
                            RecipeCard(
                                recipe = recipe,
                                onClick = {
                                    if (sharedVm.isSelectionMode) sharedVm.toggleSelection(recipe.id)
                                    else onNavigateToDetail(recipe.id)
                                },
                                onFavoriteClick = { sharedVm.onFavoriteToggle(recipe.id) },
                                onLongClick = { sharedVm.toggleSelection(recipe.id) },
                                isSelected = recipe.id in sharedVm.selectedIds,
                                isSelectionMode = sharedVm.isSelectionMode
                            )
                        }

                        if (state.canLoadMore) {
                            item {
                                Box(
                                    Modifier.fillMaxWidth().padding(12.dp),
                                    Alignment.Center
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                }
                            }
                        }
                        item {
                            Spacer(Modifier.height(80.dp))
                        }
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}