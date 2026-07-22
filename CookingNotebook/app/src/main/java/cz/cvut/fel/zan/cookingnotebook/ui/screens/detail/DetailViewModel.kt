package cz.cvut.fel.zan.cookingnotebook.ui.screens.detail

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cz.cvut.fel.zan.cookingnotebook.data.alarm.AlarmItem
import cz.cvut.fel.zan.cookingnotebook.data.alarm.AndroidAlarmScheduler
import cz.cvut.fel.zan.cookingnotebook.data.local.repository.RecipeRepository
import cz.cvut.fel.zan.cookingnotebook.domain.model.Recipe
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel responsible for managing recipe details screen state.
 * Handles recipe loading, tab selection, and cooking timer interactions.
 *
 * @property recipeId ID of the recipe being displayed.
 * @property repository Repository used for recipe data access.
 * @property alarmScheduler Scheduler responsible for cooking timer alarms.
 */
class DetailViewModel(
    private val recipeId: Long,
    private val repository: RecipeRepository,
    private val alarmScheduler: AndroidAlarmScheduler
) : ViewModel() {

    var selectedTab by mutableIntStateOf(0)
        private set

    fun onTabSelected(index: Int) {
        selectedTab = index
    }

    val recipe: StateFlow<Recipe?> =
        if (recipeId > 0L) {
            repository.getRecipeById(recipeId)
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = null
                )
        } else {
            MutableStateFlow(null)
        }

    var isTimerRunning by mutableStateOf(false)
        private set

    var remainingSeconds by mutableLongStateOf(0L)
        private set

    private var timerJob: Job? = null

    /**
     * Starts the cooking timer and schedules a system alarm notification.
     *
     * @param durationMinutes Timer duration in minutes.
     * @param recipeId ID of the recipe associated with the timer.
     * @param recipeTitle Recipe title used inside the notification.
     */
    fun startTimer(durationMinutes: Int, recipeId: Long, recipeTitle: String) {
        timerJob?.cancel()

        val totalSeconds = durationMinutes * 60L
        remainingSeconds = totalSeconds
        isTimerRunning   = true

        alarmScheduler.schedule(
            AlarmItem(
                recipeId = recipeId,
                recipeTitle = recipeTitle,
                triggerAtMillis = System.currentTimeMillis() + (durationMinutes * 60_000L)
            )
        )

        timerJob = viewModelScope.launch {
            while (remainingSeconds > 0) {
                delay(1_000L)
                remainingSeconds--
            }
            isTimerRunning = false
        }
    }

    /**
     * Cancels the active cooking timer and removes the scheduled alarm.
     * @param recipeId ID of the recipe associated with the timer.
     */
    fun cancelTimer(recipeId: Long) {
        timerJob?.cancel()
        timerJob = null
        isTimerRunning = false
        remainingSeconds = 0L
        alarmScheduler.cancel(recipeId)
    }

    /**
     * Clears active timer resources when the ViewModel is destroyed.
     */
   override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }

    /**
     * Creates a factory for constructing [DetailViewModel] instances.
     *
     * @param recipeId ID of the recipe to display.
     * @param repository Repository used for recipe data access.
     * @param alarmScheduler Scheduler responsible for timer alarms.
     * @return ViewModelProvider.Factory instance.
     */
    companion object {
        fun factory(
            recipeId: Long,
            repository: RecipeRepository,
            alarmScheduler: AndroidAlarmScheduler
        ) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                DetailViewModel(recipeId, repository, alarmScheduler) as T
        }
    }
}

