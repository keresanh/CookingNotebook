package cz.cvut.fel.zan.cookingnotebook.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import cz.cvut.fel.zan.cookingnotebook.data.local.entity.StepRecipeEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO for working with recipe steps in the database.
 */
@Dao
interface StepRecipeDao {
    /**
     * Returns all steps for a recipe ordered by step number.
     *
     * @param recipeId Recipe ID.
     * @return Flow of recipe steps.
     */
    @Query("SELECT * FROM step_recipe WHERE recipeId = :recipeId ORDER BY step ASC")
    fun getStepsForRecipe(recipeId: Long): Flow<List<StepRecipeEntity>>
//    @Query("SELECT * FROM step_recipe WHERE recipeId = :recipeId ORDER BY step ASC")
//    suspend fun getStepsForRecipeOnce(recipeId: Long): List<StepRecipeEntity>

    /**
     * Inserts recipe steps into the database.
     * Existing steps with the same ID will be replaced.
     *
     * @param steps List of recipe steps.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSteps(steps: List<StepRecipeEntity>)

    /**
     * Deletes all steps for a recipe.
     * @param recipeId Recipe ID.
     */
    @Query("DELETE FROM step_recipe WHERE recipeId = :recipeId")
    suspend fun deleteStepsForRecipe(recipeId: Long)
}