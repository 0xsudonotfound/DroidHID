package com.snf.droidhid.hid

import android.util.Log
import com.topjohnwu.superuser.Shell

data class HidStatus(
    val isRootGranted: Boolean,
    val isKeyboardAvailable: Boolean,
    val isMouseAvailable: Boolean,
    val kernelSupportsConfigFs: Boolean,
    val udcName: String?,
    val message: String
)

object HidGadgetManager {

    private const val TAG = "HidGadgetManager"

    private val KEYBOARD_DESCRIPTOR = byteArrayOf(
        0x05.toByte(), 0x01.toByte(),
        0x09.toByte(), 0x06.toByte(),
        0xa1.toByte(), 0x01.toByte(),
        0x05.toByte(), 0x07.toByte(),
        0x19.toByte(), 0xe0.toByte(),
        0x29.toByte(), 0xe7.toByte(),
        0x15.toByte(), 0x00.toByte(),
        0x25.toByte(), 0x01.toByte(),
        0x75.toByte(), 0x01.toByte(),
        0x95.toByte(), 0x08.toByte(),
        0x81.toByte(), 0x02.toByte(),
        0x95.toByte(), 0x01.toByte(),
        0x75.toByte(), 0x08.toByte(),
        0x81.toByte(), 0x01.toByte(),
        0x95.toByte(), 0x05.toByte(),
        0x75.toByte(), 0x01.toByte(),
        0x05.toByte(), 0x08.toByte(),
        0x19.toByte(), 0x01.toByte(),
        0x29.toByte(), 0x05.toByte(),
        0x91.toByte(), 0x02.toByte(),
        0x95.toByte(), 0x01.toByte(),
        0x75.toByte(), 0x03.toByte(),
        0x91.toByte(), 0x01.toByte(),
        0x95.toByte(), 0x06.toByte(),
        0x75.toByte(), 0x08.toByte(),
        0x15.toByte(), 0x00.toByte(),
        0x26.toByte(), 0xff.toByte(), 0x00.toByte(),
        0x05.toByte(), 0x07.toByte(),
        0x19.toByte(), 0x00.toByte(),
        0x2a.toByte(), 0xff.toByte(), 0x00.toByte(),
        0x81.toByte(), 0x00.toByte(),
        0xc0.toByte()
    )

    private val MOUSE_DESCRIPTOR = byteArrayOf(
        0x05.toByte(), 0x01.toByte(),
        0x09.toByte(), 0x02.toByte(),
        0xa1.toByte(), 0x01.toByte(),
        0x09.toByte(), 0x01.toByte(),
        0xa1.toByte(), 0x00.toByte(),
        0x05.toByte(), 0x09.toByte(),
        0x19.toByte(), 0x01.toByte(),
        0x29.toByte(), 0x03.toByte(),
        0x15.toByte(), 0x00.toByte(),
        0x25.toByte(), 0x01.toByte(),
        0x95.toByte(), 0x03.toByte(),
        0x75.toByte(), 0x01.toByte(),
        0x81.toByte(), 0x02.toByte(),
        0x95.toByte(), 0x01.toByte(),
        0x75.toByte(), 0x05.toByte(),
        0x81.toByte(), 0x03.toByte(),
        0x05.toByte(), 0x01.toByte(),
        0x09.toByte(), 0x30.toByte(),
        0x09.toByte(), 0x31.toByte(),
        0x09.toByte(), 0x38.toByte(),
        0x15.toByte(), 0x81.toByte(),
        0x25.toByte(), 0x7f.toByte(),
        0x75.toByte(), 0x08.toByte(),
        0x95.toByte(), 0x03.toByte(),
        0x81.toByte(), 0x06.toByte(),
        0xc0.toByte(),
        0xc0.toByte()
    )

    private val CONSUMER_DESCRIPTOR = byteArrayOf(
        0x05.toByte(), 0x0c.toByte(),
        0x09.toByte(), 0x01.toByte(),
        0xa1.toByte(), 0x01.toByte(),
        0x15.toByte(), 0x00.toByte(),
        0x26.toByte(), 0x3c.toByte(), 0x02.toByte(),
        0x19.toByte(), 0x00.toByte(),
        0x2a.toByte(), 0x3c.toByte(), 0x02.toByte(),
        0x75.toByte(), 0x10.toByte(),
        0x95.toByte(), 0x01.toByte(),
        0x81.toByte(), 0x00.toByte(),
        0xc0.toByte()
    )

    @Volatile
    var lastConsoleLog: String = ""
        private set

    fun hasRootAccess(): Boolean {
        return try {
            Shell.getShell().isRoot
        } catch (_: Exception) {
            false
        }
    }

