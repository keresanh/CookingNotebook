package cz.cvut.fel.zan.cookingnotebook.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import cz.cvut.fel.zan.cookingnotebook.data.local.entity.IngredientAmountResult
import cz.cvut.fel.zan.cookingnotebook.data.local.entity.RecipeEntity
import cz.cvut.fel.zan.cookingnotebook.data.local.entity.RecipeIngredientCrossRef
import kotlinx.coroutines.flow.Flow

/**
 * DAO interface for working with recipes and recipe ingredients.
 *
 * Provides methods for:
 * - loading recipes
 * - searching recipes
 * - adding, updating, and deleting recipes
 * - managing favorite recipes
 * - working with recipe ingredients
 */
@Dao
interface RecipeDao {
    /**
     * Returns all recipes sorted by newest first.
     * @return Flow of all recipes.
     */
    @Query("SELECT * FROM recipes ORDER BY id DESC")
    fun getAllRecipes(): Flow<List<RecipeEntity>>

    /**
     * Returns only favorite recipes.
     * @return Flow of favorite recipes.
     */
    @Query("SELECT * FROM recipes WHERE isFavorite = 1 ORDER BY id DESC")
    fun getFavoriteRecipes(): Flow<List<RecipeEntity>>

    /**
     * Returns a recipe by ID.
     *
     * @param id Recipe ID.
     * @return Flow containing the recipe or null.
     */
    @Query("SELECT * FROM recipes WHERE id = :id")
    fun getRecipeById(id: Long): Flow<RecipeEntity?>

//    /**
//     * Returns a recipe by ID once.
//     *
//     * @param id Recipe ID.
//     * @return Recipe or null.
//     */
//    @Query("SELECT * FROM recipes WHERE id = :id")
//    suspend fun getRecipeByIdOnce(id: Long): RecipeEntity?

    /**
     * Returns all ingredients for a recipe.
     *
     * @param recipeId Recipe ID.
     * @return Flow of recipe ingredients with amounts.
     */
    @Query("""
        SELECT i.id AS ingredientId, i.name, ri.amount
        FROM ingredients i
        INNER JOIN recipe_ingredient_cross_ref ri ON i.id = ri.ingredientId
        WHERE ri.recipeId = :recipeId
        ORDER BY i.name ASC
    """)
    fun getIngredientsForRecipe(recipeId: Long): Flow<List<IngredientAmountResult>>

//    /**
//     * Returns all ingredients for a recipe once.
//     *
//     * @param recipeId Recipe ID.
//     * @return List of recipe ingredients with amounts.
//     */
//    @Query("""
//        SELECT i.id AS ingredientId, i.name, ri.amount
//        FROM ingredients i
//        INNER JOIN recipe_ingredient_cross_ref ri ON i.id = ri.ingredientId
//        WHERE ri.recipeId = :recipeId
//        ORDER BY i.name ASC
//    """)
//    suspend fun getIngredientsForRecipeOnce(recipeId: Long): List<IngredientAmountResult>

    /**
     * Inserts a new recipe.
     * Existing recipe data is replaced if the recipe already exists.
     *
     * @param recipe Recipe to insert.
     * @return ID of the inserted recipe.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipe(recipe: RecipeEntity): Long

    /**
     * Updates an existing recipe.
     * @param recipe Updated recipe data.
     */
    @Update
    suspend fun updateRecipe(recipe: RecipeEntity)

    /**
     * Deletes a recipe by ID.
     * @param id Recipe ID.
     */
    @Query("DELETE FROM recipes WHERE id = :id")
    suspend fun deleteRecipeById(id: Long)

    /**
     * Changes the favorite state of a recipe.
     * @param id Recipe ID.
     */
    @Query("UPDATE recipes SET isFavorite = NOT isFavorite WHERE id = :id")
    suspend fun toggleFavorite(id: Long)

    /**
     * Inserts recipe-ingredient relations.
     * Existing relations are replaced.
     *
     * @param crossRefs List of recipe ingredient relations.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCrossRefs(crossRefs: List<RecipeIngredientCrossRef>)

    /**
     * Deletes all ingredient relations for a recipe.
     * @param recipeId Recipe ID.
     */
    @Query("DELETE FROM recipe_ingredient_cross_ref WHERE recipeId = :recipeId")
    suspend fun deleteCrossRefsForRecipe(recipeId: Long)

    /**
     * Searches recipes by title.
     *
     * @param query Text used to search recipes.
     * @return Flow of filtered recipes.
     */
    @Query("SELECT * FROM recipes WHERE title LIKE '%' || :query || '%' ORDER BY id DESC")
    fun searchRecipes(query: String): Flow<List<RecipeEntity>>
}