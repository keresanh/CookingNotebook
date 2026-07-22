package cz.cvut.fel.zan.cookingnotebook.ui.screens.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cz.cvut.fel.zan.cookingnotebook.domain.model.Recipe
import cz.cvut.fel.zan.cookingnotebook.ui.shared.SharedRecipeViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * UI state representing the favorites screen content.
 */
sealed interface FavoritesUiState {
    data object Loading : FavoritesUiState

    /**
     * State containing loaded favorite recipes.
     *
     * @property recipes Currently visible favorite recipes.
     * @property canLoadMore Whether additional recipes can be loaded.
     */
    data class Content(
        val recipes: List<Recipe>,
        val canLoadMore: Boolean
    ) : FavoritesUiState
}

/**
 * ViewModel responsible for managing the favorites screen state.
 * Handles paginated loading of favorite recipes and exposes
 *
 * @param sharedVm Shared ViewModel containing global recipe state.
 */
class FavoritesViewModel(private val sharedVm: SharedRecipeViewModel) : ViewModel() {

    companion object {
        const val PAGE_SIZE = 10

        /**
         * Creates a ViewModel factory for FavoritesViewModel instances.
         * @param sharedVm Shared ViewModel containing recipe state.
         */
        fun factory(sharedVm: SharedRecipeViewModel) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                FavoritesViewModel(sharedVm) as T
        }
    }

    private val _uiState = MutableStateFlow<FavoritesUiState>(FavoritesUiState.Loading)
    val uiState: StateFlow<FavoritesUiState> = _uiState.asStateFlow()
    private var visibleCount = PAGE_SIZE

    init {
        viewModelScope.launch {
            sharedVm.favoriteRecipes.collect { favorites ->
                _uiState.value = FavoritesUiState.Content(
                    recipes = favorites.take(visibleCount),
                    canLoadMore = favorites.size > visibleCount
                )
            }
        }
    }

    fun loadMore() {
        visibleCount += PAGE_SIZE
        val favorites = sharedVm.favoriteRecipes.value
        _uiState.value = FavoritesUiState.Content(
            recipes = favorites.take(visibleCount),
            canLoadMore = favorites.size > visibleCount
        )
    }
}