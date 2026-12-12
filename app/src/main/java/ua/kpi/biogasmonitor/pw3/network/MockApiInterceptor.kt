package ua.kpi.biogasmonitor.pw3.network

import com.google.gson.Gson
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import ua.kpi.biogasmonitor.pw3.model.*
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Локальний HTTP-сервер у вигляді OkHttp Interceptor.
 * Забезпечує повноцінну роботу Retrofit + Gson без зовнішнього бекенду,
 * включно з перевіркою токенів, CRUD-операціями та симуляцією HTTP-помилок.
 */
class MockApiInterceptor : Interceptor {

    private val gson = Gson()
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val reactors = mutableListOf(
        BiogasReactor(1, "Метантенк МТ-1 (Київ)", "Мезофільний", 37.5, 420.0, 62.5, "Стабільна ферментація"),
        BiogasReactor(2, "Метантенк МТ-2 (Біла Церква)", "Термофільний", 54.8, 680.0, 66.0, "Високе навантаження субстрату"),
        BiogasReactor(3, "Реактор БГ-3 (Вінниця)", "Мезофільний", 36.9, 310.0, 60.2, "Плановий моніторинг pH")
    )

    private val forecastsMap = mutableMapOf<Int, MutableList<GasForecast>>(
        1 to mutableListOf(
            GasForecast(101, 1, "2026-12-12", 425.0, 265.6, 37.5),
            GasForecast(102, 1, "2026-12-13", 432.0, 270.0, 37.8)
        ),
        2 to mutableListOf(
            GasForecast(201, 2, "2026-12-12", 690.0, 455.4, 55.0)
        ),
        3 to mutableListOf(
            GasForecast(301, 3, "2026-12-12", 315.0, 189.6, 37.0)
        )
    )

    private var transientFailureCounter = 0

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val path = request.url.encodedPath
        val method = request.method

        // Невелика імітація мережевої затримки
        Thread.sleep(250)

