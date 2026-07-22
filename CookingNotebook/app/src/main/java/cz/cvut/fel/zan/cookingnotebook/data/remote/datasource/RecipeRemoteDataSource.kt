package cz.cvut.fel.zan.cookingnotebook.data.remote.datasource

import cz.cvut.fel.zan.cookingnotebook.data.remote.api.SpoonacularApiService
import cz.cvut.fel.zan.cookingnotebook.data.remote.dto.RecipeDto

/**
 * Handles loading recipes from the remote Spoonacular API.
 * @param apiService Retrofit API service used for network requests.
 */
class RecipeRemoteDataSource(
    private val apiService: SpoonacularApiService
) {
    /**
     * Loads one random recipe from the API.
     * @return Result containing a random recipe on success, or an exception if the request failed.
     */
    suspend fun fetchRandomRecipe(): Result<RecipeDto> = try {
        val response = apiService.getRandomRecipe()
        val recipe = response.recipes.firstOrNull()
        if (recipe != null) {
            Result.success(recipe)
        } else {
            Result.failure(Exception("Recipe not found"))
        }

    } catch (e: Exception) {
        Result.failure(
            Exception("Network error: ${e.message}", e)
        )
    }
}