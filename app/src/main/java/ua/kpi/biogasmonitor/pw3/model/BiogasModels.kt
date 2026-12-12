package ua.kpi.biogasmonitor.pw3.model

import com.google.gson.annotations.SerializedName

/**
 * Модель біогазового реактора (ПЗ №9, №10).
 * Описує стан ферментації та вихід біогазу.
 */
data class BiogasReactor(
    val id: Int,
    val name: String,
    val regime: String,          // "Мезофільний" (37°C) або "Термофільний" (55°C)
    val temperatureC: Double,
    val dailyBiogasM3: Double,   // Добовий вихід біогазу, м³/добу
    val methanePercent: Double,  // Вміст метану CH4, %
    val notes: String? = null
)

/**
 * Модель прогнозу вироблення біогазу та метану на добу (ПЗ №10).
 */
data class GasForecast(
    val id: Int,
    val reactorId: Int,
    val date: String,
    val predictedBiogasM3: Double,
    val predictedMethaneM3: Double,
    val reactorTempC: Double
)

/**
 * Агрегована статистика ефективності роботи біогазової установки (ПЗ №10).
 */
data class ReactorStats(
    val reactorId: Int,
    val averageBiogasM3: Double,
    val averageMethaneM3: Double,
    val averageTempC: Double,
    val efficiencyPercent: Double
)

/**
 * Запит та відповідь автентифікації (ПЗ №11).
 */
data class LoginRequest(
    @SerializedName("Username") val username: String,
    @SerializedName("Password") val password: String
)

data class LoginResponse(
    val token: String,
    val role: String,       // "ADMIN" або "OPERATOR"
    val expiresAt: Long     // Timestamp закінчення дії токена
)

/**
 * Відповідь захищеного ендпоінту (ПЗ №11).
 */
data class ProtectedReport(
    val message: String,
    val serverTime: String
)