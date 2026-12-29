package com.hos.games.fundmanager.ui.board

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.runtime.Composable

object HapticsHelper {
    private const val PREFS = "fund_manager_haptics_prefs"
    private const val KEY_VIBRATION_ENABLED = "vibration_enabled"

    fun isReducedMotionEnabled(context: Context): Boolean = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    }.getOrDefault(false)

    fun isVibrationEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_VIBRATION_ENABLED, true)) return false
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        return am?.ringerMode != AudioManager.RINGER_MODE_SILENT
    }

    fun isVibrationPrefOn(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_VIBRATION_ENABLED, true)

    fun setVibrationPref(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_VIBRATION_ENABLED, enabled)
            .apply()
        if (!enabled) cancel(context)
    }

    @Suppress("DEPRECATION")
    private fun vibrator(context: Context): Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    fun vibrateOneShot(context: Context, durationMs: Long) {
        if (!isVibrationEnabled(context)) return
        runCatching {
            val v = vibrator(context) ?: return
            v.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    fun vibrateWaveform(context: Context, timings: LongArray) {
        if (!isVibrationEnabled(context)) return
        runCatching {
            val v = vibrator(context) ?: return
            v.vibrate(VibrationEffect.createWaveform(timings, -1))
        }
    }

    fun cancel(context: Context) {
        runCatching { vibrator(context)?.cancel() }
    }
}

@Composable
fun StagedRevealCard(
    visible: Boolean,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)) +
            slideInVertically(animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)) { 24 }
    ) {
        content()
    }
}