    fun checkStatus(
        kbPath: String = HidConstants.DEFAULT_KEYBOARD_DEVICE,
        msPath: String = HidConstants.DEFAULT_MOUSE_DEVICE
    ): HidStatus {
        val rootGranted = hasRootAccess()
        if (!rootGranted) {
            return HidStatus(
                isRootGranted = false,
                isKeyboardAvailable = false,
                isMouseAvailable = false,
                kernelSupportsConfigFs = false,
                udcName = null,
                message = "Root izni verilmedi. Magisk / KernelSU / APatch üzerinden izin veriniz."
            )
        }

        val kbResult = Shell.cmd("test -c $kbPath && echo EXISTS").exec()
        val msResult = Shell.cmd("test -c $msPath && echo EXISTS").exec()
        val configFsResult = Shell.cmd("test -d /config/usb_gadget || test -d /sys/kernel/config/usb_gadget && echo EXISTS").exec()
        val udcResult = Shell.cmd("ls /sys/class/udc | head -n 1").exec()

        val kbExists = kbResult.out.any { it.contains("EXISTS") }
        val msExists = msResult.out.any { it.contains("EXISTS") }
        val configFsExists = configFsResult.out.any { it.contains("EXISTS") }
        val udc = udcResult.out.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }

        val msg = when {
            kbExists && msExists -> "Aygıtlar bağlı: Klavye (/dev/hidg0) ve Fare (/dev/hidg1) hazır!"
            configFsExists -> "ConfigFS mevcut. UDC: ${udc ?: "Bilinmiyor"}. HID aygıtı başlatılmaya hazır."
            else -> "Çekirdekte ConfigFS USB Gadget bulunamadı. Magisk HID modülü gerekebilir."
        }

