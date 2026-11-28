package com.snf.droidhid

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.snf.droidhid.data.SettingsRepository
import com.snf.droidhid.data.UserPreferences
import com.snf.droidhid.hid.HidWriter
import com.snf.droidhid.ui.screens.MainHidScreen
import com.snf.droidhid.ui.screens.OnboardingScreen
import com.snf.droidhid.ui.screens.SettingsScreen
import com.snf.droidhid.ui.theme.DroidHIDTheme
import com.snf.droidhid.util.AppStrings
import com.snf.droidhid.util.HapticHelper
import com.snf.droidhid.util.LocalStrings

class MainActivity : ComponentActivity() {

    private lateinit var settingsRepository: SettingsRepository

    private val usbStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "android.hardware.usb.action.USB_STATE") {
                val connected = intent.getBooleanExtra("connected", false)
                val configured = intent.getBooleanExtra("configured", false)
                if (!connected) {
                    HidWriter.instance.onUsbDisconnected()
                } else if (configured) {
                    HidWriter.instance.onUsbConnected()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        HapticHelper.init(this)

        settingsRepository = SettingsRepository(this)

        try {
            val filter = IntentFilter("android.hardware.usb.action.USB_STATE")
            val stickyIntent = registerReceiver(usbStateReceiver, filter)
            val isConnected = stickyIntent?.getBooleanExtra("connected", false) ?: false
            val isConfigured = stickyIntent?.getBooleanExtra("configured", false) ?: false
            if (isConnected && isConfigured) {
                HidWriter.instance.onUsbConnected()
            } else {
                HidWriter.instance.onUsbDisconnected()
            }
        } catch (_: Exception) {}

        setContent {
            val userPreferences by settingsRepository.preferencesFlow.collectAsState(
                initial = UserPreferences()
            )

            LaunchedEffect(userPreferences.keepScreenOn) {
                if (userPreferences.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            LaunchedEffect(userPreferences.keyboardDevice, userPreferences.mouseDevice) {
                HidWriter.instance.init(
                    userPreferences.keyboardDevice,
                    userPreferences.mouseDevice
                )
            }

            var isSettingsOpen by remember { mutableStateOf(false) }

            val appStrings = remember(userPreferences.appLanguage) {
                AppStrings.get(userPreferences.appLanguage)
            }

            DroidHIDTheme(
                themeMode = userPreferences.themeMode,
                dynamicColor = userPreferences.useDynamicMonet,
                customColorHex = userPreferences.customPrimaryColorHex
            ) {
                CompositionLocalProvider(LocalStrings provides appStrings) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        when {
                            !userPreferences.isOnboardingCompleted -> {
                                OnboardingScreen(
                                    prefs = userPreferences,
                                    repository = settingsRepository,
                                    onCompleted = {
                                        lifecycleScope.launch {
                                            settingsRepository.setOnboardingCompleted(true)
                                        }
                                    }
                                )
                            }
                            isSettingsOpen -> {
                                SettingsScreen(
                                    prefs = userPreferences,
                                    repository = settingsRepository,
                                    onBack = { isSettingsOpen = false }
                                )
                            }
                            else -> {
                                MainHidScreen(
                                    prefs = userPreferences,
                                    repository = settingsRepository,
                                    onOpenSettings = { isSettingsOpen = true }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        try {
            val stickyIntent = registerReceiver(null, IntentFilter("android.hardware.usb.action.USB_STATE"))
            val isConnected = stickyIntent?.getBooleanExtra("connected", false) ?: false
            val isConfigured = stickyIntent?.getBooleanExtra("configured", false) ?: false
            if (isConnected && isConfigured) {
                HidWriter.instance.onUsbConnected()
            } else {
                HidWriter.instance.onUsbDisconnected()
            }
        } catch (_: Exception) {}
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(usbStateReceiver)
        } catch (_: Exception) {}
    }
}
