package com.example.ui.theme

import android.content.Context
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

/**
 * Zero-permission tactile feedback profiles powered by Android's View.performHapticFeedback().
 * Requires NO VIBRATE permission in AndroidManifest.xml (100% Google Play Creator Program compliant).
 */
enum class HapticStyle {
    LIGHT_TAP,
    CONFIRM,
    CELEBRATE,
    ERROR
}

object StudioHapticsPrefs {
    private const val PREF_NAME = "pixelforge_haptics_prefs"
    private const val KEY_ENABLED = "haptics_enabled"

    fun isEnabled(context: Context): Boolean {
        return runCatching {
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_ENABLED, true)
        }.getOrDefault(true)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        runCatching {
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_ENABLED, enabled)
                .apply()
        }
    }
}

@Stable
class StudioHapticsController(
    private val viewProvider: () -> View?,
    initialEnabled: Boolean = true,
    private val onPersistEnabled: (Boolean) -> Unit = {}
) {
    var enabled by mutableStateOf(initialEnabled)
        private set

    fun setHapticsEnabled(value: Boolean) {
        enabled = value
        onPersistEnabled(value)
        if (value) {
            trigger(HapticStyle.LIGHT_TAP)
        }
    }

    fun trigger(style: HapticStyle) {
        if (!enabled) return
        val view = viewProvider() ?: return
        val constant = when (style) {
            HapticStyle.LIGHT_TAP -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    HapticFeedbackConstants.TEXT_HANDLE_MOVE
                } else {
                    HapticFeedbackConstants.KEYBOARD_TAP
                }
            }
            HapticStyle.CONFIRM -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.CONFIRM
                } else {
                    HapticFeedbackConstants.VIRTUAL_KEY
                }
            }
            HapticStyle.CELEBRATE -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.CONFIRM
                } else {
                    HapticFeedbackConstants.LONG_PRESS
                }
            }
            HapticStyle.ERROR -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.REJECT
                } else {
                    HapticFeedbackConstants.LONG_PRESS
                }
            }
        }
        runCatching { view.performHapticFeedback(constant) }
    }
}

@Immutable
object NoOpStudioHaptics {
    val controller = StudioHapticsController(viewProvider = { null }, initialEnabled = false)
}

val LocalStudioHaptics = compositionLocalOf<StudioHapticsController> {
    NoOpStudioHaptics.controller
}

@Composable
fun rememberStudioHaptics(): StudioHapticsController {
    val context = LocalContext.current
    val view = LocalView.current
    return remember(context, view) {
        StudioHapticsController(
            viewProvider = { view },
            initialEnabled = StudioHapticsPrefs.isEnabled(context),
            onPersistEnabled = { StudioHapticsPrefs.setEnabled(context, it) }
        )
    }
}
