package ua.kpi.biogasmonitor.pw3.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import ua.kpi.biogasmonitor.pw3.viewmodel.BiogasMainViewModel

@Composable
fun AuthScreen(viewModel: BiogasMainViewModel) {
    val token by viewModel.token.collectAsState()
    val role by viewModel.role.collectAsState()
    val protectedReport by viewModel.protectedReport.collectAsState()
    val adminReactors by viewModel.adminReactors.collectAsState()

    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "ПЗ №11: Токен-автентифікація та ролі (RBAC)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        if (token == null) {
            Text(
                "Тестові облікові записи:\n• Адміністратор: admin / admin123\n• Оператор: user / user123",
                style = MaterialTheme.typography.bodySmall
            )

            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Логін (Username)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Пароль (Password)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { username = "admin"; password = "admin123" }) {
                    Text("Заповнити ADMIN")
                }
                OutlinedButton(onClick = { username = "user"; password = "user123" }) {
                    Text("Заповнити OPERATOR")
                }
            }

            Button(
                onClick = { viewModel.login(username, password) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Увійти та отримати JWT-токен")
            }

            // Кнопка перевірки захищеного запиту без токена (демонстрація HTTP 401)
            OutlinedButton(
                onClick = { viewModel.loadProtectedReport() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Спробувати /protected без токена (HTTP 401)")
            }
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text("Авторизовано як: $role", fontWeight = FontWeight.Bold)
                    Text("Токен (DataStore): $token", style = MaterialTheme.typography.bodySmall)
                }
            }

            Button(
                onClick = { viewModel.loadProtectedReport() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Завантажити захищений звіт (/protected)")
            }

            protectedReport?.let { report ->
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Відповідь сервера (${report.serverTime}):", fontWeight = FontWeight.SemiBold)
                        Text(report.message)
                    }
                }
            }

            // Розмежування доступу у UI залежно від ролі (ADMIN vs OPERATOR)
            if (role == "ADMIN") {
                Button(
                    onClick = { viewModel.loadAdminDiagnostics() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Панель ADMIN: діагностика клапанів (/admin-only)")
                }

                adminReactors.forEach { r ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp)) {
                            Text("[ADMIN] ${r.name} — ${r.regime}", fontWeight = FontWeight.SemiBold)
                            Text("Примітка інженера: ${r.notes ?: "Норма"}")
                        }
                    }
                }
            } else {
                Text(
                    "Режим OPERATOR: адміністративна панель керування клапанами прихована.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            OutlinedButton(
                onClick = { viewModel.logout() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Вийти з системи (Logout)")
            }
        }
    }
}