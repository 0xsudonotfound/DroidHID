package com.snf.droidhid.hid

import android.util.Log
import com.topjohnwu.superuser.Shell
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors
import kotlin.math.roundToInt

class HidWriter {

    private val executor = Executors.newSingleThreadExecutor()

    private var keyboardDevice = HidConstants.DEFAULT_KEYBOARD_DEVICE
    private var mouseDevice = HidConstants.DEFAULT_MOUSE_DEVICE
    private var consumerDevice = HidConstants.DEFAULT_CONSUMER_DEVICE

    var isConnected by mutableStateOf(false)
        private set
    var isKeyboardOpen by mutableStateOf(false)
        private set
    var isMouseOpen by mutableStateOf(false)
        private set
    var isConsumerOpen by mutableStateOf(false)
        private set

    @Volatile
    var isUsbPhysicallyConnected: Boolean = false
        private set

    var isCapsLockOnFromPc = false
        private set

    private var onCapsLockListener: ((Boolean) -> Unit)? = null

    fun setOnCapsLockListener(listener: (Boolean) -> Unit) {
        this.onCapsLockListener = listener
    }

    fun init(kbDevice: String = HidConstants.DEFAULT_KEYBOARD_DEVICE, msDevice: String = HidConstants.DEFAULT_MOUSE_DEVICE) {
        this.keyboardDevice = kbDevice
        this.mouseDevice = msDevice
        checkConnection()
    }

    fun onUsbConnected() {
        Log.i(TAG, "USB connected event received. Checking hardware...")
        isUsbPhysicallyConnected = true
        checkConnection()
    }

    fun onUsbDisconnected() {
        Log.i(TAG, "USB disconnected event received. Resetting state cleanly...")
        isUsbPhysicallyConnected = false
        isConnected = false
        isKeyboardOpen = false
        isMouseOpen = false
        isConsumerOpen = false
    }

    fun checkConnection() {
        executor.execute {
            val kbFile = File(keyboardDevice)
            val msFile = File(mouseDevice)
            val csFile = File(consumerDevice)

            if (!kbFile.exists() || !msFile.exists()) {
                if (HidGadgetManager.hasRootAccess()) {
                    HidGadgetManager.enableConfigFsHid()
                }
            }

            if (kbFile.exists() && msFile.exists() && (!kbFile.canWrite() || !msFile.canWrite())) {
                if (HidGadgetManager.hasRootAccess()) {
                    try {
                        Shell.cmd(
                            "chmod 666 $keyboardDevice $mouseDevice $consumerDevice 2>/dev/null || true",
                            "chcon u:object_r:device:s0 $keyboardDevice $mouseDevice $consumerDevice 2>/dev/null || true",
                            "APP_DOMAIN=\$(ps -AZ 2>/dev/null | grep com.snf.droidhid | head -n 1 | cut -d: -f3)",
                            "for DOM in \$APP_DOMAIN untrusted_app untrusted_app_25 untrusted_app_27 untrusted_app_29 untrusted_app_30 untrusted_app_32 untrusted_app_34 untrusted_app_35; do [ -n \"\$DOM\" ] && magiskpolicy --live \"allow \$DOM device chr_file { read write open getattr ioctl append }\" 2>/dev/null || true; [ -n \"\$DOM\" ] && supolicy --live \"allow \$DOM device chr_file { read write open getattr ioctl append }\" 2>/dev/null || true; done"
                        ).exec()
                    } catch (_: Exception) {}
                }
            }

            isKeyboardOpen = kbFile.exists() && kbFile.canWrite()
            isMouseOpen = msFile.exists() && msFile.canWrite()
            isConsumerOpen = csFile.exists() && csFile.canWrite()
            isConnected = (isKeyboardOpen && isMouseOpen && isUsbPhysicallyConnected)

            Log.i(TAG, "Connection checked: Connected=$isConnected (KB: $isKeyboardOpen, MS: $isMouseOpen, Consumer: $isConsumerOpen, USB: $isUsbPhysicallyConnected)")
        }
    }

    fun refreshStreams(onResult: ((Boolean) -> Unit)? = null) {
        executor.execute {
            checkConnection()
            onResult?.invoke(isConnected)
        }
    }

