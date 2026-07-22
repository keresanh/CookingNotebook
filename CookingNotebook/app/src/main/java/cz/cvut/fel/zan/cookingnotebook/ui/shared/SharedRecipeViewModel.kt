package cz.cvut.fel.zan.cookingnotebook.ui.shared

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cz.cvut.fel.zan.cookingnotebook.CookingNotebookApplication
import cz.cvut.fel.zan.cookingnotebook.data.local.file.RecipeImageManager
import cz.cvut.fel.zan.cookingnotebook.data.local.repository.RecipeRepository
import cz.cvut.fel.zan.cookingnotebook.domain.model.Recipe
import cz.cvut.fel.zan.cookingnotebook.utils.NetworkManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Shared application-level ViewModel responsible for managing recipes,
 * favorites, selection state, and random recipe fetching.
 *
 * This ViewModel acts as a central state holder shared between screens.
 *
 * Handles:
 * - observing all recipes,
 * - observing favorite recipes,
 * - recipe CRUD operations,
 * - multi-selection support,
 * - random recipe fetching,
 * - image cleanup,
 * - network availability checks.
 *
 * @property repository Repository used for recipe persistence operations.
 * @property imageManager Manager responsible for local recipe image storage.
 * @property networkManager Utility for checking internet connectivity.
 */
class SharedRecipeViewModel(
    application: Application,
    private val repository: RecipeRepository,
    private val imageManager: RecipeImageManager,
    private val networkManager: NetworkManager
) : AndroidViewModel(application) {

    val recipes: StateFlow<List<Recipe>> = repository.getAllRecipes()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val favoriteRecipes: StateFlow<List<Recipe>> = repository.getFavoriteRecipes()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _randomRecipe = MutableStateFlow<Recipe?>(null)
    val randomRecipe: StateFlow<Recipe?> = _randomRecipe.asStateFlow()

    private val _isLoadingRandom = MutableStateFlow(false)
    val isLoadingRandom: StateFlow<Boolean> = _isLoadingRandom.asStateFlow()

    private val _randomError = MutableStateFlow<String?>(null)
    val randomError: StateFlow<String?> = _randomError.asStateFlow()

    /**
     * Fetches a random recipe from the remote source.
     * Checks internet connectivity before making the request.
     * Updates loading and error states automatically.
     */
    fun fetchRandomRecipe() {
        _randomError.value = null
        if (!networkManager.isInternetAvailable()) {
            _randomError.value =
                "No internet connection. Please check your network."
            return
        }

        viewModelScope.launch {
            _isLoadingRandom.value = true
            _randomError.value = null
            repository.fetchRandomRecipe()
                .onSuccess { recipe ->
                    _randomRecipe.value = recipe
                }
                .onFailure { e ->
                    _randomError.value = e.message ?: "Unknown network error"
                }
            _isLoadingRandom.value = false
        }
    }

    fun clearRandomRecipe() {
        _randomRecipe.value  = null
        _randomError.value   = null
    }

    fun clearRandomError() {
        _randomError.value = null
    }

    var selectedIds by mutableStateOf<Set<Long>>(emptySet())
        private set

    val isSelectionMode: Boolean
        get() = selectedIds.isNotEmpty()
    val selectedCount:
        Int get() = selectedIds.size


    fun onFavoriteToggle(id: Long) {
        viewModelScope.launch {
            repository.toggleFavorite(id)
        }
    }

    fun toggleSelection(id: Long) {
        selectedIds =
            if (id in selectedIds) {
                selectedIds - id
            } else selectedIds + id
    }

    fun clearSelection() {
        selectedIds = emptySet()
    }

    fun deleteSelectedAndGetDeleted(): List<Recipe> {
        val toDelete = selectedIds.toSet()
        val deletedRecipes = recipes.value.filter { it.id in toDelete }
        clearSelection()
        viewModelScope.launch {
            deletedRecipes.forEach { recipe ->

                recipe.imageUrl?.let { path ->
                    if (!path.startsWith("http")) {
                        imageManager.deleteImage(path)
                    }
                }

                repository.deleteRecipe(recipe.id)
            }
        }
        return deletedRecipes
    }

    fun restoreRecipes(toRestore: List<Recipe>) {
        viewModelScope.launch {
            toRestore.forEach { repository.insertRecipe(it) }
        }
    }

    fun addRecipe(recipe: Recipe) {
        viewModelScope.launch {
            repository.insertRecipe(recipe)
        }
    }

    fun updateRecipe(recipe: Recipe) {
        viewModelScope.launch {
            repository.updateRecipe(recipe)
        }
    }

    fun getFullRecipeFlow(id: Long): Flow<Recipe?> = repository.getRecipeById(id)

    companion object {
        fun factory(application: Application) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {

                val container =
                    (application as CookingNotebookApplication).container

                return SharedRecipeViewModel(
                    application = application,
                    repository = container.recipeRepository,
                    imageManager = container.recipeImageManager,
                    networkManager = NetworkManager(application)
                ) as T
            }
        }
    }
}