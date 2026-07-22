package cz.cvut.fel.zan.cookingnotebook.ui.screens.editor

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cz.cvut.fel.zan.cookingnotebook.data.local.file.RecipeImageManager
import cz.cvut.fel.zan.cookingnotebook.data.local.repository.RecipeRepository
import cz.cvut.fel.zan.cookingnotebook.domain.model.Difficulty
import cz.cvut.fel.zan.cookingnotebook.domain.model.Ingredient
import cz.cvut.fel.zan.cookingnotebook.domain.model.Recipe
import cz.cvut.fel.zan.cookingnotebook.domain.model.RecipeCategory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlin.collections.emptyList

/**
 * UI state model representing a single editable ingredient entry.
 * Stores ingredient input values together with validation state
 * used by the recipe editor screen.
 *
 * @property id Unique local identifier used for stable list updates.
 * @property name Ingredient name value.
 * @property amount Ingredient amount value.
 * @property nameError Whether the ingredient name is invalid.
 * @property amountError Whether the ingredient amount is invalid.
 */
data class IngredientEntry(
    val id: Int,
    val name: String = "",
    val amount: String = "",
    val nameError: Boolean = false,
    val amountError: Boolean = false
)

/**
 * UI state model representing a single editable recipe step.
 * Stores preparation step text together with validation state.
 *
 * @property id Unique local identifier used for stable list updates.
 * @property text Preparation step text.
 * @property textError Whether the step text is invalid.
 */
data class StepEntry(
    val id: Int,
    val text: String = "",
    val textError: Boolean = false
)

