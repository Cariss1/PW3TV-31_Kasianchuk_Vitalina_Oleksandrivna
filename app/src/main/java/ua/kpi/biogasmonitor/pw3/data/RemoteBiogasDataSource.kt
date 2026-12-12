package ua.kpi.biogasmonitor.pw3.data

import ua.kpi.biogasmonitor.pw3.model.BiogasReactor
import ua.kpi.biogasmonitor.pw3.model.GasForecast
import ua.kpi.biogasmonitor.pw3.model.ReactorStats
import ua.kpi.biogasmonitor.pw3.network.BiogasApiService

/**
 * Віддалений Data Source для взаємодії з REST API через Retrofit (ПЗ №9, №10).
 */
class RemoteBiogasDataSource(private val api: BiogasApiService) {

    suspend fun fetchReactors(): List<BiogasReactor> = api.getReactors()

    suspend fun createReactor(reactor: BiogasReactor): BiogasReactor {
        val response = api.addReactor(reactor)
        if (response.isSuccessful && response.body() != null) {
            return response.body()!!
        }
        throw Exception("Помилка додавання реактора: HTTP ${response.code()}")
    }

    suspend fun updateReactor(reactor: BiogasReactor): BiogasReactor {
        val response = api.updateReactor(reactor.id, reactor)
        if (response.isSuccessful && response.body() != null) {
            return response.body()!!
        }
        throw Exception("Помилка оновлення реактора: HTTP ${response.code()}")
    }

    suspend fun deleteReactor(id: Int) {
        val response = api.deleteReactor(id)
        if (!response.isSuccessful) {
            throw Exception("Помилка видалення реактора: HTTP ${response.code()}")
        }
    }

    suspend fun fetchForecasts(reactorId: Int): List<GasForecast> =
        api.getForecasts(reactorId)

    suspend fun fetchStats(reactorId: Int): ReactorStats =
        api.getReactorStats(reactorId)

    suspend fun generateForecasts(reactorId: Int, days: Int): List<GasForecast> =
        api.generateForecasts(reactorId, days)
}