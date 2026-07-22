package cz.cvut.fel.zan.cookingnotebook

import cz.cvut.fel.zan.cookingnotebook.ui.CookingNotebookApp
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CookingNotebookApp(deepLinkRecipeId = intent.deepLinkRecipeId())

        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    companion object {
        const val EXTRA_RECIPE_ID = "recipeId"
    }
}
private fun Intent.deepLinkRecipeId(): Long? =
    getLongExtra(MainActivity.EXTRA_RECIPE_ID, -1L)
        .takeIf { it > 0L }