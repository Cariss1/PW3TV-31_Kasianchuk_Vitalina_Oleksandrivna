package ua.kpi.biogasmonitor.pw3.network

import retrofit2.Response
import retrofit2.http.*
import ua.kpi.biogasmonitor.pw3.model.*

/**
 * REST API інтерфейс для взаємодії з сервером моніторингу біогазової установки.
 * Retrofit автоматично генерує реалізацію методів на основі HTTP-анотацій.
 */
interface BiogasApiService {

    // --- ПЗ №9 та №10: CRUD та телеметрія реакторів ---
    @GET("reactors")
    suspend fun getReactors(): List<BiogasReactor>

    @POST("reactors")
    suspend fun addReactor(@Body reactor: BiogasReactor): Response<BiogasReactor>

    @PUT("reactors/{id}")
    suspend fun updateReactor(
        @Path("id") id: Int,
        @Body reactor: BiogasReactor
    ): Response<BiogasReactor>

    @DELETE("reactors/{id}")
    suspend fun deleteReactor(@Path("id") id: Int): Response<Unit>

    // --- ПЗ №10: Прогнози виходу біогазу та агрегована статистика ---
    @GET("reactors/{id}/forecasts")
    suspend fun getForecasts(@Path("id") reactorId: Int): List<GasForecast>

    @GET("reactors/{id}/forecasts/stats")
    suspend fun getReactorStats(@Path("id") reactorId: Int): ReactorStats

    @GET("reactors/{id}/forecasts/generate/{days}")
    suspend fun generateForecasts(
        @Path("id") reactorId: Int,
        @Path("days") days: Int
    ): List<GasForecast>

    // --- ПЗ №11: Токен-базована автентифікація та захищені ендпоінти ---
    @POST("login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @GET("protected")
    suspend fun getProtectedReport(): ProtectedReport

    @GET("admin-only")
    suspend fun getAdminDiagnostics(): List<BiogasReactor>

    // --- ПЗ №12: Ендпоінт для тестування HTTP-помилок (400, 404, 500) ---
    @GET("biogas/error/{code}")
    suspend fun simulateError(@Path("code") code: Int): ProtectedReport
}