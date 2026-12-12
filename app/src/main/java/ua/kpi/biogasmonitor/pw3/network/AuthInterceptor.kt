package ua.kpi.biogasmonitor.pw3.network

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import ua.kpi.biogasmonitor.pw3.data.AuthDataStore

/**
 * OkHttp Interceptor для автоматичного додавання Bearer-токена до кожного запиту (ПЗ №11).
 */
class AuthInterceptor(private val authDataStore: AuthDataStore) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val token = runBlocking { authDataStore.tokenFlow.first() }

        val request = if (!token.isNullOrEmpty()) {
            original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            original
        }
        return chain.proceed(request)
    }
}