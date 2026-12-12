package ua.kpi.biogasmonitor.pw3.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ua.kpi.biogasmonitor.pw3.viewmodel.BiogasMainViewModel

@Composable
fun ErrorHandlingScreen(viewModel: BiogasMainViewModel) {
    val retryStatus by viewModel.retryStatus.collectAsState()
    val errorLogs by viewModel.errorLogs.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Text(
                "ПЗ №12: Обробка мережевих помилок та Retry-логіка",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Button(
                onClick = { viewModel.fetchWithRetry(simulateTransient500 = true) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Запит телеметрії з Retry (2 збої 500 → успіх)")
            }
        }

        retryStatus?.let { status ->
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                ) {
                    Text(
                        text = "Статус Retry: $status",
                        modifier = Modifier.padding(12.dp),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        item {
            Text("Симуляція HTTP-помилок сервера:", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { viewModel.simulateHttpError(400) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("HTTP 400")
                }
                OutlinedButton(
                    onClick = { viewModel.simulateHttpError(404) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("HTTP 404")
                }
                OutlinedButton(
                    onClick = { viewModel.simulateHttpError(500) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("HTTP 500")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Журнал помилок (error_log.txt):", fontWeight = FontWeight.Bold)
                TextButton(onClick = { viewModel.clearErrorLogs() }) {
                    Text("Очистити")
                }
            }
        }

        if (errorLogs.isEmpty()) {
            item {
                Text(
                    "Записів про помилки поки немає.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        } else {
            items(errorLogs) { logLine ->
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = logLine,
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}