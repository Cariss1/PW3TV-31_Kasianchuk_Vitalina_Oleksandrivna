package ua.kpi.biogasmonitor.pw3.error

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/**
 * Утиліта для перевірки наявності підключення до Інтернету перед виконанням запиту (ПЗ №12).
 */
fun isInternetAvailable(context: Context): Boolean {
    val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = connectivityManager.activeNetwork ?: return false
    val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}