package cz.cvut.fel.zan.cookingnotebook.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cz.cvut.fel.zan.cookingnotebook.domain.model.Recipe
import cz.cvut.fel.zan.cookingnotebook.ui.shared.SharedRecipeViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import androidx.compose.runtime.snapshotFlow

/**
 * Represents UI states for the Home screen.
 */
sealed interface HomeUiState {
    data object Loading : HomeUiState

    /**
     * State containing loaded recipes and pagination information.
     *
     * @property recipes Visible portion of recipes displayed on screen.
     * @property canLoadMore Whether more recipes can be loaded.
     */
    data class Content(
        val recipes: List<Recipe>,
        val canLoadMore: Boolean
    ) : HomeUiState
    data class Error(val message: String) : HomeUiState
}

/**
 * ViewModel responsible for managing the Home screen state.
 * Handles recipe pagination, loading states, retry actions, and UI state exposure.
 *
 * @param sharedVm Shared ViewModel containing recipe data.
 */
class HomeViewModel(
    private val sharedVm: SharedRecipeViewModel
) : ViewModel() {

    companion object {
        const val PAGE_SIZE = 10

        /**
         * Creates a ViewModel factory for HomeViewModel instances.
         * @param sharedVm Shared ViewModel containing recipe state.
         */
        fun factory(sharedVm: SharedRecipeViewModel) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                HomeViewModel(sharedVm) as T
        }
    }

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var visibleCount = PAGE_SIZE

    init {
        viewModelScope.launch {
            sharedVm.recipes.collect { all ->
                _uiState.value = HomeUiState.Content(
                    recipes = all.take(visibleCount),
                    canLoadMore = all.size > visibleCount
                )
            }
        }
    }

    fun loadMore() {
        visibleCount += PAGE_SIZE
        val all = sharedVm.recipes.value
        _uiState.value = HomeUiState.Content(
            recipes = all.take(visibleCount),
            canLoadMore = all.size > visibleCount
        )
    }

    fun retry() {
        visibleCount = PAGE_SIZE
        val all = sharedVm.recipes.value

        _uiState.value = HomeUiState.Content(
            recipes = all.take(visibleCount),
            canLoadMore = all.size > visibleCount
        )
    }
}