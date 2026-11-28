package com.snf.droidhid.util

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log

object HapticHelper {

    private const val TAG = "HapticHelper"
    private var vibrator: Vibrator? = null

    fun init(context: Context) {
        try {
            val appContext = context.applicationContext ?: context
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator ?: @Suppress("DEPRECATION") (appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            Log.i(TAG, "Vibrator ready: ${vibrator != null}, hasVibrator: ${vibrator?.hasVibrator()}")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Vibrator", e)
        }
    }

    fun vibrateKey() {
        val v = vibrator ?: return
        try {
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val attrs = VibrationAttributes.Builder()
                        .setUsage(VibrationAttributes.USAGE_TOUCH)
                        .build()
                    v.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK), attrs)
                } else {
                    val effect = VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                    @Suppress("DEPRECATION")
                    v.vibrate(
                        effect,
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .build()
                    )
                }
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(18)
            }
        } catch (_: Exception) {
            try {
                @Suppress("DEPRECATION")
                v.vibrate(18)
            } catch (_: Exception) {}
        }
    }

    fun vibrateClick() {
        val v = vibrator ?: return
        try {
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val attrs = VibrationAttributes.Builder()
                        .setUsage(VibrationAttributes.USAGE_TOUCH)
                        .build()
                    v.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK), attrs)
                } else {
                    val effect = VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
                    @Suppress("DEPRECATION")
                    v.vibrate(
                        effect,
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .build()
                    )
                }
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(28)
            }
        } catch (_: Exception) {
            try {
                @Suppress("DEPRECATION")
                v.vibrate(28)
            } catch (_: Exception) {}
        }
    }

    fun vibrateGesture() {
        val v = vibrator ?: return
        try {
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val attrs = VibrationAttributes.Builder()
                        .setUsage(VibrationAttributes.USAGE_TOUCH)
                        .build()
                    v.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK), attrs)
                } else {
                    val effect = VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                    @Suppress("DEPRECATION")
                    v.vibrate(
                        effect,
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .build()
                    )
                }
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(14)
            }
        } catch (_: Exception) {
            try {
                @Suppress("DEPRECATION")
                v.vibrate(14)
            } catch (_: Exception) {}
        }
    }
}
