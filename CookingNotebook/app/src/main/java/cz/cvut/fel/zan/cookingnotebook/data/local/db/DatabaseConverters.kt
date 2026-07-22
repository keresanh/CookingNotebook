package cz.cvut.fel.zan.cookingnotebook.data.local.db

import androidx.room.TypeConverter
import cz.cvut.fel.zan.cookingnotebook.domain.model.Difficulty
import cz.cvut.fel.zan.cookingnotebook.domain.model.RecipeCategory

/**
 * Type converters used by the Room database.
 * Converts custom enum types ([RecipeCategory], [Difficulty]) to strings and back.
 */
class DatabaseConverters {
    /**
     * Converts a [RecipeCategory] enum to its string representation (name) for database storage.
     *
     * @param value The recipe category enum, or null.
     * @return The name of the enum as a string, or null if the input was null.
     */
    @TypeConverter
    fun fromRecipeCategory(value: RecipeCategory?): String? = value?.name

    /**
     * Restores a [RecipeCategory] enum from its string representation stored in the database.
     *
     * @param value The string representing the enum name, or null.
     * @return The corresponding [RecipeCategory], or null if parsing fails or input is null.
     */
    @TypeConverter
    fun toRecipeCategory(value: String?): RecipeCategory? =
        value?.let {
            runCatching {
                RecipeCategory.valueOf(it)
            }.getOrNull()
        }

    /**
     * Converts a [Difficulty] enum to its string representation (name) for database storage.
     *
     * @param value The difficulty enum, or null.
     * @return The name of the enum as a string, or null if the input was null.
     */
    @TypeConverter
    fun fromDifficulty(value: Difficulty?): String? = value?.name

    /**
     * Restores a [Difficulty] enum from its string value stored in the database.
     * Returns null if the value is invalid.
     *
     * @param value The string representing the enum name, or null.
     * @return The corresponding [Difficulty], or null if parsing fails or input is null.
     */
    @TypeConverter
    fun toDifficulty(value: String?): Difficulty? =
        value?.let {
            runCatching {
                Difficulty.valueOf(it)
            }.getOrNull()
        }
}