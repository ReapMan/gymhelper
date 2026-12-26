package com.example.gymtracker

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import com.example.gymtracker.ui.GymViewModel
import com.example.gymtracker.ui.GymViewModelFactory
import com.example.gymtracker.ui.i18n.LocalAppStrings
import com.example.gymtracker.ui.i18n.getStringsForLanguage
import com.example.gymtracker.ui.screens.MainAppScreen
import com.example.gymtracker.ui.theme.GymTrackerTheme

class MainActivity : ComponentActivity() {

    private val viewModel: GymViewModel by viewModels {
        val app = application as GymApplication
        GymViewModelFactory(app.gymDao, app.applicationContext)
    }

    override fun onStart() {
        super.onStart()
        viewModel.setVisible(true)
    }

    override fun onStop() {
        viewModel.setVisible(false)
        super.onStop()
    }

    private fun receivePlan(source: android.content.Intent?) {
        if (source?.action != android.content.Intent.ACTION_SEND) return
        val text = source.getCharSequenceExtra(android.content.Intent.EXTRA_TEXT)?.toString()
        @Suppress("DEPRECATION")
        val stream = source.getParcelableExtra<android.net.Uri>(android.content.Intent.EXTRA_STREAM)
        when {
            stream != null && stream.scheme == "content" -> viewModel.readPlan(stream)
            !text.isNullOrBlank() -> viewModel.openImport(text.take(com.example.gymtracker.plan.PlanFormat.LIMIT + 1))
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        receivePlan(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) receivePlan(intent)
        setContent {
            val themeColor by viewModel.themeColor.collectAsState()
            val appLanguage by viewModel.appLanguage.collectAsState()
            val activeSession by viewModel.activeSession.collectAsState()

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { /* granted */ }

            // Запрашиваем разрешение на уведомления только при старте активной тренировки
            LaunchedEffect(activeSession?.id) {
                if (activeSession != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    if (ContextCompat.checkSelfPermission(
                            this@MainActivity,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }

            CompositionLocalProvider(
                LocalAppStrings provides getStringsForLanguage(appLanguage)
            ) {
                GymTrackerTheme(themeColor = themeColor) {
                    MainAppScreen(viewModel = viewModel)
                    com.example.gymtracker.ui.plans.PlanHost(viewModel)
                }
            }
        }
    }
}