/**
 * ViewModel responsible for managing recipe editor state.
 *
 * Handles recipe creation and editing workflows,
 * including form validation, ingredient management,
 * step management, image handling, and recipe persistence.
 *
 * Also provides ingredient autocomplete suggestions retrieved from the repository.
 *
 * @param recipeId Optional recipe identifier used in edit mode.
 * @param repository Repository used for recipe operations.
 * @param imageManager Manager responsible for image persistence.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EditorViewModel(
    private val recipeId: Long?,
    private val repository: RecipeRepository,
    private val imageManager: RecipeImageManager
) : ViewModel() {

    var title by mutableStateOf(""); private set
    var description by mutableStateOf(""); private set
    var selectedCategory by mutableStateOf<RecipeCategory?>(null); private set
    var selectedDifficulty by mutableStateOf<Difficulty?>(null); private set
    var calories by mutableStateOf(""); private set
    var servings by mutableStateOf(""); private set
    var timeMinutes by mutableStateOf(""); private set
    var selectedTab by mutableIntStateOf(0); private set

   var existingImagePath by mutableStateOf<String?>(null); private set
    var selectedImageUri by mutableStateOf<Uri?>(null); private set
    var titleError by mutableStateOf(false); private set
    var descriptionError by mutableStateOf(false); private set
    var categoryError by mutableStateOf(false); private set
    var difficultyError by mutableStateOf(false); private set
    var caloriesError by mutableStateOf(false); private set
    var servingsError by mutableStateOf(false); private set
    var timeError by mutableStateOf(false); private set
    var ingredientsListError by mutableStateOf(false); private set
    var stepsListError by mutableStateOf(false); private set

    val ingredients: SnapshotStateList<IngredientEntry> = mutableStateListOf()
    val steps: SnapshotStateList<StepEntry> = mutableStateListOf()

    private var nextId = 0

    val isFormValid: Boolean
        get() = title.isNotBlank()
                && selectedCategory != null
                && selectedDifficulty != null
    private val _activeQuery = MutableStateFlow("")

    /**
     * Flow containing ingredient autocomplete suggestions
     * based on the currently typed ingredient query.
     */
    val ingredientSuggestions: StateFlow<List<String>> = _activeQuery
        .flatMapLatest { query ->
            if (query.isBlank()) flowOf(emptyList())
            else repository.searchIngredients(query)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun onTitleChange(value: String) {
        title = value
        titleError = false
    }
    fun onDescriptionChange(value: String) {
        description = value
        descriptionError = false
    }
    fun onCategoryChange(category: RecipeCategory?) {
        selectedCategory = category
        categoryError = false
    }
    fun onDifficultyChange(difficulty: Difficulty?) {
        selectedDifficulty = difficulty
        difficultyError = false
    }
    fun onTabChange(tab: Int) {
        selectedTab = tab
    }

    fun onCaloriesChange(v: String)   {
        if (v.isEmpty() || v.all { it.isDigit() }) {
            calories = v
            caloriesError = false
        }
    }
    fun onServingsChange(v: String)   {
        if (v.isEmpty() || v.all { it.isDigit() }) {
            servings = v
            servingsError = false
        }
    }
    fun onTimeChange(v: String) {
        if (v.isEmpty() || v.all { it.isDigit() }) {
            timeMinutes = v
            timeError = false
        }
    }

    fun onImageSelected(uri: Uri) {
        selectedImageUri = uri
    }

    fun addIngredient() {
        ingredients.add(IngredientEntry(id = nextId++))
        ingredientsListError = false
    }

    fun removeIngredient(id: Int) {
        ingredients.removeAll { it.id == id }
    }

    fun updateIngredientName(id: Int, name: String) {
        val idx = ingredients.indexOfFirst { it.id == id }
        if (idx >= 0) {
            ingredients[idx] = ingredients[idx].copy(name = name, nameError = false)
            _activeQuery.value = name
        }
    }

    fun updateIngredientAmount(id: Int, amount: String) {
        val idx = ingredients.indexOfFirst { it.id == id }
        if (idx >= 0) ingredients[idx] = ingredients[idx].copy(
            amount = amount,
            amountError = false
        )
    }

    fun addStep() {
        steps.add(StepEntry(id = nextId++))
        stepsListError = false
    }

    fun removeStep(id: Int) {
        steps.removeAll { it.id == id }
    }

    fun updateStep(id: Int, text: String) {
        val idx = steps.indexOfFirst { it.id == id }
        if (idx >= 0) steps[idx] = steps[idx].copy(
            text = text,
            textError = false
        )
    }

    /**
     * Prefills editor state using an existing recipe.
     * Used when opening the editor in edit mode.
     *
     * @param recipe Existing recipe data.
     */
    fun prefill(recipe: Recipe) {
        title = recipe.title
        description = recipe.description
        existingImagePath = recipe.imageUrl
        selectedImageUri = null
        selectedCategory = RecipeCategory.entries.find {
            it.displayName.equals(recipe.category, ignoreCase = true)
        }

        selectedDifficulty = Difficulty.entries.find {
            it.displayName.equals(recipe.difficulty, ignoreCase = true)
        }

        calories = if (recipe.calories > 0) recipe.calories.toString() else ""
        servings = if (recipe.servings > 0) recipe.servings.toString() else ""
        timeMinutes = if (recipe.timeMinutes > 0) recipe.timeMinutes.toString() else ""

        ingredients.clear()
        recipe.ingredients.forEach { ing ->
            ingredients.add(IngredientEntry(
                id = nextId++,
                name = ing.name,
                amount = ing.amount)
            )
        }
        steps.clear()
        recipe.steps.forEach { step ->
            steps.add(
                StepEntry(id = nextId++, text = step)
            )
        }
    }

    /**
     * Validates editor form state and creates a Recipe instance.
     * Also handles image persistence and cleanup.
     *
     * @return Saved recipe model if validation succeeds,
     * or null if the form contains invalid fields.
     */
    suspend fun onSaveClicked(): Recipe? {
        var valid = true

        if (title.isBlank()) {
            titleError = true
            valid = false
        }
        if (description.isBlank()) {
            descriptionError = true
            valid = false
        }
        if (selectedCategory == null) {
            categoryError = true
            valid = false
        }
        if (selectedDifficulty == null) {
            difficultyError = true
            valid = false
        }
        if (calories.isBlank()) {
            caloriesError = true
            valid = false
        }
        if (servings.isBlank()) {
            servingsError = true
            valid = false
        }
        if (timeMinutes.isBlank()) {
            timeError = true
            valid = false
        }

        if (ingredients.isEmpty()) {
            ingredientsListError = true
            valid = false
        } else {
            ingredients.forEachIndexed { idx, entry ->
                val nameErr = entry.name.isBlank()
                val amountErr = entry.amount.isBlank()
                if (nameErr || amountErr) {
                    ingredients[idx] = entry.copy(
                        nameError = nameErr,
                        amountError = amountErr
                    )
                    valid = false
                }
            }
        }

        if (steps.isEmpty()) {
            stepsListError = true
            valid = false
        } else {
            steps.forEachIndexed { idx, entry ->
                if (entry.text.isBlank()) {
                    steps[idx] = entry.copy(textError = true)
                    valid = false
                }
            }
        }

        if (!valid) return null

        val finalImagePath: String? = when {
            selectedImageUri != null -> {
                val newImagePath =
                    imageManager.saveImageFromUri(selectedImageUri!!)

                if (
                    existingImagePath != null &&
                    existingImagePath != newImagePath
                ) {
                    imageManager.deleteImage(existingImagePath!!)
                }
                newImagePath
            }

            existingImagePath != null -> {
                existingImagePath
            }

            else -> {
                null
            }
        }

        return Recipe(
            id = recipeId ?: 0L,
            title = title.trim(),
            description = description.trim(),
            imageUrl = finalImagePath,
            timeMinutes = timeMinutes.toIntOrNull() ?: 0,
            calories = calories.toIntOrNull() ?: 0,
            servings = servings.toIntOrNull() ?: 1,
            difficulty = selectedDifficulty!!.displayName,
            category = selectedCategory!!.displayName,
            ingredients = ingredients.map { Ingredient(it.name.trim(), it.amount.trim()) },
            steps = steps.map { it.text.trim() }.filter { it.isNotBlank() }
        )
    }

    /**
     * Creates a ViewModel factory for EditorViewModel instances.
     *
     * @param recipeId Optional recipe identifier used in edit mode.
     * @param repository Repository used for recipe operations.
     * @param imageManager Manager responsible for image persistence.
     */
    companion object {
        fun factory(recipeId: Long?, repository: RecipeRepository, imageManager: RecipeImageManager) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                EditorViewModel(recipeId, repository, imageManager) as T
        }
    }
}