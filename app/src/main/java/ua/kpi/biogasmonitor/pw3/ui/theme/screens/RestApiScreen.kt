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
fun RestApiScreen(viewModel: BiogasMainViewModel) {
    val reactors by viewModel.reactors.collectAsState()
    val forecasts by viewModel.forecasts.collectAsState()
    val stats by viewModel.stats.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Text(
                "ПЗ №10: REST API (Retrofit + Gson) — Прогноз біогазу",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(reactors, key = { it.id }) { reactor ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(reactor.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Режим ферментації: ${reactor.regime} | T = ${reactor.temperatureC} °C")
                    Text("Номінальний вихід: ${reactor.dailyBiogasM3} м³/добу (CH₄: ${reactor.methanePercent}%)")

                    // Статистика ефективності з ендпоінту /reactors/{id}/forecasts/stats
                    stats[reactor.id]?.let { st ->
                        HorizontalDivider()
                        Text("Агрегована статистика (JSON /stats):", fontWeight = FontWeight.SemiBold)
                        Text("• Середній біогаз: ${st.averageBiogasM3} м³/добу")
                        Text("• Середній метан: ${st.averageMethaneM3} м³/добу")
                        Text("• Середня температура: ${st.averageTempC} °C")
                        Text("• Ефективність метаногенезу: ${st.efficiencyPercent}%")
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { viewModel.loadForecastsAndStats(reactor.id) }) {
                            Text("Завантажити прогноз")
                        }
                        OutlinedButton(onClick = { viewModel.generateForecasts(reactor.id, 3) }) {
                            Text("+3 дні")
                        }
                    }

                    val reactorForecasts = forecasts[reactor.id] ?: emptyList()
                    if (reactorForecasts.isNotEmpty()) {
                        HorizontalDivider()
                        reactorForecasts.forEach { f ->
                            Text(
                                "${f.date}: Біогаз ${f.predictedBiogasM3} м³ | CH₄ ${f.predictedMethaneM3} м³ (${f.reactorTempC}°C)",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}