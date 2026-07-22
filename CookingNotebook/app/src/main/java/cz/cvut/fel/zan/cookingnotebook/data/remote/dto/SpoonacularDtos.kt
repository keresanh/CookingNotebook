package cz.cvut.fel.zan.cookingnotebook.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Response DTO containing a list of random recipes from the API.
 */
@Serializable
data class RandomRecipeResponseDto(
    val recipes: List<RecipeDto> = emptyList()
)

/**
 * DTO representing recipe data received from the API.
 */
@Serializable
data class RecipeDto(
    val id: Int = 0,
    val title: String = "",
    val image: String? = null,
    val summary: String = "",
    val readyInMinutes: Int = 0,
    val servings: Int = 1,
    val instructions: String? = null,
    val dishTypes: List<String> = emptyList(),
    val extendedIngredients: List<IngredientDto> = emptyList(),
    val analyzedInstructions: List<AnalyzedInstructionDto> = emptyList()
)

/**
 * DTO representing an ingredient received from the API.
 */
@Serializable
data class IngredientDto(
    val name: String = "",
    val original: String = "",
    val amount: Double = 0.0,
    val unit: String = ""
)

/**
 * DTO representing a group of cooking instructions from the API.
 */
@Serializable
data class AnalyzedInstructionDto(
    val name: String = "",
    val steps: List<StepDto> = emptyList()
)

/**
 * DTO representing a single cooking step from the API.
 */
@Serializable
data class StepDto(
    val number: Int = 0,
    @SerialName("step")
    val description: String = ""
)