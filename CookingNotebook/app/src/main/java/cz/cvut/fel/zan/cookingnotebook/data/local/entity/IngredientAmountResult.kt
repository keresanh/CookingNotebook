package cz.cvut.fel.zan.cookingnotebook.data.local.entity

/**
 * Represents an ingredient with its amount used in a recipe.
 */
data class IngredientAmountResult(
    val ingredientId: Long,
    val name: String,
    val amount: String
)
