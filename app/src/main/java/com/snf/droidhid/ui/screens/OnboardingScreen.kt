package com.snf.droidhid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.snf.droidhid.data.SettingsRepository
import com.snf.droidhid.data.ThemeMode
import com.snf.droidhid.data.UserPreferences
import com.snf.droidhid.hid.HidGadgetManager
import com.snf.droidhid.hid.HidStatus
import com.snf.droidhid.ui.components.AppLanguagePickerDialog
import com.snf.droidhid.ui.components.LanguagePickerDialog
import com.snf.droidhid.util.LocalStrings
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun OnboardingScreen(
    prefs: UserPreferences,
    repository: SettingsRepository,
    onCompleted: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current

    var currentStep by remember { mutableIntStateOf(0) }
    var hidStatus by remember { mutableStateOf<HidStatus?>(null) }
    var isCheckingHardware by remember { mutableStateOf(false) }
    var showTerminalDialog by remember { mutableStateOf(false) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var showAppLanguagePicker by remember { mutableStateOf(false) }
    var terminalLogs by remember { mutableStateOf("") }

    val presetColors = listOf(
        "#197278",
        "#3F51B5",
        "#009688",
        "#E91E63",
        "#FF5722",
        "#673AB7",
        "#2196F3"
    )

    fun runHardwareCheck() {
        isCheckingHardware = true
        scope.launch {
            withContext(Dispatchers.IO) {
                try { Shell.getShell() } catch (_: Exception) {}
            }
            val status = withContext(Dispatchers.IO) {
                HidGadgetManager.checkStatus()
            }
            hidStatus = status
            isCheckingHardware = false
        }
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = strings.appName,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${strings.developer}: 0xSudoNotFound",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.clickable { showAppLanguagePicker = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(prefs.appLanguage.displayName, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                when (currentStep) {
                    0 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Usb,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = strings.rootRequiredTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = strings.rootRequiredDesc,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodyMedium
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { runHardwareCheck() },
                                    enabled = !isCheckingHardware
                                ) {
                                    if (isCheckingHardware) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(strings.btnPinging)
                                    } else {
                                        Icon(Icons.Default.Refresh, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(if (hidStatus == null) strings.hardwareDiagnostic else strings.btnRefresh)
                                    }
                                }

                                OutlinedButton(onClick = { showTerminalDialog = true }) {
                                    Icon(Icons.Default.Terminal, contentDescription = null)
                                }
                            }

                            hidStatus?.let { status ->
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (status.isRootGranted && (status.isKeyboardAvailable || status.kernelSupportsConfigFs))
                                            MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.errorContainer
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(if (status.isRootGranted) strings.rootStatusGranted else strings.rootStatusDenied)
                                        Text("${strings.nodeKeyboard}: ${if (status.isKeyboardAvailable) strings.nodeAvailable else strings.nodeMissing}")
                                        Text("${strings.nodeMouse}: ${if (status.isMouseAvailable) strings.nodeAvailable else strings.nodeMissing}")
                                        Text(status.message, style = MaterialTheme.typography.bodySmall)
                                    }
                                }

                                if (status.isRootGranted && (!status.isKeyboardAvailable || !status.isMouseAvailable)) {
                                    FilledTonalButton(
                                        onClick = {
                                            scope.launch {
                                                val (ok, logs) = withContext(Dispatchers.IO) {
                                                    HidGadgetManager.enableConfigFsHid()
                                                }
                                                terminalLogs = logs
                                                runHardwareCheck()
                                                showTerminalDialog = true
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Default.Build, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.btnTryConfigfs)
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = strings.onboardingAppearanceTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )

                            Text(strings.themeModeTitle, style = MaterialTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

                            Text(strings.customColorPalette, style = MaterialTheme.typography.bodyMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                presetColors.forEach { hex ->
                                    val col = try { Color(android.graphics.Color.parseColor(hex)) } catch (_: Exception) { Color.Gray }
                                    val isSel = prefs.customPrimaryColorHex == hex
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(col)
                                            .border(
                                                width = if (isSel) 3.dp else 1.dp,
                                                color = if (isSel) MaterialTheme.colorScheme.onSurface else Color.Transparent,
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

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                            Text(strings.keyboardLanguage, style = MaterialTheme.typography.titleMedium)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showLanguagePicker = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = prefs.keyboardLanguage.displayName,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = strings.tapToChangeLanguage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                    }
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (currentStep > 0) {
                    OutlinedButton(onClick = { currentStep-- }) {
                        Text(strings.btnBack)
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                Button(
                    onClick = {
                        if (currentStep < 1) {
                            currentStep++
                        } else {
                            scope.launch {
                                repository.setOnboardingCompleted(true)
                                onCompleted()
                            }
                        }
                    }
                ) {
                    Text(if (currentStep == 1) strings.btnStart else strings.btnNext)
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
    }
}
