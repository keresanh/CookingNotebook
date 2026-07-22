package cz.cvut.fel.zan.cookingnotebook.data.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import cz.cvut.fel.zan.cookingnotebook.receiver.AlarmReceiver

/**
 * Schedules and cancels cooking timer alarms.
 *
 * This class uses Android's AlarmManager to:
 * - schedule recipe timers
 * - wake the device when the timer finishes
 * - show notifications through AlarmReceiver
 *
 * @property context application context used to access system services
 */
class AndroidAlarmScheduler(private val context: Context) {
    private val alarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    /**
     * Creates and schedules a timer alarm.
     *
     * If exact alarms are available, the timer will trigger at the exact requested time.
     * Otherwise, the system schedules a regular alarm.
     *
     * @param item contains recipe information and timer trigger time
     */
    fun schedule(item: AlarmItem) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmReceiver.EXTRA_RECIPE_ID, item.recipeId)
            putExtra(AlarmReceiver.EXTRA_RECIPE_TITLE, item.recipeTitle)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            item.recipeId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                item.triggerAtMillis,
                pendingIntent
            )
        } else {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                item.triggerAtMillis,
                pendingIntent
            )
        }
    }

    /**
     * Removes a previously scheduled timer alarm.
     *
     * @param recipeId id of the recipe whose timer should be cancelled
     */
    fun cancel(recipeId: Long) {
        val intent = Intent(context, AlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            recipeId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}