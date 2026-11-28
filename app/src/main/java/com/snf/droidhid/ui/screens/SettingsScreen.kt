package com.snf.droidhid.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.snf.droidhid.data.SettingsRepository
import com.snf.droidhid.data.ThemeMode
import com.snf.droidhid.data.UserPreferences
import com.snf.droidhid.hid.HidGadgetManager
import com.snf.droidhid.ui.components.AppLanguagePickerDialog
import com.snf.droidhid.ui.components.LanguagePickerDialog
import com.snf.droidhid.ui.components.UsbStatusDialog
import com.snf.droidhid.util.LocalStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    repository: SettingsRepository,
    onBack: () -> Unit
) {
    BackHandler {
        onBack()
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val strings = LocalStrings.current

    var showAppLanguagePicker by remember { mutableStateOf(false) }
    var showTerminalDialog by remember { mutableStateOf(false) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var showUsbStatusDialog by remember { mutableStateOf(false) }
    var terminalLogs by remember { mutableStateOf("") }
    var isStartingGadget by remember { mutableStateOf(false) }

    val presetColors = listOf(
        "#197278",
        "#3F51B5",
        "#009688",
        "#4CAF50",
        "#FF9800",
        "#E91E63",
        "#9C27B0",
        "#607D8B"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.settingsTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.btnBack)
                    }
                },
                actions = {
                    IconButton(onClick = { showTerminalDialog = true }) {
                        Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = strings.viewConsole)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            Text(strings.secLanguage, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Card {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.appLanguageTitle, style = MaterialTheme.typography.bodyLarge)

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAppLanguagePicker = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = prefs.appLanguage.displayName,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                    }
                }
            }

            Text(strings.secTheme, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Card {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(strings.themeModeTitle, style = MaterialTheme.typography.bodyLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = prefs.themeMode == ThemeMode.SYSTEM,
                            onClick = { scope.launch { repository.setThemeMode(ThemeMode.SYSTEM) } },
                            label = { Text(strings.themeSystem) }
                        )
                        FilterChip(
                            selected = prefs.themeMode == ThemeMode.LIGHT,
                            onClick = { scope.launch { repository.setThemeMode(ThemeMode.LIGHT) } },
                            label = { Text(strings.themeLight) }
                        )
                        FilterChip(
                            selected = prefs.themeMode == ThemeMode.DARK,
                            onClick = { scope.launch { repository.setThemeMode(ThemeMode.DARK) } },
                            label = { Text(strings.themeDark) }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.dynamicMonet, style = MaterialTheme.typography.bodyLarge)
                        }
                        Switch(
                            checked = prefs.useDynamicMonet && prefs.customPrimaryColorHex == null,
                            onCheckedChange = {
                                scope.launch {
                                    if (it) repository.setCustomColor(null)
                                    repository.setDynamicMonet(it)
                                }
                            }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    Text(strings.customColorPalette, style = MaterialTheme.typography.bodyLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        presetColors.forEach { hex ->
                            val color = try {
                                Color(android.graphics.Color.parseColor(hex))
                            } catch (_: Exception) { Color.Gray }
                            val isSelected = prefs.customPrimaryColorHex == hex

                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        scope.launch {
                                            repository.setCustomColor(hex)
                                        }
                                    }
                            )
                        }
                    }
                }
            }

            Text(strings.secTouchpad, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Card {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("${strings.sensitivity}: ${String.format("%.1f", prefs.mouseSensitivity)}x")
                    Slider(
                        value = prefs.mouseSensitivity,
                        onValueChange = { scope.launch { repository.setMouseSensitivity(it) } },
                        valueRange = 0.5f..4.0f,
                        steps = 7
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.invertedScroll, style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = prefs.invertedScroll,
                            onCheckedChange = { scope.launch { repository.setInvertedScroll(it) } }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.tapToClick, style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = prefs.tapToClick,
                            onCheckedChange = { scope.launch { repository.setTapToClick(it) } }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.hapticFeedback, style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = prefs.hapticFeedback,
                            onCheckedChange = { scope.launch { repository.setHapticFeedback(it) } }
                        )
                    }
                }
            }

            Text(strings.secKeyboard, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Card {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.keyboardLanguage, style = MaterialTheme.typography.bodyLarge)

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showLanguagePicker = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = prefs.keyboardLanguage.displayName,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.keepScreenOn, style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = prefs.keepScreenOn,
                            onCheckedChange = { scope.launch { repository.setKeepScreenOn(it) } }
                        )
                    }
                }
            }

            Text(strings.secHardware, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Card {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            isStartingGadget = true
                            scope.launch {
                                val (ok, logs) = withContext(Dispatchers.IO) {
                                    HidGadgetManager.enableConfigFsHid()
                                }
                                terminalLogs = logs
                                isStartingGadget = false
                                showTerminalDialog = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isStartingGadget
                    ) {
                        if (isStartingGadget) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.btnStartingConfigfs)
                        } else {
                            Icon(Icons.Default.Build, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.btnStartConfigfs)
                        }
                    }

                    OutlinedButton(
                        onClick = { showUsbStatusDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Usb, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.hardwareDiagnostic)
                    }
                }
            }

            Text(strings.secAbout, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Card {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("DroidHID v1.0", style = MaterialTheme.typography.titleLarge)
                    Text("${strings.appName} - ${strings.dialogSubtitle}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/0xsudonotfound/DroidHID"))
                                context.startActivity(intent)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
                        ) {
                            Icon(Icons.Default.Code, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.github)
                        }

                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://atakankarakus.com.tr"))
                                context.startActivity(intent)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
                        ) {
                            Icon(Icons.Default.Language, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.website)
                        }
                    }
                }
            }
        }

        if (showAppLanguagePicker) {
            AppLanguagePickerDialog(
                currentLanguage = prefs.appLanguage,
                onLanguageSelected = { lang ->
                    scope.launch { repository.setAppLanguage(lang) }
                },
                onDismiss = { showAppLanguagePicker = false }
            )
        }

        if (showLanguagePicker) {
            LanguagePickerDialog(
                currentLanguage = prefs.keyboardLanguage,
                onLanguageSelected = { lang ->
                    scope.launch { repository.setKeyboardLanguage(lang) }
                },
                onDismiss = { showLanguagePicker = false }
            )
        }

        if (showTerminalDialog) {
            TerminalConsoleDialog(
                initialLogs = terminalLogs,
                onDismiss = { showTerminalDialog = false }
            )
        }

        if (showUsbStatusDialog) {
            UsbStatusDialog(
                onDismiss = { showUsbStatusDialog = false }
            )
        }
    }
}
