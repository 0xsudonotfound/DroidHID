package com.snf.droidhid.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snf.droidhid.hid.HidConstants
import com.snf.droidhid.hid.HidWriter
import com.snf.droidhid.util.LocalStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot

@Composable
fun TouchpadView(
    modifier: Modifier = Modifier,
    sensitivity: Float = 1.8f,
    acceleration: Boolean = false,
    invertedScroll: Boolean = false,
    tapToClick: Boolean = true,
    hapticFeedback: Boolean = true,
    naturalLaptopMode: Boolean = true
) {
    val strings = LocalStrings.current
    val view = LocalView.current
    val hidWriter = remember { HidWriter.instance }
    val scope = rememberCoroutineScope()

    var gestureFeedbackText by remember { mutableStateOf<String?>(null) }
    var showButtonsBar by remember { mutableStateOf(!naturalLaptopMode) }
    var isLeftButtonHeld by remember { mutableStateOf(false) }

    fun performHaptic(isHeavy: Boolean = false) {
        if (hapticFeedback) {
            if (isHeavy) {
                com.snf.droidhid.util.HapticHelper.vibrateClick()
            } else {
                com.snf.droidhid.util.HapticHelper.vibrateGesture()
            }
            try {
                view.performHapticFeedback(
                    HapticFeedbackConstants.KEYBOARD_TAP,
                    HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING or HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
                )
            } catch (_: Exception) {}
        }
    }

    fun showFeedback(text: String) {
        gestureFeedbackText = text
        scope.launch {
            delay(1200)
            if (gestureFeedbackText == text) {
                gestureFeedbackText = null
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(4.dp)
    ) {

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f))
                .pointerInput(sensitivity, acceleration, invertedScroll, tapToClick, hapticFeedback, isLeftButtonHeld) {
                    awaitPointerEventScope {
                        var lastTapTime = 0L
                        var lastTapPos = Offset.Zero

                        while (true) {
                            val downEvent = awaitPointerEvent()
                            val initialPressed = downEvent.changes.filter { it.pressed }
                            if (initialPressed.isEmpty()) continue

                            var maxPointers = initialPressed.size
                            val startTime = initialPressed.first().uptimeMillis
                            val startPos = initialPressed.first().position
                            val isEdgeZone = (initialPressed.size == 1 && startPos.x >= size.width * 0.88f)

                            var totalMoved = 0f
                            var scrollAccumulatorY = 0f
                            var threeFingerDeltaX = 0f
                            var threeFingerDeltaY = 0f
                            var gestureTriggered = false

                            while (true) {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.size > maxPointers) {
                                    maxPointers = pressed.size
                                }

                                if (pressed.isEmpty()) {

                                    val endTime = event.changes.firstOrNull()?.uptimeMillis ?: System.currentTimeMillis()
                                    val duration = endTime - startTime

                                    if (!gestureTriggered) {
                                        when (maxPointers) {
                                            1 -> {
                                                if (!isEdgeZone && totalMoved < 30f && duration < 320) {

                                                    if (endTime - lastTapTime < 320 && (startPos - lastTapPos).getDistance() < 50f) {
                                                        performHaptic(isHeavy = true)
                                                        hidWriter.clickMouseButton(HidConstants.MOUSE_BTN_LEFT)
                                                        hidWriter.clickMouseButton(HidConstants.MOUSE_BTN_LEFT)
                                                        showFeedback(strings.gestureDoubleClick)
                                                        lastTapTime = 0L
                                                    } else {
                                                        if (tapToClick) {
                                                            performHaptic(isHeavy = true)
                                                            hidWriter.clickMouseButton(HidConstants.MOUSE_BTN_LEFT)
                                                            showFeedback(strings.gestureLeftClick)
                                                        }
                                                        lastTapTime = endTime
                                                        lastTapPos = startPos
                                                    }
                                                }
                                            }
                                            2 -> {
                                                if (totalMoved < 35f && duration < 350) {
                                                    performHaptic(isHeavy = true)
                                                    hidWriter.clickMouseButton(HidConstants.MOUSE_BTN_RIGHT)
                                                    showFeedback(strings.gestureRightClick)
                                                }
                                            }
                                            3 -> {
                                                if (totalMoved < 40f && duration < 400) {
                                                    performHaptic(isHeavy = true)
                                                    hidWriter.clickMouseButton(HidConstants.MOUSE_BTN_MIDDLE)
                                                    showFeedback(strings.gestureMiddleClick)
                                                }
                                            }
                                        }
                                    }
                                    break
                                }

                                when (pressed.size) {
                                    1 -> {
                                        val change = pressed[0]
                                        val delta = change.positionChange()
                                        val dist = delta.getDistance()
                                        totalMoved += dist

                                        if (isEdgeZone) {
                                            change.consume()
                                            scrollAccumulatorY += delta.y
                                            val stepPx = 18f
                                            if (abs(scrollAccumulatorY) >= stepPx) {
                                                val steps = (scrollAccumulatorY / stepPx).toInt()
                                                scrollAccumulatorY -= steps * stepPx
                                                val dir = if (invertedScroll) 1 else -1
                                                hidWriter.sendMouseWheel(steps * dir)
                                                gestureTriggered = true
                                                showFeedback(if (steps * dir > 0) "Kenar Kaydırma (Yukarı)" else "Kenar Kaydırma (Aşağı)")
                                            }
                                        } else if (maxPointers == 1) {
                                            change.consume()
                                            val factor = if (acceleration) {
                                                sensitivity * (1f + (dist / 25f).coerceAtMost(2.5f))
                                            } else {
                                                sensitivity
                                            }
                                            val btn = if (isLeftButtonHeld) HidConstants.MOUSE_BTN_LEFT else HidConstants.MOUSE_BTN_NONE
                                            hidWriter.sendMouseMove(delta.x * factor, delta.y * factor, buttons = btn)
                                        }
                                    }

                                    2 -> {

                                        val c1 = pressed[0]
                                        val c2 = pressed[1]
                                        val d1 = c1.positionChange()
                                        val d2 = c2.positionChange()
                                        c1.consume()
                                        c2.consume()

                                        val avgY = (d1.y + d2.y) / 2f
                                        val avgX = (d1.x + d2.x) / 2f
                                        totalMoved += hypot(avgX.toDouble(), avgY.toDouble()).toFloat()

                                        scrollAccumulatorY += avgY
                                        val stepPx = 16f
                                        if (abs(scrollAccumulatorY) >= stepPx) {
                                            val steps = (scrollAccumulatorY / stepPx).toInt()
                                            scrollAccumulatorY -= steps * stepPx
                                            val dir = if (invertedScroll) 1 else -1
                                            hidWriter.sendMouseWheel(steps * dir)
                                            gestureTriggered = true
                                            showFeedback(if (steps * dir > 0) "Kaydırma (Yukarı)" else "Kaydırma (Aşağı)")
                                        }
                                    }

                                    3 -> {

                                        val c1 = pressed[0]
                                        val c2 = pressed[1]
                                        val c3 = pressed[2]
                                        val d1 = c1.positionChange()
                                        val d2 = c2.positionChange()
                                        val d3 = c3.positionChange()
                                        c1.consume()
                                        c2.consume()
                                        c3.consume()

                                        val avgX = (d1.x + d2.x + d3.x) / 3f
                                        val avgY = (d1.y + d2.y + d3.y) / 3f
                                        totalMoved += hypot(avgX.toDouble(), avgY.toDouble()).toFloat()

                                        threeFingerDeltaX += avgX
                                        threeFingerDeltaY += avgY

                                        val swipeThreshold = 65f
                                        if (!gestureTriggered) {
                                            if (abs(threeFingerDeltaY) > swipeThreshold && abs(threeFingerDeltaY) > abs(threeFingerDeltaX) * 1.2f) {
                                                gestureTriggered = true
                                                performHaptic()
                                                if (threeFingerDeltaY < 0) {
                                                    hidWriter.sendKeyCombo(HidConstants.MOD_LEFT_GUI, HidConstants.KEY_TAB)
                                                    showFeedback(strings.gestureTaskView)
                                                } else {
                                                    hidWriter.sendKeyCombo(HidConstants.MOD_LEFT_GUI, HidConstants.KEY_D)
                                                    showFeedback(strings.gestureDesktop)
                                                }
                                            } else if (abs(threeFingerDeltaX) > swipeThreshold && abs(threeFingerDeltaX) > abs(threeFingerDeltaY) * 1.2f) {
                                                gestureTriggered = true
                                                performHaptic()
                                                if (threeFingerDeltaX > 0) {
                                                    hidWriter.sendKeyCombo(HidConstants.MOD_LEFT_ALT, HidConstants.KEY_TAB)
                                                    showFeedback(strings.gestureSwitchApp)
                                                } else {
                                                    val mod = (HidConstants.MOD_LEFT_ALT.toInt() or HidConstants.MOD_LEFT_SHIFT.toInt()).toByte()
                                                    hidWriter.sendKeyCombo(mod, HidConstants.KEY_TAB)
                                                    showFeedback(strings.gestureSwitchApp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {

            Icon(
                imageVector = Icons.Default.Mouse,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.14f),
                modifier = Modifier.size(64.dp)
            )

            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.12f)
                    .align(Alignment.CenterEnd)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.04f))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.UnfoldMore,
                        contentDescription = "Kenar Kaydırma",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (gestureFeedbackText != null) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                ) {
                    Text(
                        text = gestureFeedbackText ?: "",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            IconButton(
                onClick = { showButtonsBar = !showButtonsBar },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .size(32.dp)
            ) {
                Icon(
                    imageVector = if (showButtonsBar) Icons.Default.ExpandMore else Icons.Default.MoreHoriz,
                    contentDescription = "Fare Tuşları",
                    tint = if (showButtonsBar) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = showButtonsBar,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {

                    Button(
                        onClick = {
                            performHaptic()
                            if (isLeftButtonHeld) {
                                isLeftButtonHeld = false
                                hidWriter.sendMouseUp()
                                 showFeedback(strings.btnDragUnlock)
                            } else {
                                hidWriter.clickMouseButton(HidConstants.MOUSE_BTN_LEFT)
                                showFeedback(strings.gestureLeftClick)
                            }
                        },
                        modifier = Modifier.weight(1.5f).fillMaxHeight(),
                        shape = RoundedCornerShape(10.dp),
                        colors = if (isLeftButtonHeld)
                            ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                        else ButtonDefaults.buttonColors()
                    ) {
                        Text(if (isLeftButtonHeld) strings.btnDragUnlock else strings.btnLeft)
                    }

                    FilledTonalButton(
                        onClick = {
                            performHaptic()
                            isLeftButtonHeld = !isLeftButtonHeld
                            if (isLeftButtonHeld) {
                                hidWriter.sendMouseDown(HidConstants.MOUSE_BTN_LEFT)
                                showFeedback(strings.btnDragLock)
                            } else {
                                hidWriter.sendMouseUp()
                                showFeedback(strings.btnDragUnlock)
                            }
                        },
                        modifier = Modifier.weight(0.9f).fillMaxHeight(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isLeftButtonHeld) Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = strings.btnDragLock,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    FilledTonalButton(
                        onClick = {
                            performHaptic()
                            hidWriter.clickMouseButton(HidConstants.MOUSE_BTN_MIDDLE)
                            showFeedback(strings.gestureMiddleClick)
                        },
                        modifier = Modifier.weight(1.0f).fillMaxHeight(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(strings.btnMiddle)
                    }

                    Button(
                        onClick = {
                            performHaptic()
                            hidWriter.clickMouseButton(HidConstants.MOUSE_BTN_RIGHT)
                            showFeedback(strings.gestureRightClick)
                        },
                        modifier = Modifier.weight(1.5f).fillMaxHeight(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(strings.btnRight)
                    }
                }
            }
        }
    }
}
