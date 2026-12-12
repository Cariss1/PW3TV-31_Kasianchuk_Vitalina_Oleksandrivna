package ua.kpi.biogasmonitor.pw3.data

import ua.kpi.biogasmonitor.pw3.model.BiogasReactor
import ua.kpi.biogasmonitor.pw3.model.GasForecast
import ua.kpi.biogasmonitor.pw3.model.ReactorStats
import kotlin.math.roundToInt

/**
 * Зведена бізнес-аналітика по всій біогазовій станції (ПЗ №9).
 */
data class BiogasComplexSummary(
    val totalDailyBiogasM3: Double,
    val totalDailyMethaneM3: Double,
    val averageTemperatureC: Double,
    val sourceLabel: String // "Локальний кеш (TTL активний)" або "REST API (оновлено)"
)

/**
 * Repository шар (ПЗ №9): агрегує локальне та віддалене джерела даних,
 * керує кешуванням (TTL), виконує бізнес-розрахунки, фільтрацію та сортування.
 */
class BiogasRepository(
    private val local: LocalBiogasDataSource,
    private val remote: RemoteBiogasDataSource
) {
    private val cacheTTL = 5 * 60 * 1000L // 5 хвилин
    private var lastFetchTime = 0L

    /**
     * Отримує список реакторів із підтримкою кешування та fallback на кеш при помилці.
     */
    suspend fun getReactors(forceRefresh: Boolean = false): Pair<List<BiogasReactor>, String> {
        val now = System.currentTimeMillis()
        val cached = local.getAll()

        if (!forceRefresh && cached.isNotEmpty() && (now - lastFetchTime) < cacheTTL) {
            return cached to "Локальний кеш (актуальний)"
        }

        return try {
            val remoteList = remote.fetchReactors()
            local.clear()
            remoteList.forEach { local.insert(it) }
            lastFetchTime = now
            remoteList to "REST API (синхронізовано з кешем)"
        } catch (e: Exception) {
            if (cached.isNotEmpty()) {
                cached to "Офлайн-кеш (помилка мережі: ${e.message})"
            } else {
                throw e
            }
        }
    }

    suspend fun addReactor(reactor: BiogasReactor): BiogasReactor {
        val created = remote.createReactor(reactor)
        local.insert(created)
        return created
    }

    suspend fun deleteReactor(id: Int) {
        remote.deleteReactor(id)
        local.delete(id)
    }

    fun filterReactors(query: String): List<BiogasReactor> = local.filterByQuery(query)

    fun sortReactors(descending: Boolean): List<BiogasReactor> = local.sortByBiogasOutput(descending)

    /**
     * Бізнес-логіка агрегації: обчислює сумарний вихід біогазу, чистого метану CH4
     * та середню температуру ферментації по всіх активних реакторах.
     */
    fun calculateSummary(list: List<BiogasReactor>, sourceLabel: String): BiogasComplexSummary {
        if (list.isEmpty()) {
            return BiogasComplexSummary(0.0, 0.0, 0.0, sourceLabel)
        }
        val totalGas = list.sumOf { it.dailyBiogasM3 }
        val totalCh4 = list.sumOf { it.dailyBiogasM3 * (it.methanePercent / 100.0) }
        val avgTemp = list.map { it.temperatureC }.average()

        return BiogasComplexSummary(
            totalDailyBiogasM3 = (totalGas * 10).roundToInt() / 10.0,
            totalDailyMethaneM3 = (totalCh4 * 10).roundToInt() / 10.0,
            averageTemperatureC = (avgTemp * 10).roundToInt() / 10.0,
            sourceLabel = sourceLabel
        )
    }

    // Методи для ПЗ №10 (прогнози та статистика)
    suspend fun getForecasts(reactorId: Int): List<GasForecast> =
        remote.fetchForecasts(reactorId).sortedBy { it.date }

    suspend fun getStats(reactorId: Int): ReactorStats =
        remote.fetchStats(reactorId)

    suspend fun generateForecasts(reactorId: Int, days: Int): List<GasForecast> =
        remote.generateForecasts(reactorId, days)
}