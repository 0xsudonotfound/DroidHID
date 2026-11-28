package com.snf.droidhid.hid

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

enum class KeyboardLanguage(val displayName: String) {
    TURKISH_Q("Türkçe Q"),
    TURKISH_F("Türkçe F"),
    AZERBAIJANI("Azərbaycan (Q)"),
    ENGLISH_US("English (US)"),
    ENGLISH_UK("English (UK)"),
    GERMAN("Deutsch (QWERTZ)"),
    FRENCH("Français (AZERTY)"),
    SPANISH("Español"),
    RUSSIAN("Русский")
}

data class KeyAction(
    val label: String,
    val subLabel: String? = null,
    val altGrLabel: String? = null,
    val fnLabel: String? = null,
    val fnIcon: ImageVector? = null,
    val consumerUsage: Int? = null,
    val modifier: Byte = HidConstants.MOD_NONE,
    val keycode: Byte,
    val isSpecial: Boolean = false,
    val weight: Float = 1f
)

object Keymaps {

    val functionKeys = listOf(
        KeyAction("Esc", keycode = HidConstants.KEY_ESC, isSpecial = true),
        KeyAction("F1", fnLabel = "Sessiz", fnIcon = Icons.AutoMirrored.Filled.VolumeOff, consumerUsage = 0x00E2, keycode = HidConstants.KEY_F1),
        KeyAction("F2", fnLabel = "Ses -", fnIcon = Icons.AutoMirrored.Filled.VolumeDown, consumerUsage = 0x00EA, keycode = HidConstants.KEY_F2),
        KeyAction("F3", fnLabel = "Ses +", fnIcon = Icons.AutoMirrored.Filled.VolumeUp, consumerUsage = 0x00E9, keycode = HidConstants.KEY_F3),
        KeyAction("F4", fnLabel = "Geri", fnIcon = Icons.Default.SkipPrevious, consumerUsage = 0x00B6, keycode = HidConstants.KEY_F4),
        KeyAction("F5", fnLabel = "Oynat", fnIcon = Icons.Default.PlayArrow, consumerUsage = 0x00CD, keycode = HidConstants.KEY_F5),
        KeyAction("F6", fnLabel = "İleri", fnIcon = Icons.Default.SkipNext, consumerUsage = 0x00B5, keycode = HidConstants.KEY_F6),
        KeyAction("F7", fnLabel = "Durdur", fnIcon = Icons.Default.Stop, consumerUsage = 0x00B7, keycode = HidConstants.KEY_F7),
        KeyAction("F8", fnLabel = "Prl -", fnIcon = Icons.Default.BrightnessLow, consumerUsage = 0x0070, keycode = HidConstants.KEY_F8),
        KeyAction("F9", fnLabel = "Prl +", fnIcon = Icons.Default.BrightnessHigh, consumerUsage = 0x006F, keycode = HidConstants.KEY_F9),
        KeyAction("F10", fnLabel = "Ara", fnIcon = Icons.Default.Search, consumerUsage = 0x0221, keycode = HidConstants.KEY_F10),
        KeyAction("F11", fnLabel = "F11", keycode = HidConstants.KEY_F11),
        KeyAction("F12", fnLabel = "F12", keycode = HidConstants.KEY_F12)
    )

    val numberRow = listOf(
        KeyAction("1", "!", keycode = HidConstants.KEY_1),
        KeyAction("2", "'", keycode = 0x1F),
        KeyAction("3", "^", keycode = 0x20),
        KeyAction("4", "+", keycode = 0x21),
        KeyAction("5", "%", keycode = 0x22),
        KeyAction("6", "&", keycode = 0x23),
        KeyAction("7", "/", keycode = 0x24),
        KeyAction("8", "(", keycode = 0x25),
        KeyAction("9", ")", keycode = 0x26),
        KeyAction("0", "=", keycode = HidConstants.KEY_0),
        KeyAction("*", "?", keycode = HidConstants.KEY_MINUS),
        KeyAction("-", "_", keycode = HidConstants.KEY_EQUAL),
        KeyAction("⌫", keycode = HidConstants.KEY_BACKSPACE, isSpecial = true, weight = 1.3f),
        KeyAction("Del", keycode = HidConstants.KEY_DELETE, isSpecial = true, weight = 1.1f)
    )

