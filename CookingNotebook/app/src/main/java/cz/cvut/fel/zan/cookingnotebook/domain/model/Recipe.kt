package cz.cvut.fel.zan.cookingnotebook.domain.model

/**
 * Domain model representing a recipe in the application.
 */
data class Recipe(
    val id: Long = 0L,
    val title: String = "",
    val description: String = "",
    val imageUrl: String? = null,
    val timeMinutes: Int = 0,
    val calories: Int = 0,
    val difficulty: String = "",
    val servings: Int = 1,
    val category: String = "",
    val ingredients: List<Ingredient> = emptyList(),
    val steps: List<String> = emptyList(),
    val isFavorite: Boolean = false
)

/**
 * Domain model representing a recipe ingredient with its amount.
 */
data class Ingredient(
    val name: String,
    val amount: String
)