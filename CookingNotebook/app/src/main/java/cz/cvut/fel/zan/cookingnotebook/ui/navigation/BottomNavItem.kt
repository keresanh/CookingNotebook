package cz.cvut.fel.zan.cookingnotebook.ui.navigation

import androidx.annotation.StringRes
import cz.cvut.fel.zan.cookingnotebook.R

/**
 * Sealed class representing items displayed in the bottom navigation bar.
 * Stores navigation routes, labels, icons, and UI configuration for each tab.
 *
 * @property route The destination navigation route associated with the item.
 * @property labelRes The string resource identifier for the tab's user-facing title.
 * @property iconRes The drawable resource identifier for the tab's icon.
 * @property isCenter Set to true if the item requires prominent custom styling in the center of the bar.
 */
sealed class BottomNavItem(
    val route: String,
    @StringRes val labelRes: Int,
    val iconRes: Int,
    val isCenter: Boolean = false
) {
    object Home : BottomNavItem(
        route = Routes.HOME,
        labelRes = R.string.nav_home,
        iconRes = R.drawable.chef_hat_24dp_e3e3e3_fill0_wght400_grad0_opsz24
    )

    object Search : BottomNavItem(
        route = Routes.SEARCH,
        labelRes = R.string.nav_search,
        iconRes = R.drawable.search_24dp_e3e3e3_fill0_wght400_grad0_opsz24
    )

    object AddRecipe : BottomNavItem(
        route = Routes.EDITOR,
        labelRes = R.string.nav_add_recipe,
        iconRes = R.drawable.add_24dp_e3e3e3_fill0_wght400_grad0_opsz24,
        isCenter = true
    )

    object Favorites : BottomNavItem(
        route = Routes.FAVORITES,
        labelRes = R.string.nav_favorites,
        iconRes = R.drawable.favorite_24dp_e3e3e3_fill0_wght400_grad0_opsz24
    )

    object Settings : BottomNavItem(
        route = Routes.SETTINGS,
        labelRes = R.string.nav_settings,
        iconRes = R.drawable.settings_24dp_e3e3e3_fill0_wght400_grad0_opsz24
    )
}
