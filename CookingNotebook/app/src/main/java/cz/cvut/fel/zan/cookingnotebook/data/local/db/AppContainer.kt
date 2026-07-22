package cz.cvut.fel.zan.cookingnotebook.data.local.db

import android.content.Context
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import cz.cvut.fel.zan.cookingnotebook.data.alarm.AndroidAlarmScheduler
import cz.cvut.fel.zan.cookingnotebook.data.local.dao.IngredientDao
import cz.cvut.fel.zan.cookingnotebook.data.local.datastore.ThemePreferencesManager
import cz.cvut.fel.zan.cookingnotebook.data.local.file.RecipeImageManager
import cz.cvut.fel.zan.cookingnotebook.data.local.repository.RecipeRepository
import cz.cvut.fel.zan.cookingnotebook.data.remote.api.SpoonacularApiService
import cz.cvut.fel.zan.cookingnotebook.data.remote.datasource.RecipeRemoteDataSource
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit

/**
 * Container that provides shared app dependencies.
 */
interface AppContainer {
    val recipeRepository: RecipeRepository
    val recipeImageManager: RecipeImageManager
    val themePreferencesManager: ThemePreferencesManager
    val alarmScheduler: AndroidAlarmScheduler
    val ingredientDao: IngredientDao
}

/**
 * Default implementation of [AppContainer].
 * Creates and provides app dependencies such as the database,
 * repository, API service, and managers.
 */
class AppDataContainer(private val context: Context): AppContainer {

    private val database: AppDatabase by lazy {
        AppDatabase.getDatabase(context)
    }

    private val json = Json {
        ignoreUnknownKeys = true
    }

    /**
     * HTTP client used for network requests.
     * Includes logging for API requests and responses.
     */
    private val okHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BODY
                }
            )
            .build()
    }

    /**
     * Retrofit instance used for API communication.
     * Configured with the Spoonacular API base URL and JSON converter.
     */
    private val retrofit by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.spoonacular.com/")
            .client(okHttpClient)
            .addConverterFactory(
                json.asConverterFactory(
                    "application/json".toMediaType()
                )
            )
            .build()
    }

    private val spoonacularApiService: SpoonacularApiService by lazy {
        retrofit.create(SpoonacularApiService::class.java)
    }

    private val recipeRemoteDataSource by lazy {
        RecipeRemoteDataSource(spoonacularApiService)
    }

    override val ingredientDao: IngredientDao by lazy {
        database.ingredientDao()
    }

    override val recipeRepository: RecipeRepository by lazy {
        RecipeRepository(
            recipeDao = database.recipeDao(),
            ingredientDao = database.ingredientDao(),
            stepDao = database.stepRecipeDao(),
            remoteDataSource = recipeRemoteDataSource
        )
    }

    override val recipeImageManager: RecipeImageManager by lazy {
        RecipeImageManager(context)
    }

    override val themePreferencesManager: ThemePreferencesManager by lazy {
        ThemePreferencesManager(context)
    }

    override val alarmScheduler: AndroidAlarmScheduler by lazy {
        AndroidAlarmScheduler(context)
    }
}