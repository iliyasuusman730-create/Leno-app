package com.example

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.AppSecurityLockOverlay
import com.example.ui.navigation.LenoNavGraph
import com.example.ui.theme.LenoTheme
import com.example.util.ThemeMode
import com.example.viewmodel.LenoViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: LenoViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val themeMode by viewModel.themeMode.collectAsState()
            val isDarkSystem = isSystemInDarkTheme()
            val isDark = when (themeMode) {
                ThemeMode.SYSTEM -> isDarkSystem
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }
            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { _ ->
                // Notification permission handled
            }

            LaunchedEffect(Unit) {
                kotlinx.coroutines.yield()
                try {
                    viewModel.attachActivityAndRestoreCloudSync(this@MainActivity)
                } catch (_: Exception) {}

                val partnerId = intent?.getStringExtra("chat_partner_id")
                if (!partnerId.isNullOrEmpty()) {
                    viewModel.requestOpenChatFromNotification(partnerId)
                    intent.removeExtra("chat_partner_id")
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    if (ContextCompat.checkSelfPermission(
                            this@MainActivity,
                            android.Manifest.permission.POST_NOTIFICATIONS
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        kotlinx.coroutines.delay(1800)
                        notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }

            LenoTheme(darkTheme = isDark) {
                val navController = rememberNavController()

                LenoNavGraph(
                    navController = navController,
                    viewModel = viewModel
                )

                AppSecurityLockLayer(viewModel = viewModel)
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun AppSecurityLockLayer(viewModel: LenoViewModel) {
        val currentUser by viewModel.currentUser.collectAsState()
        val isAppLocked by viewModel.isAppLocked.collectAsState()
        val lockedUser = currentUser
        if (lockedUser != null && isAppLocked) {
            AppSecurityLockOverlay(
                user = lockedUser,
                onVerifyPin = { pin -> viewModel.unlockAppWithPin(pin) },
                onForgotPinLogout = { viewModel.logout() }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val partnerId = intent?.getStringExtra("chat_partner_id")
        if (!partnerId.isNullOrEmpty()) {
            try {
                viewModel.requestOpenChatFromNotification(partnerId)
                intent.removeExtra("chat_partner_id")
            } catch (_: Exception) {}
        }
    }

    override fun onResume() {
        super.onResume()
        window?.decorView?.post {
            if (!isFinishing && !isDestroyed) {
                try {
                    viewModel.setUserPresence(true)
                    viewModel.attachActivityAndRestoreCloudSync(this@MainActivity)
                } catch (_: Exception) {}
            }
        }
    }

    override fun onPause() {
        super.onPause()
        try {
            viewModel.setUserPresence(false)
        } catch (_: Exception) {}
    }
}
