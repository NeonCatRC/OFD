package ru.neoncatrc.ofd.system;

import android.os.Build;
import android.view.HapticFeedbackConstants;
import android.view.View;

/**
 * Haptic feedback of Flyme widgets. Flyme phones with the firmware's haptic motor flag take Flyme's
 * own effect ids through {@link View#performHapticFeedback}; elsewhere the nearest standard effect
 * is used, so no VIBRATE permission is needed.
 */
public final class FlymeHaptics {
    /** Flyme's "slide horizontal" effect: a switch flipping. */
    public static final int SLIDE_HORIZONTAL = 31022;
    /** Flyme's long-press effect: a list row long-pressed. */
    public static final int LONG_PRESS = 30900;

    private static Boolean sMotor;
    private static Boolean sQcomVibrate;

    private FlymeHaptics() {}

    /** True on Flyme firmwares that declare their haptic motor (flyme.config.FlymeFeature). */
    public static boolean hasFlymeMotor() {
        if (sMotor == null) sMotor = flymeFeature("SHELL_HAPTICFEEDBACK_MOTOR");
        return sMotor;
    }

    /** True on Flyme firmwares with the haptic motor or Qualcomm's vibration: Flyme lists then take Flyme's effects. */
    public static boolean hasFlymeVibration() {
        if (sQcomVibrate == null) sQcomVibrate = flymeFeature("USE_QCOM_VIBRATE");
        return hasFlymeMotor() || sQcomVibrate;
    }

    private static boolean flymeFeature(String field) {
        try {
            return Class.forName("flyme.config.FlymeFeature").getField(field).getBoolean(null);
        } catch (Throwable ignored) {
            return false; // not Flyme, or the field is closed to apps
        }
    }

    /** A list row was long-pressed and the long press was taken. */
    public static void longPress(View view) {
        view.performHapticFeedback(hasFlymeVibration() ? LONG_PRESS : HapticFeedbackConstants.LONG_PRESS);
    }

    /** A switch changed its state. */
    public static void toggle(View view, boolean on) {
        if (hasFlymeMotor()) {
            view.performHapticFeedback(SLIDE_HORIZONTAL);
        } else if (Build.VERSION.SDK_INT >= 34) {
            view.performHapticFeedback(on ? HapticFeedbackConstants.TOGGLE_ON : HapticFeedbackConstants.TOGGLE_OFF);
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        }
    }
}
