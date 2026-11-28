package com.example.ui.util

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Triggers a light, system-respecting tactile confirmation vibration without requiring VIBRATE permission.
 */
fun triggerConfirmationHaptic(view: View) {
    val feedbackConstant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        HapticFeedbackConstants.CONFIRM
    } else {
        HapticFeedbackConstants.KEYBOARD_TAP
    }
    view.performHapticFeedback(feedbackConstant)
}
