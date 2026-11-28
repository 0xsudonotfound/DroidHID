package com.snf.droidhid.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snf.droidhid.hid.*

@Composable
fun KeyboardView(
    modifier: Modifier = Modifier,
    language: KeyboardLanguage = KeyboardLanguage.TURKISH_Q,
    hapticFeedback: Boolean = true,
    showExtendedRow: Boolean = true
) {
    val view = LocalView.current
    val hidWriter = remember { HidWriter.instance }

    var isShiftActive by remember { mutableStateOf(false) }
    var isCapsLock by remember { mutableStateOf(false) }
    var isCtrlActive by remember { mutableStateOf(false) }
    var isAltActive by remember { mutableStateOf(false) }
    var isAltGrActive by remember { mutableStateOf(false) }
    var isFnActive by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        hidWriter.setOnCapsLockListener { activeFromPc ->
            isCapsLock = activeFromPc
        }
        onDispose {
            hidWriter.setOnCapsLockListener {}
        }
    }

    fun performHaptic() {
        if (hapticFeedback) {
            com.snf.droidhid.util.HapticHelper.vibrateKey()
            try {
                view.performHapticFeedback(
                    HapticFeedbackConstants.KEYBOARD_TAP,
                    HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING or HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
                )
            } catch (_: Exception) {}
        }
    }

    fun computeCurrentModifier(): Byte {
        var mod: Byte = HidConstants.MOD_NONE
        if (isShiftActive || isCapsLock) mod = (mod.toInt() or HidConstants.MOD_LEFT_SHIFT.toInt()).toByte()
        if (isCtrlActive) mod = (mod.toInt() or HidConstants.MOD_LEFT_CTRL.toInt()).toByte()
        if (isAltActive) mod = (mod.toInt() or HidConstants.MOD_LEFT_ALT.toInt()).toByte()
        if (isAltGrActive) mod = (mod.toInt() or HidConstants.MOD_RIGHT_ALT.toInt()).toByte()
        return mod
    }

    fun handleKeyDown(action: KeyAction) {
        performHaptic()
        when (action.label) {
            "Shift" -> isShiftActive = !isShiftActive
            "Caps" -> {
                hidWriter.sendKeyboardReport(HidConstants.MOD_NONE, HidConstants.KEY_CAPSLOCK)
                isCapsLock = !isCapsLock
            }
            "Ctrl" -> isCtrlActive = !isCtrlActive
            "Alt" -> isAltActive = !isAltActive
            "AltGr" -> isAltGrActive = !isAltGrActive
            "Win" -> {
                hidWriter.sendSingleModifierTap(HidConstants.MOD_LEFT_GUI)
            }
            "Fn" -> isFnActive = !isFnActive
            else -> {
                if (isFnActive && action.consumerUsage != null) {
                    hidWriter.sendConsumerKey(action.consumerUsage)
                } else {
                    val mod = computeCurrentModifier()

                    hidWriter.sendKeyDown(mod, action.keycode)
                }
            }
        }
    }

    fun handleKeyUp(action: KeyAction) {
        when (action.label) {
            "Shift", "Caps", "Ctrl", "Alt", "AltGr", "Win", "Fn" -> {

            }
            else -> {
                if (isFnActive && action.consumerUsage != null) {
                    hidWriter.sendConsumerKeyUp()
                } else {

                    hidWriter.sendKeyUp()
                }
                if (isShiftActive) isShiftActive = false
                if (isAltGrActive) isAltGrActive = false
            }
        }
    }

    val (row1, row2, row3) = remember(language) { Keymaps.getRows(language) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(2.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {

        if (showExtendedRow || isFnActive) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Keymaps.functionKeys.forEach { action ->
                    HoldableKeyButton(
                        action = action,
                        isShiftActive = false,
                        isAltGrActive = false,
                        isFnActive = isFnActive,
                        isActive = false,
                        onDown = { handleKeyDown(action) },
                        onUp = { handleKeyUp(action) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Keymaps.numberRow.forEach { action ->
                HoldableKeyButton(
                    action = action,
                    isShiftActive = isShiftActive || isCapsLock,
                    isAltGrActive = isAltGrActive,
                    isActive = false,
                    onDown = { handleKeyDown(action) },
                    onUp = { handleKeyUp(action) },
                    modifier = Modifier.weight(action.weight)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            row1.forEach { action ->
                HoldableKeyButton(
                    action = action,
                    isShiftActive = isShiftActive || isCapsLock,
                    isAltGrActive = isAltGrActive,
                    isActive = false,
                    onDown = { handleKeyDown(action) },
                    onUp = { handleKeyUp(action) },
                    modifier = Modifier.weight(action.weight)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            row2.forEach { action ->
                val active = (action.label == "Caps" && isCapsLock)
                HoldableKeyButton(
                    action = action,
                    isShiftActive = isShiftActive || isCapsLock,
                    isAltGrActive = isAltGrActive,
                    isActive = active,
                    onDown = { handleKeyDown(action) },
                    onUp = { handleKeyUp(action) },
                    modifier = Modifier.weight(action.weight)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            row3.forEach { action ->
                val active = (action.label == "Shift" && isShiftActive)
                HoldableKeyButton(
                    action = action,
                    isShiftActive = isShiftActive || isCapsLock,
                    isAltGrActive = isAltGrActive,
                    isActive = active,
                    onDown = { handleKeyDown(action) },
                    onUp = { handleKeyUp(action) },
                    modifier = Modifier.weight(action.weight)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Keymaps.bottomRow.forEach { action ->
                val active = when (action.label) {
                    "Ctrl" -> isCtrlActive
                    "Alt" -> isAltActive
                    "AltGr" -> isAltGrActive
                    "Fn" -> isFnActive
                    else -> false
                }
                HoldableKeyButton(
                    action = action,
                    isShiftActive = false,
                    isAltGrActive = false,
                    isActive = active,
                    onDown = { handleKeyDown(action) },
                    onUp = { handleKeyUp(action) },
                    modifier = Modifier.weight(action.weight)
                )
            }
        }
    }
}

@Composable
fun HoldableKeyButton(
    action: KeyAction,
    isShiftActive: Boolean,
    isAltGrActive: Boolean,
    isFnActive: Boolean = false,
    isActive: Boolean,
    onDown: () -> Unit,
    onUp: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isPressed by remember { mutableStateOf(false) }

    val displayLabel = when {
        isFnActive && action.fnLabel != null -> action.fnLabel
        isAltGrActive && action.altGrLabel != null -> action.altGrLabel
        isShiftActive && action.subLabel != null -> action.subLabel
        else -> action.label
    }

    val containerColor = when {
        isPressed || isActive -> MaterialTheme.colorScheme.primary
        action.label == "Enter" -> MaterialTheme.colorScheme.primaryContainer
        action.isSpecial -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = when {
        isPressed || isActive -> MaterialTheme.colorScheme.onPrimary
        action.label == "Enter" -> MaterialTheme.colorScheme.onPrimaryContainer
        action.isSpecial -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier
            .fillMaxHeight()
            .pointerInput(action, isFnActive) {
                awaitEachGesture {
                    awaitFirstDown()
                    isPressed = true
                    onDown()
                    waitForUpOrCancellation()
                    isPressed = false
                    onUp()
                }
            },
        shape = RoundedCornerShape(5.dp),
        color = containerColor,
        shadowElevation = if (isPressed) 0.dp else 1.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (isFnActive && action.fnIcon != null) {
                Icon(
                    imageVector = action.fnIcon,
                    contentDescription = action.fnLabel ?: action.label,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Text(
                    text = displayLabel,
                    fontSize = if (displayLabel.length > 3) 10.sp else if (displayLabel.length > 1) 12.sp else 15.sp,
                    fontWeight = if (action.isSpecial || action.label == "Enter") FontWeight.Bold else FontWeight.Medium,
                    color = contentColor
                )
            }
        }
    }
}