    val turkishQRow1 = listOf(
        KeyAction("Tab", keycode = HidConstants.KEY_TAB, isSpecial = true, weight = 1.2f),
        KeyAction("q", "Q", "@", keycode = 0x14),
        KeyAction("w", "W", keycode = 0x1A),
        KeyAction("e", "E", "€", keycode = 0x08),
        KeyAction("r", "R", keycode = 0x15),
        KeyAction("t", "T", "₺", keycode = 0x17),
        KeyAction("y", "Y", keycode = 0x1C),
        KeyAction("u", "U", keycode = 0x18),
        KeyAction("ı", "I", keycode = 0x0C),
        KeyAction("o", "O", keycode = 0x12),
        KeyAction("p", "P", keycode = 0x13),
        KeyAction("ğ", "Ğ", keycode = HidConstants.KEY_LEFTBRACE),
        KeyAction("ü", "Ü", keycode = HidConstants.KEY_RIGHTBRACE)
    )

    val turkishQRow2 = listOf(
        KeyAction("Caps", keycode = HidConstants.KEY_CAPSLOCK, isSpecial = true, weight = 1.3f),
        KeyAction("a", "A", keycode = 0x04),
        KeyAction("s", "S", keycode = 0x16),
        KeyAction("d", "D", keycode = 0x07),
        KeyAction("f", "F", keycode = 0x09),
        KeyAction("g", "G", keycode = 0x0A),
        KeyAction("h", "H", keycode = 0x0B),
        KeyAction("j", "J", keycode = 0x0D),
        KeyAction("k", "K", keycode = 0x0E),
        KeyAction("l", "L", keycode = 0x0F),
        KeyAction("ş", "Ş", keycode = HidConstants.KEY_SEMICOLON),
        KeyAction("i", "İ", keycode = HidConstants.KEY_APOSTROPHE),
        KeyAction(",", ";", keycode = HidConstants.KEY_BACKSLASH)
    )

    val turkishQRow3 = listOf(
        KeyAction("Shift", keycode = 0, isSpecial = true, weight = 1.5f),
        KeyAction("<", ">", "|", keycode = 0x64),
        KeyAction("z", "Z", keycode = HidConstants.KEY_Z),
        KeyAction("x", "X", keycode = 0x1B),
        KeyAction("c", "C", keycode = 0x06),
        KeyAction("v", "V", keycode = 0x19),
        KeyAction("b", "B", keycode = 0x05),
        KeyAction("n", "N", keycode = 0x11),
        KeyAction("m", "M", keycode = 0x10),
        KeyAction("ö", "Ö", keycode = HidConstants.KEY_COMMA),
        KeyAction("ç", "Ç", keycode = HidConstants.KEY_DOT),
        KeyAction(".", ":", keycode = HidConstants.KEY_SLASH),
        KeyAction("Enter", keycode = HidConstants.KEY_ENTER, isSpecial = true, weight = 1.8f)
    )

    val azerbaijaniRow1 = listOf(
        KeyAction("Tab", keycode = HidConstants.KEY_TAB, isSpecial = true, weight = 1.2f),
        KeyAction("q", "Q", keycode = 0x14),
        KeyAction("ü", "Ü", keycode = 0x1A),
        KeyAction("e", "E", keycode = 0x08),
        KeyAction("r", "R", keycode = 0x15),
        KeyAction("t", "T", keycode = 0x17),
        KeyAction("y", "Y", keycode = 0x1C),
        KeyAction("u", "U", keycode = 0x18),
        KeyAction("i", "İ", keycode = 0x0C),
        KeyAction("o", "O", keycode = 0x12),
        KeyAction("p", "P", keycode = 0x13),
        KeyAction("ö", "Ö", keycode = HidConstants.KEY_LEFTBRACE),
        KeyAction("ğ", "Ğ", keycode = HidConstants.KEY_RIGHTBRACE)
    )

    val azerbaijaniRow2 = listOf(
        KeyAction("Caps", keycode = HidConstants.KEY_CAPSLOCK, isSpecial = true, weight = 1.3f),
        KeyAction("a", "A", keycode = 0x04),
        KeyAction("s", "S", keycode = 0x16),
        KeyAction("d", "D", keycode = 0x07),
        KeyAction("f", "F", keycode = 0x09),
        KeyAction("g", "G", keycode = 0x0A),
        KeyAction("h", "H", keycode = 0x0B),
        KeyAction("j", "J", keycode = 0x0D),
        KeyAction("k", "K", keycode = 0x0E),
        KeyAction("l", "L", keycode = 0x0F),
        KeyAction("ı", "I", keycode = HidConstants.KEY_SEMICOLON),
        KeyAction("ə", "Ə", keycode = HidConstants.KEY_APOSTROPHE)
    )

