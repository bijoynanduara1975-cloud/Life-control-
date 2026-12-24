package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.notifications.ReminderScheduler
import com.example.ui.navigation.LifeControlShell
import com.example.ui.theme.LifeControlTheme
import com.example.ui.viewmodel.ChatViewModel
import com.example.ui.viewmodel.LifeControlViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: LifeControlViewModel by viewModels()
    private val chatViewModel: ChatViewModel by viewModels()
    private val deepLinkTarget = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before UI, ViewModels, or AI calls.
        configureAppCheck(this, intent)

        handleDeepLink(intent)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val darkMode = state.preferences.isDarkMode

            LaunchedEffect(darkMode) {
                if (darkMode) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    )
                }
            }

            val notifLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { /* User preference is respected gracefully in ReminderScheduler */ }

            val requestNotifIfNeeded = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }

            LifeControlTheme(darkTheme = darkMode) {
                LifeControlShell(
                    viewModel = viewModel,
                    chatViewModel = chatViewModel,
                    deepLinkTarget = deepLinkTarget.value,
                    onConsumeDeepLink = { deepLinkTarget.value = null },
                    onRequestNotificationPermission = requestNotifIfNeeded
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasExtra(com.example.ai.APP_CHECK_DEBUG_TOKEN_EXTRA)) {
            configureAppCheck(this, intent)
        }
        handleDeepLink(intent)
    }

    private fun handleDeepLink(intent: Intent?) {
        val target = intent?.getStringExtra(ReminderScheduler.EXTRA_NAV_TARGET)
        if (!target.isNullOrBlank()) {
            deepLinkTarget.value = target
        }
    }
}
