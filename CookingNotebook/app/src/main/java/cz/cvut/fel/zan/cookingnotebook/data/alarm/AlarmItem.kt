package cz.cvut.fel.zan.cookingnotebook.data.alarm

/**
 * Represents a cooking timer alarm.
 *
 * Stores information needed to show a notification
 * when the timer finishes.
 *
 * @property recipeId id of the recipe connected to the timer
 * @property recipeTitle recipe title shown in the notification
 * @property triggerAtMillis time when the alarm should start
 */
data class AlarmItem(
    val recipeId: Long,
    val recipeTitle: String,
    val triggerAtMillis: Long
)