package ua.kpi.biogasmonitor.pw3.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import ua.kpi.biogasmonitor.pw3.data.*
import ua.kpi.biogasmonitor.pw3.error.ErrorHandler
import ua.kpi.biogasmonitor.pw3.error.isInternetAvailable
import ua.kpi.biogasmonitor.pw3.model.*
import ua.kpi.biogasmonitor.pw3.network.BiogasApiService
import ua.kpi.biogasmonitor.pw3.network.RetrofitClient
typealias ForecastMap = Map<Int, List<GasForecast>>
typealias StatsMap = Map<Int, ReactorStats>


class BiogasMainViewModel(
    private val appContext: Context,
    private val authDataStore: AuthDataStore,
    private val api: BiogasApiService,
    private val repository: BiogasRepository
) : ViewModel() {

    // --- Стан ПЗ №9 (Repository + DataSource) ---
    private val _reactors = MutableStateFlow<List<BiogasReactor>>(emptyList())
    val reactors: StateFlow<List<BiogasReactor>> = _reactors.asStateFlow()

    private val _summary = MutableStateFlow(
        BiogasComplexSummary(0.0, 0.0, 0.0, "Очікування завантаження")
    )
    val summary: StateFlow<BiogasComplexSummary> = _summary.asStateFlow()

    // --- Стан ПЗ №10 (REST API: прогнози та статистика) ---
    private val _forecasts = MutableStateFlow<ForecastMap>(emptyMap())
    val forecasts: StateFlow<ForecastMap> = _forecasts.asStateFlow()

    private val _stats = MutableStateFlow<StatsMap>(emptyMap())
    val stats: StateFlow<StatsMap> = _stats.asStateFlow()

    // --- Стан ПЗ №11 (Автентифікація та ролі) ---
    private val _token = MutableStateFlow<String?>(null)
    val token: StateFlow<String?> = _token.asStateFlow()

    private val _role = MutableStateFlow<String?>(null)
    val role: StateFlow<String?> = _role.asStateFlow()

    private val _tokenExpiresAt = MutableStateFlow(0L)
    val tokenExpiresAt: StateFlow<Long> = _tokenExpiresAt.asStateFlow()

    private val _protectedReport = MutableStateFlow<ProtectedReport?>(null)
    val protectedReport: StateFlow<ProtectedReport?> = _protectedReport.asStateFlow()

    private val _adminReactors = MutableStateFlow<List<BiogasReactor>>(emptyList())
    val adminReactors: StateFlow<List<BiogasReactor>> = _adminReactors.asStateFlow()

    // --- Стан ПЗ №12 (Завантаження, Snackbar-повідомлення та журнал помилок) ---
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _errorLogs = MutableStateFlow<List<String>>(emptyList())
    val errorLogs: StateFlow<List<String>> = _errorLogs.asStateFlow()

    private val _retryStatus = MutableStateFlow<String?>(null)
    val retryStatus: StateFlow<String?> = _retryStatus.asStateFlow()

    init {
        viewModelScope.launch {
            authDataStore.tokenFlow.collect { _token.value = it }
        }
        viewModelScope.launch {
            authDataStore.roleFlow.collect { _role.value = it }
        }
        viewModelScope.launch {
            authDataStore.expiresAtFlow.collect { _tokenExpiresAt.value = it }
        }
        loadReactors(forceRefresh = false)
        refreshErrorLogs()
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    // =========================================================================
    // ПЗ №9: Робота з Repository (кеш, агрегація, фільтрація, сортування, CRUD)
    // =========================================================================
    fun loadReactors(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val (list, sourceLabel) = repository.getReactors(forceRefresh)
                _reactors.value = list
                _summary.value = repository.calculateSummary(list, sourceLabel)
            } catch (e: Throwable) {
                _snackbarMessage.value = ErrorHandler.handleException(appContext, e)
                refreshErrorLogs()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun addReactor(name: String, regime: String, tempC: Double, biogasM3: Double, methanePct: Double) {
        viewModelScope.launch {
            try {
                val newItem = BiogasReactor(
                    id = 0,
                    name = name,
                    regime = regime,
                    temperatureC = tempC,
                    dailyBiogasM3 = biogasM3,
                    methanePercent = methanePct,
                    notes = "Додано оператором"
                )
                repository.addReactor(newItem)
                loadReactors(forceRefresh = false)
                _snackbarMessage.value = "Реактор «$name» успішно додано та закешовано"
            } catch (e: Throwable) {
                _snackbarMessage.value = ErrorHandler.handleException(appContext, e)
                refreshErrorLogs()
            }
        }
    }

    fun deleteReactor(id: Int) {
        viewModelScope.launch {
            try {
                repository.deleteReactor(id)
                loadReactors(forceRefresh = false)
                _snackbarMessage.value = "Реактор #$id видалено"
            } catch (e: Throwable) {
                _snackbarMessage.value = ErrorHandler.handleException(appContext, e)
                refreshErrorLogs()
            }
        }
    }

    fun filterReactors(query: String) {
        val filtered = repository.filterReactors(query)
        _reactors.value = filtered
        _summary.value = repository.calculateSummary(
            filtered,
            if (query.isBlank()) "Локальний кеш" else "Фільтр: «$query»"
        )
    }

    fun sortReactors(descending: Boolean) {
        _reactors.value = repository.sortReactors(descending)
    }

    // =========================================================================
    // ПЗ №10: REST API (прогнози вироблення CH4 та статистика ефективності)
    // =========================================================================
    fun loadForecastsAndStats(reactorId: Int) {
        viewModelScope.launch {
            try {
                val forecastList = repository.getForecasts(reactorId)
                val reactorStats = repository.getStats(reactorId)
                _forecasts.value = _forecasts.value + (reactorId to forecastList)
                _stats.value = _stats.value + (reactorId to reactorStats)
            } catch (e: Throwable) {
                _snackbarMessage.value = ErrorHandler.handleException(appContext, e)
                refreshErrorLogs()
            }
        }
    }

    fun generateForecasts(reactorId: Int, days: Int = 3) {
        viewModelScope.launch {
            try {
                repository.generateForecasts(reactorId, days)
                loadForecastsAndStats(reactorId)
                _snackbarMessage.value = "Згенеровано прогноз біогазу на $days дн."
            } catch (e: Throwable) {
                _snackbarMessage.value = ErrorHandler.handleException(appContext, e)
                refreshErrorLogs()
            }
        }
    }

    // =========================================================================
    // ПЗ №11: Токен-базована автентифікація та розмежування прав доступу
    // =========================================================================
    fun login(username: String, password: String) {
        if (username.isBlank() || password.isBlank()) {
            _snackbarMessage.value = "Введіть логін та пароль"
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val response = api.login(LoginRequest(username.trim(), password.trim()))
                authDataStore.saveSession(response.token, response.role, response.expiresAt)
                _snackbarMessage.value = "Успішний вхід! Роль: ${response.role}"
            } catch (e: Throwable) {
                _snackbarMessage.value = ErrorHandler.handleException(appContext, e)
                refreshErrorLogs()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            authDataStore.clearSession()
            _protectedReport.value = null
            _adminReactors.value = emptyList()
            _snackbarMessage.value = "Сесію завершено, токен видалено"
        }
    }

    fun loadProtectedReport() {
        viewModelScope.launch {
            if (_tokenExpiresAt.value > 0L && System.currentTimeMillis() > _tokenExpiresAt.value) {
                _snackbarMessage.value = "Термін дії токена вичерпано! Виконайте повторний вхід"
                logout()
                return@launch
            }
            try {
                _protectedReport.value = api.getProtectedReport()
            } catch (e: Throwable) {
                _snackbarMessage.value = ErrorHandler.handleException(appContext, e)
                refreshErrorLogs()
            }
        }
    }

    fun loadAdminDiagnostics() {
        viewModelScope.launch {
            try {
                _adminReactors.value = api.getAdminDiagnostics()
                _snackbarMessage.value = "Завантажено інженерну діагностику ADMIN"
            } catch (e: Throwable) {
                _snackbarMessage.value = ErrorHandler.handleException(appContext, e)
                refreshErrorLogs()
            }
        }
    }

    // =========================================================================
    // ПЗ №12: Обробка мережевих помилок, retry-логіка та журналювання
    // =========================================================================
    fun fetchWithRetry(simulateTransient500: Boolean = false) {
        if (!isInternetAvailable(appContext)) {
            val msg = "Немає підключення до Інтернету"
            _snackbarMessage.value = msg
            ErrorHandler.logErrorToFile(appContext, msg)
            refreshErrorLogs()
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            val maxRetries = 3
            var attempt = 0
            while (attempt < maxRetries) {
                attempt++
                _retryStatus.value = "Спроба запиту #$attempt з $maxRetries..."
                try {
                    if (simulateTransient500 && attempt < maxRetries) {
                        // Імітуємо тимчасовий збій 500 на перших 2 спробах, а на 3-й — успіх
                        api.simulateError(500)
                    } else {
                        val (list, source) = repository.getReactors(forceRefresh = true)
                        _reactors.value = list
                        _summary.value = repository.calculateSummary(list, source)
                        _retryStatus.value = "Успішно виконано на спробі #$attempt"
                        _snackbarMessage.value = "Телеметрію оновлено (спроба #$attempt)"
                        _isLoading.value = false
                        return@launch
                    }
                } catch (e: Throwable) {
                    val handledMsg = ErrorHandler.handleException(appContext, e)
                    refreshErrorLogs()
                    if (attempt < maxRetries && (e !is HttpException || e.code() in listOf(500, 503))) {
                        _retryStatus.value = "Помилка ($handledMsg). Повтор через 1.2 с..."
                        delay(1200L)
                    } else {
                        _retryStatus.value = "Запит завершився помилкою після $attempt спроб"
                        _snackbarMessage.value = handledMsg
                        break
                    }
                }
            }
            _isLoading.value = false
        }
    }

    fun simulateHttpError(code: Int) {
        if (!isInternetAvailable(appContext)) {
            _snackbarMessage.value = "Немає підключення до Інтернету"
            return
        }
        viewModelScope.launch {
            try {
                api.simulateError(code)
            } catch (e: Throwable) {
                _snackbarMessage.value = ErrorHandler.handleException(appContext, e)
                refreshErrorLogs()
            }
        }
    }

    fun refreshErrorLogs() {
        _errorLogs.value = ErrorHandler.readLogs(appContext)
    }

    fun clearErrorLogs() {
        ErrorHandler.clearLogs(appContext)
        _errorLogs.value = emptyList()
        _snackbarMessage.value = "Журнал помилок error_log.txt очищено"
    }
}

class BiogasMainViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val appContext = context.applicationContext
        val dataStore = AuthDataStore(appContext)
        val apiService = RetrofitClient.create(dataStore)
        val repository = BiogasRepository(
            local = LocalBiogasDataSource(),
            remote = RemoteBiogasDataSource(apiService)
        )
        @Suppress("UNCHECKED_CAST")
        return BiogasMainViewModel(appContext, dataStore, apiService, repository) as T
    }
}