    val azerbaijaniRow3 = listOf(
        KeyAction("Shift", keycode = 0, isSpecial = true, weight = 1.5f),
        KeyAction("z", "Z", keycode = HidConstants.KEY_Z),
        KeyAction("x", "X", keycode = 0x1B),
        KeyAction("c", "C", keycode = 0x06),
        KeyAction("v", "V", keycode = 0x19),
        KeyAction("b", "B", keycode = 0x05),
        KeyAction("n", "N", keycode = 0x11),
        KeyAction("m", "M", keycode = 0x10),
        KeyAction("ç", "Ç", keycode = HidConstants.KEY_COMMA),
        KeyAction("ş", "Ş", keycode = HidConstants.KEY_DOT),
        KeyAction(".", ":", keycode = 0x37),
        KeyAction("Enter", keycode = HidConstants.KEY_ENTER, isSpecial = true, weight = 1.8f)
    )

    val turkishFRow1 = listOf(
        KeyAction("Tab", keycode = HidConstants.KEY_TAB, isSpecial = true, weight = 1.2f),
        KeyAction("f", "F", keycode = 0x09),
        KeyAction("g", "G", keycode = 0x0A),
        KeyAction("ğ", "Ğ", keycode = HidConstants.KEY_LEFTBRACE),
        KeyAction("ı", "I", keycode = 0x0C),
        KeyAction("o", "O", keycode = 0x12),
        KeyAction("d", "D", keycode = 0x07),
        KeyAction("r", "R", keycode = 0x15),
        KeyAction("n", "N", keycode = 0x11),
        KeyAction("h", "H", keycode = 0x0B),
        KeyAction("p", "P", keycode = 0x13),
        KeyAction("q", "Q", keycode = 0x14),
        KeyAction("w", "W", keycode = 0x1A)
    )

    val turkishFRow2 = listOf(
        KeyAction("Caps", keycode = HidConstants.KEY_CAPSLOCK, isSpecial = true, weight = 1.3f),
        KeyAction("u", "U", keycode = 0x18),
        KeyAction("i", "İ", keycode = HidConstants.KEY_APOSTROPHE),
        KeyAction("e", "E", keycode = 0x08),
        KeyAction("a", "A", keycode = 0x04),
        KeyAction("ü", "Ü", keycode = HidConstants.KEY_RIGHTBRACE),
        KeyAction("t", "T", keycode = 0x17),
        KeyAction("k", "K", keycode = 0x0E),
        KeyAction("m", "M", keycode = 0x10),
        KeyAction("l", "L", keycode = 0x0F),
        KeyAction("y", "Y", keycode = 0x1C),
        KeyAction("ş", "Ş", keycode = HidConstants.KEY_SEMICOLON),
        KeyAction("x", "X", keycode = 0x1B)
    )

    val turkishFRow3 = listOf(
        KeyAction("Shift", keycode = 0, isSpecial = true, weight = 1.5f),
        KeyAction("j", "J", keycode = 0x0D),
        KeyAction("ö", "Ö", keycode = HidConstants.KEY_DOT),
        KeyAction("v", "V", keycode = 0x19),
        KeyAction("c", "C", keycode = 0x06),
        KeyAction("ç", "Ç", keycode = HidConstants.KEY_SLASH),
        KeyAction("z", "Z", keycode = HidConstants.KEY_Z),
        KeyAction("s", "S", keycode = 0x16),
        KeyAction("b", "B", keycode = 0x05),
        KeyAction(".", ":", keycode = 0x37),
        KeyAction(",", ";", keycode = HidConstants.KEY_COMMA),
        KeyAction("Enter", keycode = HidConstants.KEY_ENTER, isSpecial = true, weight = 1.8f)
    )

