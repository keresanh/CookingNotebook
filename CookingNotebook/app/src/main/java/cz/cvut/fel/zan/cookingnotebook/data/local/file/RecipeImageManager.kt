package cz.cvut.fel.zan.cookingnotebook.data.local.file

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Repository that manages recipe and ingredient data.
 * Handles operations between local database DAOs ([RecipeDao], [IngredientDao], [StepRecipeDao])
 * and the remote API data source ([RecipeRemoteDataSource]).
 */
class RecipeImageManager(private val context: Context) {
    /**
     * Copies an image from the provided [Uri] into the app's internal storage directory.
     *
     * @param uri The source URI of the image to be saved.
     * @return Returns the absolute path of the saved file.
     * @throws IllegalStateException If the input stream for the URI cannot be opened.
     */
    suspend fun saveImageFromUri(uri: Uri): String = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "recipe_images")
            .also { it.mkdirs() }

        val fileName = "recipe_${System.currentTimeMillis()}.jpg"
        val targetFile = File(dir, fileName)

        context.contentResolver.openInputStream(uri)?.use { inputStream ->
            targetFile.outputStream().use { outputStream ->
                inputStream.copyTo(outputStream)
            }
        } ?: error("Could not open input stream for URI: $uri")

        targetFile.absolutePath
    }

    /**
     * Deletes a local image file from the storage directory by its absolute path.
     * @param path The absolute file path of the image to be deleted.
     */
    fun deleteImage(path: String) {
        try {
            val file = File(path)
            if (file.exists() && file.absolutePath.contains("recipe_images")) {
                file.delete()
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}