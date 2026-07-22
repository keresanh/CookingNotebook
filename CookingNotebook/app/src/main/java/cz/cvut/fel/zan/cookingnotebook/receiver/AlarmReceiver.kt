package cz.cvut.fel.zan.cookingnotebook.receiver

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.TaskStackBuilder
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import cz.cvut.fel.zan.cookingnotebook.MainActivity
import cz.cvut.fel.zan.cookingnotebook.R

/**
 * Shows a notification when a cooking timer finishes.
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val recipeId = intent.getLongExtra(EXTRA_RECIPE_ID, 0L)
        val recipeTitle = intent.getStringExtra(EXTRA_RECIPE_TITLE)
            ?: context.getString(R.string.app_name)

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notificationManager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notif_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notif_channel_desc)
                }
            )
        }

        val deepLinkIntent =
            Intent(
                context,
                MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_RECIPE_ID, recipeId)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent: PendingIntent = TaskStackBuilder.create(context).run {
            addNextIntentWithParentStack(deepLinkIntent)
            getPendingIntent(
                recipeId.toInt(),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        } ?: return

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(context.getString(R.string.notif_timer_title))
            .setContentText(context.getString(R.string.notif_timer_text, recipeTitle))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        notificationManager.notify(recipeId.toInt(), notification)
    }

    companion object {
        const val CHANNEL_ID = "cooking_timer_channel"
        const val EXTRA_RECIPE_ID = "recipe_id"
        const val EXTRA_RECIPE_TITLE = "recipe_title"
    }
}