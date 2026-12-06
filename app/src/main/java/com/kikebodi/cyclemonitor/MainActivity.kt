package com.kikebodi.cyclemonitor

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kikebodi.cyclemonitor.presentation.dashboard.DashboardScreen
import com.kikebodi.cyclemonitor.presentation.dashboard.DashboardViewModel
import com.kikebodi.cyclemonitor.presentation.patient.PatientScreen
import com.kikebodi.cyclemonitor.presentation.patient.PatientViewModel
import com.kikebodi.cyclemonitor.presentation.theme.CycleMonitorTheme

class MainActivity : ComponentActivity() {

    private val container get() = (application as CycleMonitorApplication).container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Patient data: keep it out of screenshots, screen recordings and the recent-apps preview.
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        setContent {
            CycleMonitorTheme {
                CycleMonitorApp()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // The date may have changed while the app was in the background.
        container.todayProvider.refresh()
    }
}

/** Two screens only: the patient list, and one patient. */
@Composable
private fun CycleMonitorApp() {
    var openPatientId by rememberSaveable { mutableStateOf<Long?>(null) }
    val dashboardViewModel: DashboardViewModel = viewModel(factory = DashboardViewModel.Factory)

    BackHandler(enabled = openPatientId != null) { openPatientId = null }

    AnimatedContent(
        targetState = openPatientId,
        transitionSpec = {
            val forward = targetState != null
            val enter = slideInHorizontally(tween(320)) { width -> if (forward) width / 5 else -width / 5 } +
                fadeIn(tween(260))
            val exit = slideOutHorizontally(tween(320)) { width -> if (forward) -width / 5 else width / 5 } +
                fadeOut(tween(200))
            enter togetherWith exit
        },
        label = "screen",
    ) { patientId ->
        if (patientId == null) {
            DashboardScreen(
                viewModel = dashboardViewModel,
                onOpenPatient = { openPatientId = it },
            )
        } else {
            val patientViewModel: PatientViewModel = viewModel(
                key = "patient-$patientId",
                factory = PatientViewModel.factory(patientId),
            )
            PatientScreen(
                viewModel = patientViewModel,
                onBack = { openPatientId = null },
            )
        }
    }
}
