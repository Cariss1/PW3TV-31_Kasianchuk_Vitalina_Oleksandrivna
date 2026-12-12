package ua.kpi.biogasmonitor.pw3

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.biogasmonitor.pw3.ui.screens.*
import ua.kpi.biogasmonitor.pw3.ui.theme.BiogasMonitorApp_PW3Theme
import ua.kpi.biogasmonitor.pw3.viewmodel.BiogasMainViewModel
import ua.kpi.biogasmonitor.pw3.viewmodel.BiogasMainViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BiogasMonitorApp_PW3Theme {
                BiogasPw3MainApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BiogasPw3MainApp() {
    val context = LocalContext.current
    val viewModel: BiogasMainViewModel = viewModel(
        factory = BiogasMainViewModelFactory(context)
    )

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("ПЗ №9 Repo", "ПЗ №10 API", "ПЗ №11 Auth", "ПЗ №12 Errors")

    val snackbarMessage by viewModel.snackbarMessage.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            "Біогазова установка — ПР №3",
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
                TabRow(selectedTabIndex = selectedTab) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title, maxLines = 1) }
                        )
                    }
                }
                if (isLoading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(top = 12.dp)
        ) {
            when (selectedTab) {
                0 -> RepositoryScreen(viewModel)
                1 -> RestApiScreen(viewModel)
                2 -> AuthScreen(viewModel)
                3 -> ErrorHandlingScreen(viewModel)
            }
        }
    }
}