    private fun writeRawReport(devicePath: String, report: ByteArray): Boolean {
        if (!isUsbPhysicallyConnected) return false
        val file = File(devicePath)
        if (!file.exists()) return false
        return try {
            FileOutputStream(file).use { fos ->
                fos.write(report)
                fos.flush()
            }
            true
        } catch (e: Exception) {
            Log.w(TAG, "Write report to $devicePath failed: ${e.message}")
            false
        }
    }

    fun writeKeyboard(report: ByteArray): Boolean = writeRawReport(keyboardDevice, report)
    fun writeMouse(report: ByteArray): Boolean = writeRawReport(mouseDevice, report)
    fun writeConsumer(report: ByteArray): Boolean = writeRawReport(consumerDevice, report)

    fun sendSafeTestPing(): Pair<Boolean, String> {
        if (!isUsbPhysicallyConnected) {
            return Pair(false, "USB kablosu bağlı değil.")
        }
        val kb = writeKeyboard(ByteArray(8))
        val ms = writeMouse(byteArrayOf(0, 0, 0, 0))
        return if (kb && ms) {
            isConnected = true
            Pair(true, "ACK 0x00: USB HID endpoint döngüsü başarılı. Donanım hattı yanıt veriyor.")
        } else {
            Pair(false, "Hata: /dev/hidg aygıtlarına yazılamadı. Root ve ConfigFS durumunu kontrol edin.")
        }
    }

    fun sendKeyboardReport(modifier: Byte, keycode: Byte) {
        executor.execute {
            val report = ByteArray(8).apply {
                this[0] = modifier
                this[2] = keycode
            }
            writeKeyboard(report)
            writeKeyboard(ByteArray(8))
        }
    }

    fun sendSingleModifierTap(modifier: Byte) {
        executor.execute {
            val report = ByteArray(8).apply {
                this[0] = modifier
            }
            writeKeyboard(report)
            Thread.sleep(20)
            writeKeyboard(ByteArray(8))
        }
    }

    fun sendKeyDown(modifier: Byte, keycode: Byte) {
        executor.execute {
            val report = ByteArray(8).apply {
                this[0] = modifier
                this[2] = keycode
            }
            writeKeyboard(report)
        }
    }

    fun sendKeyUp() {
        executor.execute {
            writeKeyboard(ByteArray(8))
        }
    }

    fun sendConsumerKey(usageCode: Int) {
        executor.execute {
            if (isConsumerOpen) {
                val report = ByteArray(2).apply {
                    this[0] = (usageCode and 0xFF).toByte()
                    this[1] = ((usageCode shr 8) and 0xFF).toByte()
                }
                writeConsumer(report)
            } else {

                val fallbackCode = when (usageCode) {
                    0x00E2 -> HidConstants.KEY_MUTE
                    0x00E9 -> HidConstants.KEY_VOLUMEUP
                    0x00EA -> HidConstants.KEY_VOLUMEDOWN
                    0x00CD -> HidConstants.KEY_SPACE
                    else -> 0.toByte()
                }
                if (fallbackCode != 0.toByte()) {
                    val report = ByteArray(8).apply {
                        this[2] = fallbackCode
                    }
                    writeKeyboard(report)
                }
            }
        }
    }

    fun sendConsumerKeyUp() {
        executor.execute {
            if (isConsumerOpen) {
                writeConsumer(ByteArray(2))
            } else {
                writeKeyboard(ByteArray(8))
            }
        }
    }

    fun sendConsumerTap(usageCode: Int) {
        executor.execute {
            sendConsumerKey(usageCode)
            Thread.sleep(20)
            sendConsumerKeyUp()
        }
    }

    fun sendMouseMove(dx: Float, dy: Float, buttons: Byte = HidConstants.MOUSE_BTN_NONE, wheel: Int = 0) {
        executor.execute {
            val clampedDx = dx.roundToInt().coerceIn(-127, 127).toByte()
            val clampedDy = dy.roundToInt().coerceIn(-127, 127).toByte()
            val clampedWheel = wheel.coerceIn(-127, 127).toByte()

            val report = byteArrayOf(buttons, clampedDx, clampedDy, clampedWheel)
            writeMouse(report)
        }
    }

