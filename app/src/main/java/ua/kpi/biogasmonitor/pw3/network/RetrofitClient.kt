package ua.kpi.biogasmonitor.pw3.network

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import ua.kpi.biogasmonitor.pw3.data.AuthDataStore

/**
 * Фабрика для створення Retrofit-клієнта з підключеним OkHttpClient,
 * інтерцептором авторизації та конвертером JSON (Gson).
 */
object RetrofitClient {
    private const val BASE_URL = "http://10.0.2.2:5156/"

    fun create(authDataStore: AuthDataStore): BiogasApiService {
        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(authDataStore))
            .addInterceptor(MockApiInterceptor())
            .build()

        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(BiogasApiService::class.java)
    }
}