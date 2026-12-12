package ua.kpi.biogasmonitor.pw3.data

import ua.kpi.biogasmonitor.pw3.model.BiogasReactor

/**
 * Локальний Data Source для кешування даних біогазових реакторів у пам'яті (ПЗ №9).
 */
class LocalBiogasDataSource {

    private val reactors = mutableListOf<BiogasReactor>()

    fun getAll(): List<BiogasReactor> = reactors.toList()

    fun insert(item: BiogasReactor) {
        reactors.removeIf { it.id == item.id }
        reactors.add(item)
    }

    fun update(item: BiogasReactor) {
        reactors.replaceAll { if (it.id == item.id) item else it }
    }

    fun delete(id: Int) {
        reactors.removeIf { it.id == id }
    }

    fun clear() {
        reactors.clear()
    }

    /**
     * Фільтрація реакторів за назвою або температурним режимом.
     */
    fun filterByQuery(query: String): List<BiogasReactor> {
        if (query.isBlank()) return getAll()
        return reactors.filter {
            it.name.contains(query, ignoreCase = true) ||
                    it.regime.contains(query, ignoreCase = true)
        }
    }

    /**
     * Сортування реакторів за добовим виходом біогазу (м³/добу).
     */
    fun sortByBiogasOutput(descending: Boolean): List<BiogasReactor> {
        return if (descending) {
            reactors.sortedByDescending { it.dailyBiogasM3 }
        } else {
            reactors.sortedBy { it.dailyBiogasM3 }
        }
    }
}