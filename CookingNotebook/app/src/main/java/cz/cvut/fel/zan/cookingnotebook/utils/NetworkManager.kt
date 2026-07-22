package cz.cvut.fel.zan.cookingnotebook.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/**
 * Utility class responsible for checking the current internet connection state.
 * @property context application context used to access system services
 */
class NetworkManager(
    private val context: Context
) {

    /**
     * Checks whether the device currently has internet access.
     * @return `true` if internet is available, otherwise `false`
     */
    fun isInternetAvailable(): Boolean {

        val connectivityManager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE)
                    as ConnectivityManager

        val network = connectivityManager.activeNetwork ?: return false

        val capabilities =
            connectivityManager.getNetworkCapabilities(network)
                ?: return false

        return capabilities.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_INTERNET
        )
    }
}