package cz.cvut.fel.zan.cookingnotebook.ui.navigation

/**
 * Contains all navigation routes used in the application.
 * Provides both static route constants and helper functions
 * for building dynamic navigation destinations.
 */
object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val FAVORITES = "favorites"
    const val SETTINGS = "settings"
    const val EDITOR = "editor"
    const val EDITOR_EDIT = "editor/{recipeId}"
    const val DETAIL = "details/{recipeId}"

    fun editorEdit(recipeId: Long): String = "editor/$recipeId"
    fun detail(recipeId: Long): String = "details/$recipeId"
}