        return HidStatus(
            isRootGranted = true,
            isKeyboardAvailable = kbExists,
            isMouseAvailable = msExists,
            kernelSupportsConfigFs = configFsExists,
            udcName = udc,
            message = msg
        )
    }

    @Synchronized
    fun enableConfigFsHid(logCallback: (String) -> Unit = {}): Pair<Boolean, String> {
        if (!hasRootAccess()) {
            val err = "HATA: Root izni alınamadı! Magisk / KernelSU / APatch üzerinden izin veriniz."
            lastConsoleLog = err
            logCallback(err)
            return Pair(false, err)
        }

        val kbHex = KEYBOARD_DESCRIPTOR.joinToString("") { String.format("\\x%02x", it) }
        val msHex = MOUSE_DESCRIPTOR.joinToString("") { String.format("\\x%02x", it) }
        val consumerHex = CONSUMER_DESCRIPTOR.joinToString("") { String.format("\\x%02x", it) }

        val script = """
            CONFIGFS_ROOT=""
            if [ -d /config/usb_gadget ]; then
                CONFIGFS_ROOT="/config/usb_gadget"
            elif [ -d /sys/kernel/config/usb_gadget ]; then
                CONFIGFS_ROOT="/sys/kernel/config/usb_gadget"
            else
                mount -t configfs none /config 2>/dev/null || mount -t configfs none /sys/kernel/config 2>/dev/null
                if [ -d /config/usb_gadget ]; then CONFIGFS_ROOT="/config/usb_gadget"; fi
                if [ -d /sys/kernel/config/usb_gadget ]; then CONFIGFS_ROOT="/sys/kernel/config/usb_gadget"; fi
            fi

            if [ -z "${'$'}CONFIGFS_ROOT" ]; then
                echo "HATA: ConfigFS yolu bulunamadı!"
                exit 1
            fi

            GADGET="${'$'}CONFIGFS_ROOT/g1"
            mkdir -p "${'$'}GADGET" 2>/dev/null
            cd "${'$'}GADGET" || exit 1

            CONFIG_DIR=${'$'}(ls -d configs/* 2>/dev/null | head -n 1)
            if [ -z "${'$'}CONFIG_DIR" ]; then
                CONFIG_DIR="configs/b.1"
                mkdir -p "${'$'}CONFIG_DIR"
            fi

            apply_permissions() {
                chmod 666 /dev/hidg* 2>/dev/null || true
                chcon u:object_r:device:s0 /dev/hidg* 2>/dev/null || true
                APP_DOMAIN=${'$'}(ps -AZ 2>/dev/null | grep com.snf.droidhid | head -n 1 | cut -d: -f3)
                for DOM in ${'$'}APP_DOMAIN untrusted_app untrusted_app_25 untrusted_app_27 untrusted_app_29 untrusted_app_30 untrusted_app_32 untrusted_app_34 untrusted_app_35; do
                    if [ -n "${'$'}DOM" ]; then
                        magiskpolicy --live "allow ${'$'}DOM device chr_file { read write open getattr ioctl append }" 2>/dev/null || true
                        supolicy --live "allow ${'$'}DOM device chr_file { read write open getattr ioctl append }" 2>/dev/null || true
                    fi
                done
            }

            CURRENT_UDC=${'$'}(cat UDC 2>/dev/null | tr -d '\n\r ')
            if [ -c /dev/hidg0 ] && [ -c /dev/hidg1 ] && [ -L "${'$'}CONFIG_DIR/hid.usb0" ] && [ -n "${'$'}CURRENT_UDC" ]; then
                echo "HID aygıtları zaten bağlı ve aktif (${'$'}CURRENT_UDC)."
                apply_permissions
                ls -l /dev/hidg*
                exit 0
            fi

            echo "ConfigFS Dizini: ${'$'}GADGET (${'$'}CONFIG_DIR)"

            CURRENT_USB=${'$'}(getprop sys.usb.config)
            if [ -z "${'$'}CURRENT_USB" ] || [ "${'$'}CURRENT_USB" = "none" ]; then
                setprop sys.usb.config adb
                sleep 0.6
            fi

            UDC_NAME=${'$'}(cat UDC 2>/dev/null | tr -d '\n\r ')
            if [ -z "${'$'}UDC_NAME" ]; then
                UDC_NAME=${'$'}(ls /sys/class/udc 2>/dev/null | head -n 1 | tr -d '\n\r ')
            fi

            if [ -z "${'$'}UDC_NAME" ]; then
                echo "HATA: UDC denetleyicisi (/sys/class/udc) bulunamadı!"
                exit 1
            fi

            if [ -n "${'$'}(cat UDC 2>/dev/null | tr -d '\n\r ')" ]; then
                echo "" > UDC
                sleep 0.3
            fi

            rm -f "${'$'}CONFIG_DIR/hid.usb0" "${'$'}CONFIG_DIR/hid.usb1" "${'$'}CONFIG_DIR/hid.usb2" 2>/dev/null || true

            if ! mkdir -p functions/hid.usb0 2>/dev/null; then
                echo "HATA: Çekirdekte CONFIG_USB_CONFIGFS_F_HID desteği bulunamadı!"
                echo "${'$'}UDC_NAME" > UDC 2>/dev/null || true
                exit 1
            fi
            echo 1 > functions/hid.usb0/protocol 2>/dev/null || true
            echo 1 > functions/hid.usb0/subclass 2>/dev/null || true
            echo 8 > functions/hid.usb0/report_length 2>/dev/null || true
            printf "$kbHex" > functions/hid.usb0/report_desc 2>/dev/null || true

            mkdir -p functions/hid.usb1 2>/dev/null || true
            echo 2 > functions/hid.usb1/protocol 2>/dev/null || true
            echo 1 > functions/hid.usb1/subclass 2>/dev/null || true
            echo 4 > functions/hid.usb1/report_length 2>/dev/null || true
            printf "$msHex" > functions/hid.usb1/report_desc 2>/dev/null || true

            mkdir -p functions/hid.usb2 2>/dev/null || true
            echo 0 > functions/hid.usb2/protocol 2>/dev/null || true
            echo 0 > functions/hid.usb2/subclass 2>/dev/null || true
            echo 2 > functions/hid.usb2/report_length 2>/dev/null || true
            printf "$consumerHex" > functions/hid.usb2/report_desc 2>/dev/null || true

            ln -s "${'$'}GADGET/functions/hid.usb0" "${'$'}GADGET/${'$'}CONFIG_DIR/hid.usb0" 2>/dev/null || true
            ln -s "${'$'}GADGET/functions/hid.usb1" "${'$'}GADGET/${'$'}CONFIG_DIR/hid.usb1" 2>/dev/null || true
            ln -s "${'$'}GADGET/functions/hid.usb2" "${'$'}GADGET/${'$'}CONFIG_DIR/hid.usb2" 2>/dev/null || true

            echo "${'$'}UDC_NAME" > UDC
            sleep 0.5

            apply_permissions

            if [ -d /data/adb/service.d ]; then
                cat << 'BOOT_EOF' > /data/adb/service.d/99_droidhid.sh
#!/system/bin/sh
sleep 6
CONFIGFS_ROOT=""
if [ -d /config/usb_gadget ]; then CONFIGFS_ROOT="/config/usb_gadget"; fi
if [ -z "${'$'}CONFIGFS_ROOT" ] && [ -d /sys/kernel/config/usb_gadget ]; then CONFIGFS_ROOT="/sys/kernel/config/usb_gadget"; fi
if [ -n "${'$'}CONFIGFS_ROOT" ] && [ -d "${'$'}CONFIGFS_ROOT/g1" ]; then
    GADGET="${'$'}CONFIGFS_ROOT/g1"
    cd "${'$'}GADGET" || exit 0
    CONFIG_DIR=${'$'}(ls -d configs/* 2>/dev/null | head -n 1)
    [ -z "${'$'}CONFIG_DIR" ] && CONFIG_DIR="configs/b.1" && mkdir -p "${'$'}CONFIG_DIR"
    UDC_NAME=${'$'}(cat UDC 2>/dev/null | tr -d '\n\r ')
    [ -z "${'$'}UDC_NAME" ] && UDC_NAME=${'$'}(ls /sys/class/udc 2>/dev/null | head -n 1 | tr -d '\n\r ')
    if [ -n "${'$'}UDC_NAME" ]; then
        echo "" > UDC 2>/dev/null || true
        sleep 0.3
        rm -f "${'$'}CONFIG_DIR/hid.usb0" "${'$'}CONFIG_DIR/hid.usb1" "${'$'}CONFIG_DIR/hid.usb2" 2>/dev/null || true
        if mkdir -p functions/hid.usb0 2>/dev/null; then
            echo 1 > functions/hid.usb0/protocol 2>/dev/null || true
            echo 1 > functions/hid.usb0/subclass 2>/dev/null || true
            echo 8 > functions/hid.usb0/report_length 2>/dev/null || true
            printf "$kbHex" > functions/hid.usb0/report_desc 2>/dev/null || true
            mkdir -p functions/hid.usb1 2>/dev/null || true
            echo 2 > functions/hid.usb1/protocol 2>/dev/null || true
            echo 1 > functions/hid.usb1/subclass 2>/dev/null || true
            echo 4 > functions/hid.usb1/report_length 2>/dev/null || true
            printf "$msHex" > functions/hid.usb1/report_desc 2>/dev/null || true
            mkdir -p functions/hid.usb2 2>/dev/null || true
            echo 0 > functions/hid.usb2/protocol 2>/dev/null || true
            echo 0 > functions/hid.usb2/subclass 2>/dev/null || true
            echo 2 > functions/hid.usb2/report_length 2>/dev/null || true
            printf "$consumerHex" > functions/hid.usb2/report_desc 2>/dev/null || true
            ln -s "${'$'}GADGET/functions/hid.usb0" "${'$'}GADGET/${'$'}CONFIG_DIR/hid.usb0" 2>/dev/null || true
            ln -s "${'$'}GADGET/functions/hid.usb1" "${'$'}GADGET/${'$'}CONFIG_DIR/hid.usb1" 2>/dev/null || true
            ln -s "${'$'}GADGET/functions/hid.usb2" "${'$'}GADGET/${'$'}CONFIG_DIR/hid.usb2" 2>/dev/null || true
        fi
        echo "${'$'}UDC_NAME" > UDC 2>/dev/null || true
        sleep 0.5
    fi
fi
chmod 666 /dev/hidg* 2>/dev/null || true
chcon u:object_r:device:s0 /dev/hidg* 2>/dev/null || true
for DOM in untrusted_app untrusted_app_25 untrusted_app_27 untrusted_app_29 untrusted_app_30 untrusted_app_32 untrusted_app_34 untrusted_app_35; do
    magiskpolicy --live "allow ${'$'}DOM device chr_file { read write open getattr ioctl append }" 2>/dev/null || true
    supolicy --live "allow ${'$'}DOM device chr_file { read write open getattr ioctl append }" 2>/dev/null || true
done
BOOT_EOF
                chmod 755 /data/adb/service.d/99_droidhid.sh 2>/dev/null || true
            fi

            if [ -c /dev/hidg0 ] && [ -c /dev/hidg1 ]; then
                ls -l /dev/hidg*
                echo "TAMAMLANDI: Klavye, Fare ve Medya Kontrol aygıtları başarıyla bağlandı (${'$'}UDC_NAME)!"
                exit 0
            else
                echo "HATA: /dev/hidg* düğümleri oluşturulamadı (Çekirdek CONFIG_USB_CONFIGFS_F_HID desteklemiyor olabilir)."
                exit 1
            fi
        """.trimIndent()

        val result = Shell.cmd(script).exec()
        val output = (result.out + result.err).filter { it.isNotBlank() }.joinToString("\n")
        lastConsoleLog = output
        Log.i(TAG, "enableConfigFsHid output:\n$output")
        logCallback(output)
        val success = result.isSuccess && output.contains("/dev/hidg0")
        return Pair(success, output)
    }
}
