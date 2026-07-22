package cz.cvut.fel.zan.cookingnotebook.ui.screens.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cz.cvut.fel.zan.cookingnotebook.R
import cz.cvut.fel.zan.cookingnotebook.ui.components.RecipeCard
import cz.cvut.fel.zan.cookingnotebook.ui.shared.SharedRecipeViewModel

/**
 * Screen displaying the list of favorite recipes.
 * Supports endless pagination, recipe selection mode,
 * and navigation to the recipe details screen.
 *
 * @param sharedVm Shared ViewModel used for recipe actions
 * and multi-selection state management.
 * @param onNavigateToDetail Callback triggered when the user
 * opens a recipe details screen.
 * @param modifier Modifier for customizing the screen layout.
 */
@Composable
fun FavoritesScreen(
    sharedVm: SharedRecipeViewModel,
    onNavigateToDetail: (recipeId: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: FavoritesViewModel = viewModel(factory = FavoritesViewModel.factory(sharedVm))
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    /**
    * Observes the currently visible list items and loads the next
    * page when the user scrolls near the end of the list.
    */
    LaunchedEffect(listState) {
        snapshotFlow {
            listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index
        }
            .collect { lastIndex ->
                val content = uiState as? FavoritesUiState.Content ?: return@collect
                if (lastIndex != null
                    && lastIndex >= content.recipes.size - 2
                    && content.canLoadMore
                ) viewModel.loadMore()
            }
    }

    when (val state = uiState) {
        is FavoritesUiState.Loading -> {
            Box(
                modifier.fillMaxSize(),
                Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        is FavoritesUiState.Content -> {
            if (state.recipes.isEmpty()) {
                Box(
                    modifier.fillMaxSize(),
                    Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.favorites_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Spacer(Modifier.height(8.dp))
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
                            onFavoriteClick = {
                                sharedVm.onFavoriteToggle(recipe.id)
                            },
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
                                CircularProgressIndicator(Modifier.size(24.dp))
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
}