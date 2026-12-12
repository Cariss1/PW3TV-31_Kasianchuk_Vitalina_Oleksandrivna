package ua.kpi.biogasmonitor.pw3.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ua.kpi.biogasmonitor.pw3.viewmodel.BiogasMainViewModel

@Composable
fun RepositoryScreen(viewModel: BiogasMainViewModel) {
    val reactors by viewModel.reactors.collectAsState()
    val summary by viewModel.summary.collectAsState()

    var filterQuery by remember { mutableStateOf("") }
    var sortDescending by remember { mutableStateOf(true) }

    var newName by remember { mutableStateOf("") }
    var newRegime by remember { mutableStateOf("Мезофільний") }
    var newTemp by remember { mutableStateOf("37.5") }
    var newBiogas by remember { mutableStateOf("") }
    var newMethane by remember { mutableStateOf("62.0") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Text(
                "ПЗ №9: Repository, DataSource та кешування",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        // Картка зведеної бізнес-аналітики (агрегація в Repository)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("Зведення біогазового комплексу", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text("Сумарний біогаз: ${summary.totalDailyBiogasM3} м³/добу")
                    Text("Чистий метан (CH₄): ${summary.totalDailyMethaneM3} м³/добу")
                    Text("Середня температура: ${summary.averageTemperatureC} °C")
                    Text(
                        "Джерело: ${summary.sourceLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Фільтрація, сортування та примусове оновлення з API
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = {
                        filterQuery = it
                        viewModel.filterReactors(it)
                    },
                    label = { Text("Фільтр (назва / режим)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                FilledTonalIconButton(onClick = {
                    sortDescending = !sortDescending
                    viewModel.sortReactors(sortDescending)
                }) {
                    Icon(Icons.Default.Sort, contentDescription = "Сортувати")
                }
                IconButton(onClick = { viewModel.loadReactors(forceRefresh = true) }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Оновити з API")
                }
            }
        }

        // Форма додавання нового реактора
        item {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Додати новий метантенк", fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Назва реактора (напр. МТ-4)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = newRegime == "Мезофільний",
                            onClick = { newRegime = "Мезофільний"; newTemp = "37.5" },
                            label = { Text("Мезофільний") }
                        )
                        FilterChip(
                            selected = newRegime == "Термофільний",
                            onClick = { newRegime = "Термофільний"; newTemp = "55.0" },
                            label = { Text("Термофільний") }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newBiogas,
                            onValueChange = { newBiogas = it },
                            label = { Text("Біогаз, м³/д") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = newMethane,
                            onValueChange = { newMethane = it },
                            label = { Text("CH₄, %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            val gas = newBiogas.toDoubleOrNull()
                            val ch4 = newMethane.toDoubleOrNull() ?: 60.0
                            val t = newTemp.toDoubleOrNull() ?: 37.5
                            if (newName.isNotBlank() && gas != null && gas > 0) {
                                viewModel.addReactor(newName.trim(), newRegime, t, gas, ch4)
                                newName = ""
                                newBiogas = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Додати реактор через Repository")
                    }
                }
            }
        }

        // Список реакторів
        items(reactors, key = { it.id }) { reactor ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(reactor.name, fontWeight = FontWeight.Bold)
                        Text("Режим: ${reactor.regime} (${reactor.temperatureC} °C)")
                        Text("Вихід: ${reactor.dailyBiogasM3} м³/добу | CH₄: ${reactor.methanePercent}%")
                    }
                    IconButton(onClick = { viewModel.deleteReactor(reactor.id) }) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Видалити",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}