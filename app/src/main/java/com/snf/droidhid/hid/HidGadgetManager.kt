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

    fun checkStatus(
        kbPath: String = HidConstants.DEFAULT_KEYBOARD_DEVICE,
        msPath: String = HidConstants.DEFAULT_MOUSE_DEVICE
    ): HidStatus {
        val rootGranted = Shell.isAppGrantedRoot() == true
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

    fun enableConfigFsHid(logCallback: (String) -> Unit = {}): Pair<Boolean, String> {
        if (Shell.isAppGrantedRoot() != true) {
            return Pair(false, "Root izni yok!")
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

            if [ -c /dev/hidg0 ] && [ -c /dev/hidg1 ]; then
                echo "HID aygıtları zaten bağlı ve hazır."
                chmod 666 /dev/hidg* 2>/dev/null || true
                ls -l /dev/hidg*
                exit 0
            fi

            echo "ConfigFS Dizini: ${'$'}CONFIGFS_ROOT"
            GADGET="${'$'}CONFIGFS_ROOT/g1"
            mkdir -p "${'$'}GADGET" 2>/dev/null
            cd "${'$'}GADGET" || exit 1

            # 1. Gracefully transition Android USB state to none using property system
            CURRENT_USB=${'$'}(getprop sys.usb.config)
            if [ -z "${'$'}CURRENT_USB" ] || [ "${'$'}CURRENT_USB" = "none" ]; then
                CURRENT_USB="adb"
            fi

            echo "Android USB güvenle sıfırlanıyor (Mevcut: ${'$'}CURRENT_USB)..."
            setprop sys.usb.config none
            sleep 0.4

            # 2. Setup HID functions
            mkdir -p functions/hid.usb0
            echo 1 > functions/hid.usb0/protocol
            echo 1 > functions/hid.usb0/subclass
            echo 8 > functions/hid.usb0/report_length
            printf "$kbHex" > functions/hid.usb0/report_desc

            mkdir -p functions/hid.usb1
            echo 2 > functions/hid.usb1/protocol
            echo 1 > functions/hid.usb1/subclass
            echo 4 > functions/hid.usb1/report_length
            printf "$msHex" > functions/hid.usb1/report_desc

            mkdir -p functions/hid.usb2
            echo 0 > functions/hid.usb2/protocol
            echo 0 > functions/hid.usb2/subclass
            echo 2 > functions/hid.usb2/report_length
            printf "$consumerHex" > functions/hid.usb2/report_desc

            # 3. Link to active config
            mkdir -p configs/b.1
            ln -s functions/hid.usb0 configs/b.1/ 2>/dev/null || true
            ln -s functions/hid.usb1 configs/b.1/ 2>/dev/null || true
            ln -s functions/hid.usb2 configs/b.1/ 2>/dev/null || true

            # 4. Gracefully restore Android USB state
            echo "Android USB güvenle yeniden başlatılıyor (${'$'}CURRENT_USB)..."
            setprop sys.usb.config "${'$'}CURRENT_USB"
            sleep 0.6

            # 5. Set permissions & SELinux
            chmod 666 /dev/hidg* 2>/dev/null || true
            chcon u:object_r:device:s0 /dev/hidg* 2>/dev/null || true
            magiskpolicy --live "allow untrusted_app* device chr_file *" 2>/dev/null || true
            magiskpolicy --live "allow untrusted_app* * chr_file *" 2>/dev/null || true
            magiskpolicy --live "permissive untrusted_app_34" 2>/dev/null || true
            magiskpolicy --live "permissive untrusted_app" 2>/dev/null || true

            # 6. Persistent Magisk boot script
            if [ -d /data/adb/service.d ]; then
                cat << 'BOOT_EOF' > /data/adb/service.d/99_droidhid.sh
#!/system/bin/sh
sleep 5
CONFIGFS_ROOT=""
if [ -d /config/usb_gadget ]; then CONFIGFS_ROOT="/config/usb_gadget"; fi
if [ -d /sys/kernel/config/usb_gadget ]; then CONFIGFS_ROOT="/sys/kernel/config/usb_gadget"; fi
if [ -n "${'$'}CONFIGFS_ROOT" ] && [ -d "${'$'}CONFIGFS_ROOT/g1" ]; then
    cd "${'$'}CONFIGFS_ROOT/g1"
    mkdir -p configs/b.1
    ln -s functions/hid.usb0 configs/b.1/ 2>/dev/null || true
    ln -s functions/hid.usb1 configs/b.1/ 2>/dev/null || true
    ln -s functions/hid.usb2 configs/b.1/ 2>/dev/null || true
fi
chmod 666 /dev/hidg* 2>/dev/null || true
chcon u:object_r:device:s0 /dev/hidg* 2>/dev/null || true
magiskpolicy --live "allow untrusted_app* device chr_file *" 2>/dev/null || true
magiskpolicy --live "allow untrusted_app* * chr_file *" 2>/dev/null || true
magiskpolicy --live "permissive untrusted_app_34" 2>/dev/null || true
magiskpolicy --live "permissive untrusted_app" 2>/dev/null || true
BOOT_EOF
                chmod 755 /data/adb/service.d/99_droidhid.sh 2>/dev/null || true
            fi

            ls -l /dev/hidg*
            echo "TAMAMLANDI: Klavye, Fare ve Medya Kontrol aygıtları başarıyla bağlandı!"
        """.trimIndent()

        val result = Shell.cmd(script).exec()
        val output = result.out.joinToString("\n") + "\n" + result.err.joinToString("\n")
        logCallback(output)
        val success = result.isSuccess && output.contains("/dev/hidg")
        return Pair(success, output)
    }
}
