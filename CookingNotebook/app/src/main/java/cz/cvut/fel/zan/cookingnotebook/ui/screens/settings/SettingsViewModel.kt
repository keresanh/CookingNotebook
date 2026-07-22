package cz.cvut.fel.zan.cookingnotebook.ui.screens.settings

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cz.cvut.fel.zan.cookingnotebook.CookingNotebookApplication
import cz.cvut.fel.zan.cookingnotebook.data.local.datastore.ThemePreferencesManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel responsible for managing application theme settings.
 *
 * Handles:
 * - observing current dark mode state,
 * - updating theme preferences,
 * - exposing reactive UI state for the settings screen.
 *
 * @property themeManager Manager responsible for storing and retrieving
 * theme preferences from persistent storage.
 */
class SettingsViewModel(
    private val themeManager: ThemePreferencesManager
) : ViewModel() {

    val isDarkMode: StateFlow<Boolean> = themeManager.isDarkMode
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            themeManager.setDarkMode(enabled)
        }
    }

    /**
     * Factory used for creating [SettingsViewModel] with required dependencies.
     * @param application Application instance used for accessing dependency container.
     */
    companion object {
        fun factory(application: Application) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val manager = (application as CookingNotebookApplication)
                    .container.themePreferencesManager
                return SettingsViewModel(manager) as T
            }
        }
    }
}