    fun sendMouseWheel(wheel: Int, buttons: Byte = HidConstants.MOUSE_BTN_NONE) {
        sendMouseMove(0f, 0f, buttons = buttons, wheel = wheel)
    }

    fun sendMouseDown(button: Byte) {
        sendMouseMove(0f, 0f, buttons = button, wheel = 0)
    }

    fun sendMouseUp() {
        sendMouseMove(0f, 0f, buttons = HidConstants.MOUSE_BTN_NONE, wheel = 0)
    }

    fun clickMouseButton(button: Byte) {
        executor.execute {
            writeMouse(byteArrayOf(button, 0, 0, 0))
            Thread.sleep(15)
            writeMouse(byteArrayOf(0, 0, 0, 0))
        }
    }

    fun sendKeyCombo(modifier: Byte, keycode: Byte, holdMs: Long = 50) {
        executor.execute {
            val report = ByteArray(8).apply {
                this[0] = modifier
                this[2] = keycode
            }
            writeKeyboard(report)
            Thread.sleep(holdMs)
            writeKeyboard(ByteArray(8))
        }
    }

    fun typeText(text: String, charDelayMs: Long = 12) {
        executor.execute {
            for (c in text) {
                if (!isUsbPhysicallyConnected) break
                val (mod, code) = charToHid(c)
                if (code != 0.toByte()) {
                    val report = ByteArray(8).apply {
                        this[0] = mod
                        this[2] = code
                    }
                    writeKeyboard(report)
                    Thread.sleep(charDelayMs)
                    writeKeyboard(ByteArray(8))
                    Thread.sleep(charDelayMs)
                }
            }
        }
    }

    fun triggerWindowsAutoSetup() {
        executor.execute {

            val winR = ByteArray(8).apply {
                this[0] = HidConstants.MOD_LEFT_GUI
                this[2] = 0x15
            }
            writeKeyboard(winR)
            Thread.sleep(50)
            writeKeyboard(ByteArray(8))

            Thread.sleep(600)

            val command = "notepad\n"
            for (c in command) {
                if (!isUsbPhysicallyConnected) break
                val (mod, code) = charToHid(c)
                if (code != 0.toByte()) {
                    val report = ByteArray(8).apply {
                        this[0] = mod
                        this[2] = code
                    }
                    writeKeyboard(report)
                    Thread.sleep(12)
                    writeKeyboard(ByteArray(8))
                    Thread.sleep(12)
                }
            }

            Thread.sleep(800)

            val noteText = "DroidHID USB Donanimsal Klavye ve Fare Baglantisi Basarili!\n"
            for (c in noteText) {
                if (!isUsbPhysicallyConnected) break
                val (mod, code) = charToHid(c)
                if (code != 0.toByte()) {
                    val report = ByteArray(8).apply {
                        this[0] = mod
                        this[2] = code
                    }
                    writeKeyboard(report)
                    Thread.sleep(12)
                    writeKeyboard(ByteArray(8))
                    Thread.sleep(12)
                }
            }
        }
    }

    fun triggerLinuxAutoSetup() {
        executor.execute {

            val combo = ByteArray(8).apply {
                this[0] = (HidConstants.MOD_LEFT_CTRL.toInt() or HidConstants.MOD_LEFT_ALT.toInt()).toByte()
                this[2] = 0x17
            }
            writeKeyboard(combo)
            Thread.sleep(50)
            writeKeyboard(ByteArray(8))

            Thread.sleep(700)

            val command = "echo \"DroidHID USB Donanımsal Klavye ve Fare Bağlantısı Başarılı!\"\n"
            for (c in command) {
                if (!isUsbPhysicallyConnected) break
                val (mod, code) = charToHid(c)
                if (code != 0.toByte()) {
                    val report = ByteArray(8).apply {
                        this[0] = mod
                        this[2] = code
                    }
                    writeKeyboard(report)
                    Thread.sleep(12)
                    writeKeyboard(ByteArray(8))
                    Thread.sleep(12)
                }
            }
        }
    }