    val englishUSRow1 = listOf(
        KeyAction("Tab", keycode = HidConstants.KEY_TAB, isSpecial = true, weight = 1.2f),
        KeyAction("q", "Q", keycode = 0x14),
        KeyAction("w", "W", keycode = 0x1A),
        KeyAction("e", "E", keycode = 0x08),
        KeyAction("r", "R", keycode = 0x15),
        KeyAction("t", "T", keycode = 0x17),
        KeyAction("y", "Y", keycode = 0x1C),
        KeyAction("u", "U", keycode = 0x18),
        KeyAction("i", "I", keycode = 0x0C),
        KeyAction("o", "O", keycode = 0x12),
        KeyAction("p", "P", keycode = 0x13),
        KeyAction("[", "{", keycode = HidConstants.KEY_LEFTBRACE),
        KeyAction("]", "}", keycode = HidConstants.KEY_RIGHTBRACE)
    )

    val englishUSRow2 = listOf(
        KeyAction("Caps", keycode = HidConstants.KEY_CAPSLOCK, isSpecial = true, weight = 1.3f),
        KeyAction("a", "A", keycode = 0x04),
        KeyAction("s", "S", keycode = 0x16),
        KeyAction("d", "D", keycode = 0x07),
        KeyAction("f", "F", keycode = 0x09),
        KeyAction("g", "G", keycode = 0x0A),
        KeyAction("h", "H", keycode = 0x0B),
        KeyAction("j", "J", keycode = 0x0D),
        KeyAction("k", "K", keycode = 0x0E),
        KeyAction("l", "L", keycode = 0x0F),
        KeyAction(";", ":", keycode = HidConstants.KEY_SEMICOLON),
        KeyAction("'", "\"", keycode = HidConstants.KEY_APOSTROPHE),
        KeyAction("\\", "|", keycode = HidConstants.KEY_BACKSLASH)
    )

    val englishUSRow3 = listOf(
        KeyAction("Shift", keycode = 0, isSpecial = true, weight = 1.5f),
        KeyAction("z", "Z", keycode = HidConstants.KEY_Z),
        KeyAction("x", "X", keycode = 0x1B),
        KeyAction("c", "C", keycode = 0x06),
        KeyAction("v", "V", keycode = 0x19),
        KeyAction("b", "B", keycode = 0x05),
        KeyAction("n", "N", keycode = 0x11),
        KeyAction("m", "M", keycode = 0x10),
        KeyAction(",", "<", keycode = HidConstants.KEY_COMMA),
        KeyAction(".", ">", keycode = HidConstants.KEY_DOT),
        KeyAction("/", "?", keycode = HidConstants.KEY_SLASH),
        KeyAction("Enter", keycode = HidConstants.KEY_ENTER, isSpecial = true, weight = 1.8f)
    )

    val bottomRow = listOf(
        KeyAction("Ctrl", keycode = 0, isSpecial = true, weight = 1.1f),
        KeyAction("Win", keycode = 0, isSpecial = true, weight = 1.1f),
        KeyAction("Alt", keycode = 0, isSpecial = true, weight = 1.1f),
        KeyAction("Space", keycode = HidConstants.KEY_SPACE, weight = 3.6f),
        KeyAction("AltGr", keycode = 0, isSpecial = true, weight = 1.2f),
        KeyAction("Fn", keycode = 0, isSpecial = true, weight = 1.0f),
        KeyAction("←", keycode = HidConstants.KEY_LEFT, weight = 0.9f),
        KeyAction("↑", keycode = HidConstants.KEY_UP, weight = 0.9f),
        KeyAction("↓", keycode = HidConstants.KEY_DOWN, weight = 0.9f),
        KeyAction("→", keycode = HidConstants.KEY_RIGHT, weight = 0.9f)
    )

    fun getRows(lang: KeyboardLanguage): Triple<List<KeyAction>, List<KeyAction>, List<KeyAction>> {
        return when (lang) {
            KeyboardLanguage.TURKISH_Q -> Triple(turkishQRow1, turkishQRow2, turkishQRow3)
            KeyboardLanguage.TURKISH_F -> Triple(turkishFRow1, turkishFRow2, turkishFRow3)
            KeyboardLanguage.AZERBAIJANI -> Triple(azerbaijaniRow1, azerbaijaniRow2, azerbaijaniRow3)
            KeyboardLanguage.ENGLISH_US, KeyboardLanguage.ENGLISH_UK,
            KeyboardLanguage.GERMAN, KeyboardLanguage.FRENCH,
            KeyboardLanguage.SPANISH, KeyboardLanguage.RUSSIAN -> Triple(englishUSRow1, englishUSRow2, englishUSRow3)
        }
    }
}
