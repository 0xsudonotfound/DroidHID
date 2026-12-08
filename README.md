<div align="center">

<img src="droidhid.png" width="160" alt="DroidHID Logo" />

# DroidHID

**Turn Rooted Android Devices into a Hardware USB Keyboard, Mouse, and Media Controller over Physical USB Cable**

[![Release](https://img.shields.io/badge/Release-v1.0.0-2563EB?style=for-the-badge)](https://github.com/0xsudonotfound/DroidHID/releases)
[![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024%2B)-10B981?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Root](https://img.shields.io/badge/Root-Magisk%20%7C%20KernelSU%20%7C%20APatch-EF4444?style=for-the-badge)](https://github.com/topjohnwu/Magisk)
[![Protocol](https://img.shields.io/badge/HID-ConfigFS%20USB%20Gadget-F59E0B?style=for-the-badge&logo=linux&logoColor=white)](https://www.kernel.org/doc/Documentation/usb/gadget_configfs.txt)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-8B5CF6?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![UI](https://img.shields.io/badge/UI-Jetpack%20Compose%20M3-06B6D4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Latency](https://img.shields.io/badge/Latency-Sub--Millisecond-059669?style=for-the-badge)](#technical-architecture)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-64748B?style=for-the-badge)](LICENSE)

<br/>

**Developer:** [0xSudoNotFound](https://github.com/0xsudonotfound) | **Website:** [atakankarakus.com.tr](https://atakankarakus.com.tr)

<br/>

[Features](#features) • [Screenshots](#screenshots) • [Architecture](#technical-architecture) • [Touchpad Gestures](#touchpad-gesture-guide) • [Installation](#installation) • [Turkish Documentation](#türkçe-özet-ve-kılavuz)

</div>

---

## Overview

**DroidHID** is an open-source Android utility that exposes the physical USB controller of a rooted Android smartphone or tablet as genuine USB Human Interface Devices (HID). By binding to Linux ConfigFS USB Gadget endpoints (`/dev/hidg0`, `/dev/hidg1`, `/dev/hidg2`), DroidHID communicates directly across the physical USB wire.

No host-side software, Bluetooth pairing, Wi-Fi connections, or specialized drivers are needed. DroidHID is instantly recognized by the host as standard plug-and-play hardware.

```text
[ Host Machine (PC / Mac / Linux / Tablet / BIOS) ]
                        ^
                        | Physical USB Cable (Low Latency D+/D-)
                        v
[ Android Kernel dwc3 / ConfigFS Gadget: /dev/hidg0, /dev/hidg1, /dev/hidg2 ]
                        ^
                        | Non-blocking Atomic On-Demand Writes (Zero Crash)
                        v
[ DroidHID Native Engine (Kotlin + Jetpack Compose + LibSU) ]
```

---

## Features

| Feature | Description |
| :--- | :--- |
| **Direct Hardware Emulation** | Connects as a physical USB composite device: Keyboard (`hidg0`), Mouse (`hidg1`), and Consumer Media (`hidg2`). |
| **Zero Host Footprint** | Works on Windows, Linux, macOS, Android tablets, Smart TVs, and in BIOS/UEFI pre-boot menus. |
| **Crash-Resilient USB Lifecycle** | Engineered with an on-demand atomic write model. Unplugging the USB cable never triggers kernel panics or recovery reboots. |
| **Multi-Language UI Localization** | Native runtime in-app language switching supporting 7 major languages: Türkçe, Azərbaycan Dili, English, Русский, Español, Deutsch, and Français. |
| **Multi-Touch Laptop Trackpad** | 1-finger tracking, tap-to-click, edge scrolling, 2-finger wheel scroll, right-click, and 3-finger OS window gestures. |
| **International Keyboard Engine** | Multi-layout engine with full support for Turkish Q, Turkish F, Azerbaijani, English (US/UK), German, French, Spanish, and Russian. |
| **AltGr & Modifiers Support** | Full AltGr layer mappings (such as `AltGr + Q` producing `@` on Turkish Q), CapsLock host LED state sync, and continuous key hold. |
| **Fn Multimedia Controller** | Media control keys with vector iconography: Mute, Volume Down, Volume Up, Previous, Play/Pause, Next. |
| **Hardware Ping Tool** | Diagnostic ping button in the status dialog that safely verifies host report acknowledgement without typing random keystrokes. |
| **Adaptive Split Interface** | Free-sliding divider between keyboard and trackpad in landscape mode, with dedicated floating bar navigation in portrait mode. |
| **Boot Persistence** | Automatically writes persistent initialization scripts into `/data/adb/service.d/` for Magisk, KernelSU, and APatch. |

---

## Screenshots

<div align="center">

| Split View (Landscape) | Fn Media Controls |
| :---: | :---: |
| <img src="art/screenshots/keyboard_touchpad_split.png" width="440" alt="Keyboard and Touchpad Split Layout" /> | <img src="art/screenshots/fn_multimedia_keys.png" width="440" alt="Fn Multimedia Keys" /> |

| USB Status & Diagnostic Dialog | Portrait Layout |
| :---: | :---: |
| <img src="art/screenshots/usb_status_dialog.png" width="440" alt="USB Status Dialog" /> | <img src="art/screenshots/portrait_view.png" width="440" alt="Portrait Mode" /> |

</div>

---

## Technical Architecture

### 1. ConfigFS USB Gadget Subsystem
DroidHID allocates three distinct endpoints under the Linux kernel ConfigFS USB Gadget framework:

- `/dev/hidg0`: Boot-compatible 8-byte Keyboard HID report (Modifier byte, Reserved byte, 6-key array).
- `/dev/hidg1`: Standard 4-byte Mouse HID report (Button bitmask, X relative offset, Y relative offset, Wheel offset).
- `/dev/hidg2`: 2-byte Consumer Control HID report for multimedia management.

### 2. On-Demand Atomic Write Model
Prior implementations that keep persistent `FileOutputStream` descriptors open against `/dev/hidg*` are prone to a known Linux 4.19+ Qualcomm gadget kernel bug (`CVE-2026-31721`). When the physical USB cable is detached, the hardware controller enters Low-Power Mode (LPM) and tears down the gadget. Closing an open stream during or after unbind causes `cd_forget -> list_del corruption -> kernel BUG at lib/list_debug.c:61!`, resulting in an instant kernel panic and recovery reboot.

DroidHID completely resolves this:
- No file descriptors are retained in idle state.
- Reports are written atomically on-demand (`FileOutputStream(file).use { ... }`).
- Cable removal triggers safe UI badge updates with zero unhandled device unbind collisions.

---

## Touchpad Gesture Guide

| Gesture | Action Executed | Target Host Result |
| :--- | :--- | :--- |
| **1-Finger Drag** | Relative pointer movement | Smooth cursor tracking |
| **1-Finger Tap** | Left mouse button click | Select / Activate |
| **1-Finger Double Tap + Drag** | Left mouse button hold | Drag and drop / Text selection |
| **Right-Edge Slide** | Vertical relative mouse wheel | Vertical scrolling |
| **2-Finger Drag (Up/Down)** | Vertical scroll wheel | Page scrolling |
| **2-Finger Tap** | Right mouse button click | Context menu |
| **3-Finger Tap** | Middle mouse button click | Open in new tab / Auto-scroll |
| **3-Finger Swipe Up** | Windows Key + Tab | Task View / Mission Control |
| **3-Finger Swipe Down** | Windows Key + D | Minimize all / Show Desktop |
| **3-Finger Swipe Left / Right** | Alt + Shift + Tab / Alt + Tab | Switch active application |

---

## Supported Keyboard Layouts

- Turkish Q (`tr_q`) - Full Turkish character layout with accurate AltGr and punctuation mapping
- Turkish F (`tr_f`) - Ergonomic Turkish national standard layout
- Azerbaijani (`az`) - Latin Azerbaijani layout
- English US (`en_us`) - Standard ANSI layout
- English UK (`en_uk`) - Standard ISO layout
- German (`de`) - QWERTZ layout with umlauts
- French (`fr`) - AZERTY layout
- Spanish (`es`) - Spanish layout with accented characters
- Russian (`ru`) - Cyrillic layout

---

## Requirements

1. **Android Version:** Android 7.0 (Nougat, API 24) or higher.
2. **Root Solution:** Magisk (v24+), KernelSU, or APatch.
3. **Kernel Support:** Linux kernel with `CONFIG_USB_CONFIGFS_F_HID=y` (enabled by default on virtually all modern Android devices).
4. **USB Connection:** A functional USB data cable (charge-only cables are not supported).

---

## Installation

### Method A: Pre-Built APK (Recommended)
1. Download the latest `DroidHID-v1.0.apk` from the [Releases](https://github.com/0xsudonotfound/DroidHID/releases) page.
2. Install via ADB or your device's package installer:
   ```bash
   adb install -r DroidHID-v1.0.apk
   ```
3. Launch DroidHID and grant Superuser access when requested.
4. Tap the **USB: Bagli Degil** badge in the top bar to open the diagnostic dialog.
5. Tap **ConfigFS Baslat** to initialize the `/dev/hidg*` character device nodes.
6. Connect your phone to your computer via USB and begin controlling.

### Method B: Build from Source
```bash
# Clone the repository
git clone https://github.com/0xsudonotfound/DroidHID.git
cd DroidHID

# Build optimized release APK
./gradlew assembleRelease

# Install directly to attached device
adb install -r app/build/outputs/apk/release/app-release.apk
```

---

## Türkçe Özet ve Kılavuz

DroidHID, root erişimine sahip Android cihazınızı USB kablosu üzerinden bilgisayarınıza doğrudan bir donanım klavyesi, faresi ve medya kumandası olarak bağlar.

- **Sürücüsüz Çalışma:** Windows, Linux, macOS, Android tabletler ve BIOS ekranlarında ek sürücü veya istemciye ihtiyaç duymadan doğrudan çalışır.
- **Kablo Çıkarma Güvenliği:** Özel atomik yazma mimarisi sayesinde USB kablosunu telefon çalışırken dilediğiniz zaman söküp takabilirsiniz; cihaz asla donmaz veya recovery moduna düşmez.
- **Çoklu Dil Desteği:** Türkçe, Azerbaycan Türkçesi, İngilizce, Rusça, İspanyolca, Almanca ve Fransızca dilleri arasında uygulama içinden anında geçiş.
- **Çoklu Dokunmatik Touchpad:** Tek parmak imleç, sağ kenar kaydırma, iki parmak tekerlek/sağ tık, üç parmak masaüstü ve pencere değiştirme kısayolları.
- **Türkçe Q ve F Desteği:** Türkçe karakterler (Ö, Ç, Ğ, Ü, Ş, İ, I) ve AltGr kombinasyonları tam uyumludur.
- **Fn Medya Tuşları:** Ses açma/kapama, sessize alma, parça durdurma ve parça geçiş kontrolleri.

---

## License

This project is licensed under the GNU GENERAL PUBLIC LICENSE Version 3. See the [LICENSE](LICENSE) file for full details.
