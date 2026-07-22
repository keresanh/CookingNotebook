package cz.cvut.fel.zan.cookingnotebook.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import cz.cvut.fel.zan.cookingnotebook.data.local.entity.IngredientEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO interface for working with ingredient records in the Room database.
 *
 * Provides methods for:
 * - loading all ingredients
 * - searching ingredients by name
 * - inserting new ingredients
 * - finding ingredients by name
 * - creating ingredients if they do not already exist
 */
@Dao
interface IngredientDao {
    /**
     * Returns all ingredients sorted alphabetically.
     * @return Flow emitting the list of all ingredients.
     */
    @Query("SELECT * FROM ingredients ORDER BY name ASC")
    fun getAllIngredients(): Flow<List<IngredientEntity>>

    /**
     * Searches ingredients whose names contain the given query text.
     *
     * @param query Text used for filtering ingredient names.
     * @return Flow of the filtered ingredients.
     */
    @Query("SELECT * FROM ingredients WHERE name LIKE '%' || :query || '%' ORDER BY name ASC")
    fun searchIngredients(query: String): Flow<List<IngredientEntity>>

    /**
     * Finds an ingredient by name.
     *
     * @param name Ingredient name.
     * @return Ingredient if found, otherwise null.
     */
    @Query("SELECT * FROM ingredients WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): IngredientEntity?

    /**
     * Finds an ingredient by name ignoring upper/lower case.
     *
     * @param name Ingredient name.
     * @return Ingredient if found, otherwise null.
     */
    @Query("SELECT * FROM ingredients WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun findByNameIgnoreCase(name: String): IngredientEntity?

    /**
     * Inserts a new ingredient.
     * If the ingredient already exists, insertion is ignored.
     *
     * @param ingredient Ingredient to insert.
     * @return ID of the inserted ingredient or -1 if ignored.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIngredient(ingredient: IngredientEntity): Long

    /**
     * Inserts multiple ingredients.
     * Existing ingredients are ignored.
     *
     * @param ingredients List of ingredients to insert.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIngredients(ingredients: List<IngredientEntity>)

    /**
     * Returns an existing ingredient ID or creates a new ingredient.
     *
     * Steps:
     * 1. Trims extra spaces.
     * 2. Searches ignoring case.
     * 3. Normalizes capitalization.
     * 4. Inserts a new ingredient if needed.
     *
     * @param name Ingredient name entered by the user.
     * @return Existing or newly created ingredient ID.
     */
    suspend fun getOrCreate(name: String): Long {
        val trimmed = name.trim()
        val existing = findByNameIgnoreCase(trimmed)
        if (existing != null) return existing.id

        val normalizedName = trimmed.lowercase().replaceFirstChar {it.uppercase()}
        val newId = insertIngredient(IngredientEntity(name = normalizedName))

        return if (newId != -1L) newId
        else findByNameIgnoreCase(normalizedName)?.id ?: -1L
    }
}
