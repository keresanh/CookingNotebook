package cz.cvut.fel.zan.cookingnotebook

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import cz.cvut.fel.zan.cookingnotebook.data.local.db.AppContainer
import cz.cvut.fel.zan.cookingnotebook.data.local.db.AppDataContainer
import cz.cvut.fel.zan.cookingnotebook.receiver.AlarmReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Main application class for the Cooking Notebook app.
 *
 * Responsible for:
 * - initializing dependency container
 * - creating notification channels
 * - preloading default application data
 *
 * This class is created once during the app lifecycle
 * and remains alive while the application process exists.
 */
class CookingNotebookApplication : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppDataContainer(this)

        createNotificationChannel()

        CoroutineScope(Dispatchers.IO).launch {
            container.recipeRepository.populateDefaultIngredients()
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                AlarmReceiver.CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.notif_channel_desc)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }
}