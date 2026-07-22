package cz.cvut.fel.zan.cookingnotebook.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import cz.cvut.fel.zan.cookingnotebook.data.local.dao.IngredientDao
import cz.cvut.fel.zan.cookingnotebook.data.local.dao.RecipeDao
import cz.cvut.fel.zan.cookingnotebook.data.local.dao.StepRecipeDao
import cz.cvut.fel.zan.cookingnotebook.data.local.entity.IngredientEntity
import cz.cvut.fel.zan.cookingnotebook.data.local.entity.RecipeEntity
import cz.cvut.fel.zan.cookingnotebook.data.local.entity.RecipeIngredientCrossRef
import cz.cvut.fel.zan.cookingnotebook.data.local.entity.StepRecipeEntity

/**
 * Main Room database of the application.
 * Contains all entities and provides DAO access methods.
 */
@Database(
    entities = [
        RecipeEntity::class,
        IngredientEntity::class,
        RecipeIngredientCrossRef::class,
        StepRecipeEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(DatabaseConverters::class)
abstract class AppDatabase: RoomDatabase() {
    abstract fun recipeDao(): RecipeDao
    abstract fun ingredientDao(): IngredientDao
    abstract fun stepRecipeDao(): StepRecipeDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Returns the database instance.
         * Creates the database if it does not already exist.
         *
         * @param context Application context.
         * @return AppDatabase instance.
         */
        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "cooking_notebook_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}