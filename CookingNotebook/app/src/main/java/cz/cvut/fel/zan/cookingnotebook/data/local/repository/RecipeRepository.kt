package cz.cvut.fel.zan.cookingnotebook.data.local.repository

import cz.cvut.fel.zan.cookingnotebook.data.local.dao.IngredientDao
import cz.cvut.fel.zan.cookingnotebook.data.local.dao.RecipeDao
import cz.cvut.fel.zan.cookingnotebook.data.local.dao.StepRecipeDao
import cz.cvut.fel.zan.cookingnotebook.data.local.entity.IngredientAmountResult
import cz.cvut.fel.zan.cookingnotebook.data.local.entity.IngredientEntity
import cz.cvut.fel.zan.cookingnotebook.data.local.entity.RecipeEntity
import cz.cvut.fel.zan.cookingnotebook.data.local.entity.RecipeIngredientCrossRef
import cz.cvut.fel.zan.cookingnotebook.data.local.entity.StepRecipeEntity
import cz.cvut.fel.zan.cookingnotebook.data.remote.datasource.RecipeRemoteDataSource
import cz.cvut.fel.zan.cookingnotebook.data.remote.mapper.toDomain
import cz.cvut.fel.zan.cookingnotebook.domain.model.Difficulty
import cz.cvut.fel.zan.cookingnotebook.domain.model.Ingredient
import cz.cvut.fel.zan.cookingnotebook.domain.model.Recipe
import cz.cvut.fel.zan.cookingnotebook.domain.model.RecipeCategory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlin.map

/**
 * Repository as a source for recipe and ingredient data.
 * Synchronizes operations between local database DAOs ([RecipeDao], [IngredientDao], [StepRecipeDao])
 * and the remote API network data source ([RecipeRemoteDataSource]).
 */
class RecipeRepository(
    private val recipeDao: RecipeDao,
    private val ingredientDao: IngredientDao,
    private val stepDao: StepRecipeDao,
    private val remoteDataSource: RecipeRemoteDataSource? = null
) {

    fun getAllRecipes(): Flow<List<Recipe>> =
        recipeDao.getAllRecipes().map { entities ->
            entities.map {
                it.toDomainLight()
            }
        }

    fun getFavoriteRecipes(): Flow<List<Recipe>> =
        recipeDao.getFavoriteRecipes().map { entities ->
            entities.map {
                it.toDomainLight()
            }
        }

    fun searchIngredients(query: String): Flow<List<String>> =
        ingredientDao.searchIngredients(query).map { entities ->
            entities.map {
                it.name
            }
        }

//    fun searchRecipes(query: String): Flow<List<Recipe>> =
//        recipeDao.searchRecipes(query).map { entities ->
//            entities.map {
//                it.toDomainLight()
//            }
//        }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun getRecipeById(id: Long): Flow<Recipe?> {
        return recipeDao.getRecipeById(id).flatMapLatest { entity ->
            if (entity == null) {
                flowOf(null)
            } else {
                combine(
                    stepDao.getStepsForRecipe(id),
                    recipeDao.getIngredientsForRecipe(id)
                ) { steps, ingredients ->
                    entity.toDomainFull(steps, ingredients)
                }
            }
        }
    }

    suspend fun insertRecipe(recipe: Recipe): Long {
        val recipeId = recipeDao.insertRecipe(recipe.toEntity())

        val crossRefs = recipe.ingredients.map { ingredient ->
            val ingredientId = ingredientDao.getOrCreate(ingredient.name)
            RecipeIngredientCrossRef(
                recipeId = recipeId,
                ingredientId = ingredientId,
                amount = ingredient.amount
            )
        }
        recipeDao.insertCrossRefs(crossRefs)

        val steps = recipe.steps.mapIndexed { index, text ->
            StepRecipeEntity(
                recipeId = recipeId,
                step = index + 1,
                description = text
            )
        }
        stepDao.insertSteps(steps)
        return recipeId
    }

    suspend fun updateRecipe(recipe: Recipe) {
        recipeDao.updateRecipe(recipe.toEntity())

        recipeDao.deleteCrossRefsForRecipe(recipe.id)
        stepDao.deleteStepsForRecipe(recipe.id)

        val crossRefs = recipe.ingredients.map { ingredient ->
            val ingredientId = ingredientDao.getOrCreate(ingredient.name)
            RecipeIngredientCrossRef(
                recipeId = recipe.id,
                ingredientId = ingredientId,
                amount = ingredient.amount
            )
        }
        recipeDao.insertCrossRefs(crossRefs)

        val steps = recipe.steps.mapIndexed { index, text ->
            StepRecipeEntity(
                recipeId = recipe.id,
                step = index + 1,
                description = text
            )
        }
        stepDao.insertSteps(steps)
    }

    suspend fun deleteRecipe(id: Long) {
        recipeDao.deleteRecipeById(id)
    }
    suspend fun toggleFavorite(id: Long) {
        recipeDao.toggleFavorite(id)
    }

    suspend fun populateDefaultIngredients() {
        val defaults = listOf(
            "Tomato", "Garlic", "Onion", "Pasta", "Butter", "Cream",
            "Salt", "Pepper", "Olive Oil", "Parmesan", "Flour", "Egg",
            "Milk", "Sugar", "Lemon", "Basil", "Oregano", "Chicken",
            "Cheese", "Beef", "Salmon", "Bread", "Rice", "Potato"
        ).map {
            IngredientEntity(name = it)
        }
        ingredientDao.insertIngredients(defaults)
    }

    /**
     * Fetches a random recipe from the remote API.
     * @return Result containing the recipe or an exception.
     */
    suspend fun fetchRandomRecipe(): Result<Recipe> {
        val source = remoteDataSource
            ?: return Result.failure(Exception("Network is not configured"))
        return source.fetchRandomRecipe().map { dto ->
            dto.toDomain()
        }
    }

    private fun RecipeEntity.toDomainLight() = Recipe(
        id = id,
        title = title,
        description = description,
        imageUrl = imagePath,
        timeMinutes = cookingTime,
        calories = calories,
        servings = servings,
        difficulty = difficulty?.displayName ?: "",
        category = category?.displayName ?: "",
        isFavorite = isFavorite,
        ingredients = emptyList(),
        steps = emptyList()
    )

    private fun RecipeEntity.toDomainFull(
        steps: List<StepRecipeEntity>,
        ingredients: List<IngredientAmountResult>
    ) = Recipe(
        id = id,
        title = title,
        description = description,
        imageUrl = imagePath,
        timeMinutes = cookingTime,
        calories = calories,
        servings = servings,
        difficulty = difficulty?.displayName ?: "",
        category = category?.displayName ?: "",
        isFavorite = isFavorite,
        ingredients = ingredients
            .map { Ingredient(name = it.name, amount = it.amount) },
        steps = steps.sortedBy { it.step }
            .map { it.description }
    )

    private fun Recipe.toEntity() = RecipeEntity(
        id = id,
        title = title,
        description = description,
        imagePath = imageUrl,
        cookingTime = timeMinutes,
        calories = calories,
        servings = servings,
        category = RecipeCategory.entries
            .find { it.displayName.equals(category, ignoreCase = true) },
        difficulty = Difficulty.entries
            .find { it.displayName.equals(difficulty, ignoreCase = true) },
        isFavorite = isFavorite,
        isCustom = true
    )
}