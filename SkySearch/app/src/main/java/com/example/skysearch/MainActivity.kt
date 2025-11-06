package com.example.skysearch

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.skysearch.data.NotificationHelper
import com.example.skysearch.ui.theme.FlightStatisticsScreen
import com.example.skysearch.ui.theme.FlightStatisticsViewModel
import com.example.skysearch.ui.theme.FlightTrackerScreen
import com.example.skysearch.ui.theme.FlightTrackingViewModel
import com.example.skysearch.ui.theme.SkySearchTheme

class MainActivity : ComponentActivity() {

    val helper = NotificationHelper()
    helper.createChannel(applicationContext)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SkySearchTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen()
                }
            }
        }
    }
}

@Composable
fun SkySearchApp() {
    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp
    val isTablet = screenWidthDp >= 600

    MaterialTheme {
        if (isTablet) {
            TabletMainScreen()
        } else {
            PhoneMainScreen()
        }
    }
}

@Composable
fun MainScreen() {
    var currentScreen by remember { mutableStateOf(Screen.FLIGHT_TRACKER) }

    when (currentScreen) {
        Screen.FLIGHT_TRACKER -> {
            SkySearchAppWithNav(
                onNavigateToStats = { currentScreen = Screen.STATISTICS }
            )
        }
        Screen.STATISTICS -> {
            val viewModel: FlightStatisticsViewModel = viewModel()
            FlightStatisticsScreen(
                viewModel = viewModel,
                onNavigateBack = { currentScreen = Screen.FLIGHT_TRACKER }
            )
        }
    }
}

@Composable
fun SkySearchAppWithNav(onNavigateToStats: () -> Unit) {
    val viewModel: FlightTrackingViewModel = viewModel()
    FlightTrackerRoute(
        viewModel = viewModel,
        onNavigateToStats = onNavigateToStats
    )
}

@Composable
fun FlightTrackerRoute(
    viewModel: FlightTrackingViewModel,
    onNavigateToStats: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val lastFetchTime by viewModel.lastFetchTime.collectAsState()
    val isTrackingStopped by viewModel.isTrackingStopped.collectAsState()

    FlightTrackerScreen(
        uiState = uiState,
        lastFetchTime = lastFetchTime,
        isTrackingStopped = isTrackingStopped,
        onTrackFlight = { flightNumber ->
            viewModel.trackFlight(flightNumber)
        },
        onStopTracking = {
            viewModel.stopTracking()
        },
        onNavigateToStats = onNavigateToStats,
        onResumeTracking = {
            viewModel.resumeTracking()
        }
    )
}

enum class Screen {
    FLIGHT_TRACKER,
    STATISTICS
}