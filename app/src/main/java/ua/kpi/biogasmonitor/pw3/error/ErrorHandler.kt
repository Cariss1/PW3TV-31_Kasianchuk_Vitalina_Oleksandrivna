package ua.kpi.biogasmonitor.pw3.error

import android.content.Context
import android.util.Log
import retrofit2.HttpException
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Централізований обробник помилок мережевих запитів (ПЗ №12).
 * Формує зрозумілі повідомлення для користувача, пише у Logcat та файл error_log.txt.
 */
object ErrorHandler {

    private const val LOG_FILE_NAME = "error_log.txt"

    fun handleException(context: Context, e: Throwable): String {
        val userMessage = when (e) {
            is HttpException -> when (e.code()) {
                400 -> "HTTP 400: Некоректні параметри запиту до контролера"
                401 -> "HTTP 401: Потрібна автентифікація або токен протерміновано"
                403 -> "HTTP 403: Доступ заборонено (потрібні права ADMIN)"
                404 -> "HTTP 404: Ресурс або реактор не знайдено на сервері"
                500 -> "HTTP 500: Внутрішня помилка сервера телеметрії, спробуйте пізніше"
                503 -> "HTTP 503: Сервер тимчасово перевантажений"
                else -> "Помилка сервера: HTTP ${e.code()}"
            }
            is SocketTimeoutException -> "Перевищено час очікування відповіді від сервера (Timeout)"
            is IOException -> "Помилка мережевого з'єднання: перевірте підключення"
            else -> "Помилка виконання операції: ${e.localizedMessage ?: "Невідома помилка"}"
        }

        Log.e("BiogasErrorHandler", userMessage, e)
        logErrorToFile(context, userMessage)
        return userMessage
    }

    fun logErrorToFile(context: Context, message: String) {
        try {
            val file = File(context.filesDir, LOG_FILE_NAME)
            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            FileOutputStream(file, true).bufferedWriter().use { writer ->
                writer.write("[$timestamp] $message\n")
            }
        } catch (e: Exception) {
            Log.e("BiogasErrorHandler", "Не вдалося записати лог у файл: ${e.message}")
        }
    }

    fun readLogs(context: Context): List<String> {
        val file = File(context.filesDir, LOG_FILE_NAME)
        return if (file.exists()) {
            file.readLines().takeLast(15).reversed()
        } else {
            emptyList()
        }
    }

    fun clearLogs(context: Context) {
        val file = File(context.filesDir, LOG_FILE_NAME)
        if (file.exists()) file.delete()
    }
}