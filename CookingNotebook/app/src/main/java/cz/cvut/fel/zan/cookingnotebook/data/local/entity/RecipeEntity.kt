package cz.cvut.fel.zan.cookingnotebook.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import cz.cvut.fel.zan.cookingnotebook.domain.model.Difficulty
import cz.cvut.fel.zan.cookingnotebook.domain.model.RecipeCategory

/**
 * Room entity representing a recipe in the local database.
 * Stores recipe details, category, difficulty, and favorite state.
 */
@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val title: String,
    val description: String,
    val imagePath: String?,

    val category: RecipeCategory?,
    val difficulty: Difficulty?,

    val cookingTime: Int,
    val calories: Int,
    val servings: Int,

    val isFavorite: Boolean = false,
    val isCustom: Boolean = true,
    val sourceApiId: String? = null
)