        return when {
            // 1. Автентифікація (ПЗ №11)
            path == "/login" && method == "POST" -> handleLogin(request)

            // 2. Захищений ресурс (потрібен будь-який валідний Bearer-токен)
            path == "/protected" && method == "GET" -> {
                val auth = request.header("Authorization")
                if (auth.isNullOrBlank() || !auth.startsWith("Bearer ")) {
                    buildResponse(request, 401, """{"msg":"HTTP 401 Unauthorized: відсутній токен"}""")
                } else {
                    val time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))
                    val report = ProtectedReport(
                        message = "Доступ дозволено. Тиск у газгольдері: 3.4 кПа, рівень H2S у нормі (45 ppm).",
                        serverTime = time
                    )
                    buildResponse(request, 200, gson.toJson(report))
                }
            }

            // 3. Ресурс лише для адміністратора (токен має містити ADMIN)
            path == "/admin-only" && method == "GET" -> {
                val auth = request.header("Authorization") ?: ""
                if (!auth.contains("ADMIN")) {
                    buildResponse(request, 403, """{"msg":"HTTP 403 Forbidden: потрібні права ADMIN"}""")
                } else {
                    buildResponse(request, 200, gson.toJson(reactors))
                }
            }

            // 4. Симуляція помилок (ПЗ №12)
            path.startsWith("/biogas/error/") -> {
                val code = path.substringAfterLast("/").toIntOrNull() ?: 500
                buildResponse(request, code, """{"msg":"Simulated server error $code"}""")
            }

            // 5. CRUD реакторів (ПЗ №9, №10)
            path == "/reactors" && method == "GET" -> {
                buildResponse(request, 200, gson.toJson(reactors))
            }

            path == "/reactors" && method == "POST" -> {
                val bodyStr = readBody(request)
                val newItem = gson.fromJson(bodyStr, BiogasReactor::class.java)
                val nextId = (reactors.maxOfOrNull { it.id } ?: 0) + 1
                val created = newItem.copy(id = nextId)
                reactors.add(created)
                buildResponse(request, 201, gson.toJson(created))
            }

            path.startsWith("/reactors/") && method == "PUT" -> {
                val id = path.substringAfterLast("/").toIntOrNull() ?: -1
                val updated = gson.fromJson(readBody(request), BiogasReactor::class.java).copy(id = id)
                val idx = reactors.indexOfFirst { it.id == id }
                if (idx >= 0) {
                    reactors[idx] = updated
                    buildResponse(request, 200, gson.toJson(updated))
                } else {
                    buildResponse(request, 404, """{"msg":"Reactor not found"}""")
                }
            }

            path.startsWith("/reactors/") && method == "DELETE" -> {
                val id = path.substringAfterLast("/").toIntOrNull() ?: -1
                reactors.removeIf { it.id == id }
                buildResponse(request, 200, "{}")
            }

            // 6. Статистика реактора (ПЗ №10)
            path.matches(Regex("/reactors/\\d+/forecasts/stats")) -> {
                val id = path.split("/")[2].toInt()
                val list = forecastsMap[id] ?: emptyList()
                val reactor = reactors.find { it.id == id }
                val avgBiogas = if (list.isNotEmpty()) list.map { it.predictedBiogasM3 }.average() else (reactor?.dailyBiogasM3 ?: 400.0)
                val avgMethane = if (list.isNotEmpty()) list.map { it.predictedMethaneM3 }.average() else avgBiogas * 0.62
                val avgTemp = if (list.isNotEmpty()) list.map { it.reactorTempC }.average() else (reactor?.temperatureC ?: 37.5)
                val eff = ((avgMethane / avgBiogas) * 100.0 * 1.35).coerceAtMost(96.5)

                val stats = ReactorStats(
                    reactorId = id,
                    averageBiogasM3 = (avgBiogas * 100).roundToInt() / 100.0,
                    averageMethaneM3 = (avgMethane * 100).roundToInt() / 100.0,
                    averageTempC = (avgTemp * 10).roundToInt() / 10.0,
                    efficiencyPercent = (eff * 100).roundToInt() / 100.0
                )
                buildResponse(request, 200, gson.toJson(stats))
            }

            // 7. Генерація прогнозів на N днів (ПЗ №10)
            path.matches(Regex("/reactors/\\d+/forecasts/generate/\\d+")) -> {
                val parts = path.split("/")
                val id = parts[2].toInt()
                val days = parts[5].toInt()
                val reactor = reactors.find { it.id == id }
                val baseGas = reactor?.dailyBiogasM3 ?: 400.0
                val ch4Ratio = (reactor?.methanePercent ?: 62.0) / 100.0
                val baseTemp = reactor?.temperatureC ?: 37.5

                val existing = forecastsMap.getOrPut(id) { mutableListOf() }
                val generated = (1..days).map { offset ->
                    val factor = Random.nextDouble(0.94, 1.08)
                    val gas = ((baseGas * factor) * 10).roundToInt() / 10.0
                    val ch4 = ((gas * ch4Ratio) * 10).roundToInt() / 10.0
                    val temp = ((baseTemp + Random.nextDouble(-0.6, 0.7)) * 10).roundToInt() / 10.0
                    GasForecast(
                        id = Random.nextInt(1000, 9999),
                        reactorId = id,
                        date = LocalDate.now().plusDays((existing.size + offset).toLong()).toString(),
                        predictedBiogasM3 = gas,
                        predictedMethaneM3 = ch4,
                        reactorTempC = temp
                    )
                }
                existing.addAll(generated)
                buildResponse(request, 200, gson.toJson(generated))
            }

            // 8. Список прогнозів реактора (ПЗ №10)
            path.matches(Regex("/reactors/\\d+/forecasts")) -> {
                val id = path.split("/")[2].toInt()
                val list = forecastsMap[id] ?: emptyList()
                buildResponse(request, 200, gson.toJson(list))
            }

            else -> buildResponse(request, 404, """{"msg":"Endpoint not found: $path"}""")
        }
    }

    private fun handleLogin(request: Request): Response {
        val creds = gson.fromJson(readBody(request), LoginRequest::class.java)
        val expiresAt = System.currentTimeMillis() + 30 * 60 * 1000L // 30 хв
        return when {
            creds.username == "admin" && creds.password == "admin123" -> {
                val resp = LoginResponse("jwt_mock_ADMIN_${System.currentTimeMillis()}", "ADMIN", expiresAt)
                buildResponse(request, 200, gson.toJson(resp))
            }
            creds.username == "user" && creds.password == "user123" -> {
                val resp = LoginResponse("jwt_mock_OPERATOR_${System.currentTimeMillis()}", "OPERATOR", expiresAt)
                buildResponse(request, 200, gson.toJson(resp))
            }
            else -> buildResponse(request, 401, """{"msg":"Invalid credentials"}""")
        }
    }

    private fun readBody(request: Request): String {
        val buffer = Buffer()
        request.body?.writeTo(buffer)
        return buffer.readUtf8()
    }

    private fun buildResponse(request: Request, code: Int, json: String): Response {
        return Response.Builder()
            .code(code)
            .message(if (code in 200..299) "OK" else "Error $code")
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .body(json.toResponseBody(jsonMediaType))
            .addHeader("Content-Type", "application/json")
            .build()
    }
}