    fun triggerMacAutoSetup() {
        executor.execute {

            val spotlight = ByteArray(8).apply {
                this[0] = HidConstants.MOD_LEFT_GUI
                this[2] = 0x2C
            }
            writeKeyboard(spotlight)
            Thread.sleep(50)
            writeKeyboard(ByteArray(8))

            Thread.sleep(500)

            val term = "terminal\n"
            for (c in term) {
                if (!isUsbPhysicallyConnected) break
                val (mod, code) = charToHid(c)
                val r = ByteArray(8).apply { this[0] = mod; this[2] = code }
                writeKeyboard(r)
                Thread.sleep(15)
                writeKeyboard(ByteArray(8))
                Thread.sleep(15)
            }

            Thread.sleep(800)

            val cmd = "echo \"DroidHID USB Donanımsal Klavye ve Fare Bağlantısı Başarılı!\"\n"
            for (c in cmd) {
                if (!isUsbPhysicallyConnected) break
                val (mod, code) = charToHid(c)
                if (code != 0.toByte()) {
                    val r = ByteArray(8).apply { this[0] = mod; this[2] = code }
                    writeKeyboard(r)
                    Thread.sleep(15)
                    writeKeyboard(ByteArray(8))
                    Thread.sleep(15)
                }
            }
        }
    }

    private fun charToHid(c: Char): Pair<Byte, Byte> {
        val SHIFT = HidConstants.MOD_LEFT_SHIFT
        return when (c) {
            in 'a'..'z' -> Pair(0, (0x04 + (c - 'a')).toByte())
            in 'A'..'Z' -> Pair(SHIFT, (0x04 + (c - 'A')).toByte())
            in '1'..'9' -> Pair(0, (0x1E + (c - '1')).toByte())
            '0' -> Pair(0, 0x27.toByte())
            ' ' -> Pair(0, 0x2C.toByte())
            '\n' -> Pair(0, 0x28.toByte())
            '\t' -> Pair(0, 0x2B.toByte())
            '-' -> Pair(0, 0x2D.toByte())
            '_' -> Pair(SHIFT, 0x2D.toByte())
            '=' -> Pair(0, 0x2E.toByte())
            '+' -> Pair(SHIFT, 0x2E.toByte())
            '[' -> Pair(0, 0x2F.toByte())
            '{' -> Pair(SHIFT, 0x2F.toByte())
            ']' -> Pair(0, 0x30.toByte())
            '}' -> Pair(SHIFT, 0x30.toByte())
            '\\' -> Pair(0, 0x31.toByte())
            '|' -> Pair(SHIFT, 0x31.toByte())
            ';' -> Pair(0, 0x33.toByte())
            ':' -> Pair(SHIFT, 0x33.toByte())
            '\'' -> Pair(0, 0x34.toByte())
            '"' -> Pair(SHIFT, 0x34.toByte())
            '`' -> Pair(0, 0x35.toByte())
            '~' -> Pair(SHIFT, 0x35.toByte())
            ',' -> Pair(0, 0x36.toByte())
            '<' -> Pair(SHIFT, 0x36.toByte())
            '.' -> Pair(0, 0x37.toByte())
            '>' -> Pair(SHIFT, 0x37.toByte())
            '/' -> Pair(0, 0x38.toByte())
            '?' -> Pair(SHIFT, 0x38.toByte())
            '!' -> Pair(SHIFT, 0x1E.toByte())
            '@' -> Pair(SHIFT, 0x1F.toByte())
            '#' -> Pair(SHIFT, 0x20.toByte())
            '$' -> Pair(SHIFT, 0x21.toByte())
            '%' -> Pair(SHIFT, 0x22.toByte())
            '^' -> Pair(SHIFT, 0x23.toByte())
            '&' -> Pair(SHIFT, 0x24.toByte())
            '*' -> Pair(SHIFT, 0x25.toByte())
            '(' -> Pair(SHIFT, 0x26.toByte())
            ')' -> Pair(SHIFT, 0x27.toByte())
            else -> Pair(0, 0)
        }
    }

    companion object {
        private const val TAG = "HidWriter"
        val instance by lazy { HidWriter() }
    }
}
