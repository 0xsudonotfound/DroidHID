package com.snf.droidhid.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.ViewSidebar
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.snf.droidhid.data.SettingsRepository
import com.snf.droidhid.data.UserPreferences
import com.snf.droidhid.hid.HidWriter
import com.snf.droidhid.ui.components.KeyboardView
import com.snf.droidhid.ui.components.TouchpadView
import com.snf.droidhid.ui.components.UsbStatusDialog
import com.snf.droidhid.util.LocalStrings
import kotlinx.coroutines.launch

enum class UiMode {
    SPLIT,
    KEYBOARD,
    TOUCHPAD
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainHidScreen(
    prefs: UserPreferences,
    repository: SettingsRepository,
    onOpenSettings: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val scope = rememberCoroutineScope()
    val hidWriter = remember { HidWriter.instance }
    val strings = LocalStrings.current

    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isTablet = configuration.screenWidthDp >= 600

    var uiMode by remember { mutableStateOf(if (isLandscape || isTablet) UiMode.SPLIT else UiMode.KEYBOARD) }
    var showMiniTouchpadOverlay by remember { mutableStateOf(false) }
    var showTerminalDialog by remember { mutableStateOf(false) }
    var showUsbStatusDialog by remember { mutableStateOf(false) }

    var liveSplitRatio by remember(prefs.splitRatio) { mutableFloatStateOf(prefs.splitRatio) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "DroidHID",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Surface(
                            onClick = { showUsbStatusDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            color = if (hidWriter.isConnected)
                                Color(0xFF1B382B)
                            else
                                Color(0xFF381E1E),
                            border = BorderStroke(
                                1.dp,
                                if (hidWriter.isConnected) Color(0xFF2E7D32) else Color(0xFF8B2525)
                            ),
                            modifier = Modifier.padding(start = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (hidWriter.isConnected) Color(0xFF00E676) else Color(0xFFFF5252))
                                 )
                                Text(
                                    text = if (hidWriter.isConnected) strings.usbConnected else strings.usbDisconnected,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (hidWriter.isConnected) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
                                 )
                            }
                        }
                    }
                },
                actions = {
                    if (isLandscape) {
                        IconButton(onClick = { uiMode = UiMode.KEYBOARD }) {
                            Icon(
                                Icons.Default.KeyboardAlt,
                                contentDescription = strings.navKeyboard,
                                tint = if (uiMode == UiMode.KEYBOARD) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { uiMode = UiMode.TOUCHPAD }) {
                            Icon(
                                Icons.Default.Mouse,
                                contentDescription = strings.navTouchpad,
                                tint = if (uiMode == UiMode.TOUCHPAD) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { uiMode = UiMode.SPLIT }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ViewSidebar,
                                contentDescription = strings.navSplit,
                                tint = if (uiMode == UiMode.SPLIT) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { showTerminalDialog = true }) {
                            Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = strings.viewConsole)
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(Icons.Default.Settings, contentDescription = strings.navSettings)
                        }
                    } else {

                        if (uiMode == UiMode.KEYBOARD) {
                            IconButton(onClick = { showMiniTouchpadOverlay = !showMiniTouchpadOverlay }) {
                                Icon(
                                    Icons.Default.TouchApp,
                                    contentDescription = "Mini Touchpad",
                                    tint = if (showMiniTouchpadOverlay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (!isLandscape) {

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.95f),
                        tonalElevation = 6.dp,
                        shadowElevation = 8.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FloatingNavItem(
                                icon = Icons.Default.KeyboardAlt,
                                label = strings.navKeyboard,
                                isSelected = uiMode == UiMode.KEYBOARD,
                                onClick = { uiMode = UiMode.KEYBOARD }
                            )
                            FloatingNavItem(
                                icon = Icons.Default.Mouse,
                                label = strings.navTouchpad,
                                isSelected = uiMode == UiMode.TOUCHPAD,
                                onClick = { uiMode = UiMode.TOUCHPAD }
                            )
                            FloatingNavItem(
                                icon = Icons.AutoMirrored.Filled.ViewSidebar,
                                label = strings.navSplit,
                                isSelected = uiMode == UiMode.SPLIT,
                                onClick = { uiMode = UiMode.SPLIT }
                            )
                            FloatingNavItem(
                                icon = Icons.AutoMirrored.Filled.ReceiptLong,
                                label = strings.topConsole,
                                isSelected = false,
                                onClick = { showTerminalDialog = true }
                            )
                            FloatingNavItem(
                                icon = Icons.Default.Settings,
                                label = strings.navSettings,
                                isSelected = false,
                                onClick = onOpenSettings
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (uiMode) {
                UiMode.TOUCHPAD -> {
                    TouchpadView(
                        sensitivity = prefs.mouseSensitivity,
                        acceleration = prefs.pointerAcceleration,
                        invertedScroll = prefs.invertedScroll,
                        tapToClick = prefs.tapToClick,
                        hapticFeedback = prefs.hapticFeedback,
                        naturalLaptopMode = true
                    )
                }

                UiMode.KEYBOARD -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            KeyboardView(
                                language = prefs.keyboardLanguage,
                                hapticFeedback = prefs.hapticFeedback,
                                showExtendedRow = true
                            )
                        }

                        if (showMiniTouchpadOverlay && !isLandscape) {
                            Card(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(width = 160.dp, height = 200.dp),
                                shape = RoundedCornerShape(16.dp),
                                elevation = CardDefaults.cardElevation(8.dp)
                            ) {
                                TouchpadView(
                                    sensitivity = prefs.mouseSensitivity,
                                    acceleration = prefs.pointerAcceleration,
                                    invertedScroll = prefs.invertedScroll,
                                    tapToClick = prefs.tapToClick,
                                    hapticFeedback = prefs.hapticFeedback,
                                    naturalLaptopMode = true
                                )
                            }
                        }
                    }
                }

                UiMode.SPLIT -> {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val totalWidth = constraints.maxWidth.toFloat()
                        val totalHeight = constraints.maxHeight.toFloat()

                        if (isLandscape || isTablet) {

                            Row(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier.weight(liveSplitRatio).fillMaxHeight(),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    KeyboardView(
                                        language = prefs.keyboardLanguage,
                                        hapticFeedback = prefs.hapticFeedback,
                                        showExtendedRow = true
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .width(18.dp)
                                        .fillMaxHeight()
                                        .pointerInput(totalWidth) {
                                            detectDragGestures(
                                                onDragEnd = {
                                                    scope.launch { repository.setSplitRatio(liveSplitRatio) }
                                                }
                                            ) { change, dragAmount ->
                                                change.consume()
                                                val deltaRatio = dragAmount.x / totalWidth
                                                liveSplitRatio = (liveSplitRatio + deltaRatio).coerceIn(0.25f, 0.85f)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                                    )
                                }

                                Box(modifier = Modifier.weight(1f - liveSplitRatio).fillMaxHeight()) {
                                    TouchpadView(
                                        sensitivity = prefs.mouseSensitivity,
                                        acceleration = prefs.pointerAcceleration,
                                        invertedScroll = prefs.invertedScroll,
                                        tapToClick = prefs.tapToClick,
                                        hapticFeedback = prefs.hapticFeedback,
                                        naturalLaptopMode = true
                                    )
                                }
                            }
                        } else {

                            Column(modifier = Modifier.fillMaxSize()) {
                                Box(modifier = Modifier.weight(1f - liveSplitRatio).fillMaxWidth()) {
                                    TouchpadView(
                                        sensitivity = prefs.mouseSensitivity,
                                        acceleration = prefs.pointerAcceleration,
                                        invertedScroll = prefs.invertedScroll,
                                        tapToClick = prefs.tapToClick,
                                        hapticFeedback = prefs.hapticFeedback,
                                        naturalLaptopMode = true
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(18.dp)
                                        .pointerInput(totalHeight) {
                                            detectDragGestures(
                                                onDragEnd = {
                                                    scope.launch { repository.setSplitRatio(liveSplitRatio) }
                                                }
                                            ) { change, dragAmount ->
                                                change.consume()
                                                val deltaRatio = -dragAmount.y / totalHeight
                                                liveSplitRatio = (liveSplitRatio + deltaRatio).coerceIn(0.25f, 0.80f)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(48.dp)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                                    )
                                }

                                Box(modifier = Modifier.weight(liveSplitRatio).fillMaxWidth()) {
                                    KeyboardView(
                                        language = prefs.keyboardLanguage,
                                        hapticFeedback = prefs.hapticFeedback,
                                        showExtendedRow = true
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showTerminalDialog) {
                TerminalConsoleDialog(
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
}

@Composable
private fun FloatingNavItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        modifier = Modifier.padding(2.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
