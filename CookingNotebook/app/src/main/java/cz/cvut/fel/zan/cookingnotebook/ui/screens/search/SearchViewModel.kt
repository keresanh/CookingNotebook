package cz.cvut.fel.zan.cookingnotebook.ui.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cz.cvut.fel.zan.cookingnotebook.domain.model.Difficulty
import cz.cvut.fel.zan.cookingnotebook.domain.model.Recipe
import cz.cvut.fel.zan.cookingnotebook.domain.model.RecipeCategory
import cz.cvut.fel.zan.cookingnotebook.ui.shared.SharedRecipeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * ViewModel responsible for recipe search and filtering logic.
 *
 * Handles:
 * - text search,
 * - category filters,
 * - difficulty filters,
 * - cooking time filters,
 * - calorie filters.
 *
 * Combines all active filters with the shared recipe list
 * and exposes filtered results as reactive StateFlow objects.
 *
 * @property sharedVm Shared ViewModel containing the full recipe collection.
 */
class SearchViewModel(private val sharedVm: SharedRecipeViewModel) : ViewModel() {
    companion object {
        fun factory(sharedVm: SharedRecipeViewModel) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                SearchViewModel(sharedVm) as T
        }
    }

    private val _query = MutableStateFlow("")
    private val _selectedCategories = MutableStateFlow<Set<RecipeCategory>>(emptySet())
    private val _selectedDifficulty = MutableStateFlow<Difficulty?>(null)
    private val _maxTimeMinutes = MutableStateFlow(240f)
    private val _maxCalories = MutableStateFlow(5000f)

    val query: StateFlow<String> = _query.asStateFlow()
    val selectedCategories: StateFlow<Set<RecipeCategory>> = _selectedCategories.asStateFlow()
    val selectedDifficulty: StateFlow<Difficulty?> = _selectedDifficulty.asStateFlow()
    val maxTimeMinutes: StateFlow<Float> = _maxTimeMinutes.asStateFlow()
    val maxCalories: StateFlow<Float> = _maxCalories.asStateFlow()

    /**
     * Internal filter state used for combining all active search filters.
     *
     * @property query Current search query text.
     * @property categories Selected recipe categories.
     * @property difficulty Selected difficulty level.
     * @property maxTime Maximum allowed cooking time.
     * @property maxCal Maximum allowed calories.
     */
    private data class Filters(
        val query: String,
        val categories: Set<RecipeCategory>,
        val difficulty: Difficulty?,
        val maxTime: Float,
        val maxCal: Float
    )

    /**
     * Emits updated filter configurations whenever
     * any filter parameter changes.
     */
    private val filtersFlow: StateFlow<Filters> = combine(
        _query,
        _selectedCategories,
        _selectedDifficulty,
        _maxTimeMinutes,
        _maxCalories
    ) { query, categories, difficulty, maxTime, maxCal ->
        Filters(query, categories, difficulty, maxTime, maxCal)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = Filters("", emptySet(), null, 240f, 5000f)
    )

    /**
     * Reactive list of recipes filtered according to current search criteria.
     *
     * Filtering is performed on:
     * - recipe title,
     * - category,
     * - difficulty,
     * - cooking time,
     * - calories.
     */
    val recipes: StateFlow<List<Recipe>> = combine(
        sharedVm.recipes,
        filtersFlow
    ) { allRecipes, filters ->
        allRecipes.filter { recipe ->
            val matchesQuery = filters.query.isBlank() ||
                    recipe.title.contains(filters.query, ignoreCase = true)

            val matchesCategory = filters.categories.isEmpty() ||
                    filters.categories.any {
                        it.displayName.equals(recipe.category, ignoreCase = true)
                    }

            val matchesDiff = filters.difficulty == null ||
                    filters.difficulty.displayName.equals(recipe.difficulty, ignoreCase = true)

            val matchesTime = recipe.timeMinutes <= filters.maxTime.toInt()
            val matchesCal = recipe.calories <= filters.maxCal.toInt()
            matchesQuery && matchesCategory && matchesDiff && matchesTime && matchesCal
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val activeFilterCount: StateFlow<Int> = filtersFlow.map { f ->
        var count = 0
        if (f.categories.isNotEmpty()) count++
        if (f.difficulty != null) count++
        if (f.maxTime < 240f) count++
        if (f.maxCal  < 5000f) count++
        count
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = 0
    )

    val hasActiveFilters: StateFlow<Boolean> = activeFilterCount.map { it > 0 }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )

    fun onQueryChange(value: String) {
        _query.value = value
    }

    /**
     * Applies all selected filter values at once.
     *
     * @param categories Selected recipe categories.
     * @param difficulty Selected difficulty level.
     * @param maxTime Maximum cooking time.
     * @param maxCal Maximum calories.
     */
    fun applyFilters(
        categories: Set<RecipeCategory>,
        difficulty: Difficulty?,
        maxTime: Float,
        maxCal: Float
    ) {
        _selectedCategories.value = categories
        _selectedDifficulty.value = difficulty
        _maxTimeMinutes.value = maxTime
        _maxCalories.value = maxCal
    }

    fun clearAllFilters() {
        _selectedCategories.value = emptySet()
        _selectedDifficulty.value = null
        _maxTimeMinutes.value = 240f
        _maxCalories.value = 5000f
    }
}