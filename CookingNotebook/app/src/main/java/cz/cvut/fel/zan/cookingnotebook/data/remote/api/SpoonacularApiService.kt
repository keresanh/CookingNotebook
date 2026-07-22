package cz.cvut.fel.zan.cookingnotebook.data.remote.api

import cz.cvut.fel.zan.cookingnotebook.data.remote.dto.RandomRecipeResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * API service used to load recipes from Spoonacular.
 */
interface SpoonacularApiService {
    @GET("recipes/random")
    suspend fun getRandomRecipe(
        @Query("number") number: Int = 1,
        @Query("apiKey") apiKey: String = SPOONACULAR_API_KEY
    ): RandomRecipeResponseDto
}

//private const val SPOONACULAR_API_KEY = "60b6e175d55b43a1b38a03bbbc932775"
private const val SPOONACULAR_API_KEY = "02ec893f58d14170acf1a743b6233413"