package com.aksessetara.service;

import javafx.scene.Parent;
import javafx.scene.Scene;

import java.util.List;
import java.util.prefs.Preferences;

/**
 * Persists and applies global WCAG display accessibility preferences:
 * text scaling (100/125/150%), high-contrast theme, and reduced-motion mode.
 */
public class DisplayAccessibilityManager {

    public static final int SCALE_STANDARD = 100;
    public static final int SCALE_LARGE = 125;
    public static final int SCALE_XLARGE = 150;

    private static final String DEFAULT_NODE = "com/aksessetara/display";
    private static final String KEY_TEXT_SCALE = "text_scale";
    private static final String KEY_HIGH_CONTRAST = "high_contrast";
    private static final String KEY_REDUCE_MOTION = "reduce_motion";

    private static final List<String> SCALE_CLASSES = List.of(
            "text-scale-100", "text-scale-125", "text-scale-150"
    );

    private final Preferences preferences;
    private int textScale;
    private boolean highContrast;
    private boolean reduceMotion;

    public DisplayAccessibilityManager() {
        this(Preferences.userRoot().node(DEFAULT_NODE));
    }

    public DisplayAccessibilityManager(Preferences preferences) {
        this.preferences = preferences;
        this.textScale = normalizeScale(preferences.getInt(KEY_TEXT_SCALE, SCALE_STANDARD));
        this.highContrast = preferences.getBoolean(KEY_HIGH_CONTRAST, false);
        this.reduceMotion = preferences.getBoolean(KEY_REDUCE_MOTION, false);
    }

    public synchronized int getTextScale() {
        return textScale;
    }

    public synchronized boolean isHighContrast() {
        return highContrast;
    }

    public synchronized boolean isReduceMotion() {
        return reduceMotion;
    }

    public synchronized void updateSettings(int textScale, boolean highContrast, boolean reduceMotion) {
        this.textScale = normalizeScale(textScale);
        this.highContrast = highContrast;
        this.reduceMotion = reduceMotion;
        preferences.putInt(KEY_TEXT_SCALE, this.textScale);
        preferences.putBoolean(KEY_HIGH_CONTRAST, this.highContrast);
        preferences.putBoolean(KEY_REDUCE_MOTION, this.reduceMotion);
    }

    public void applyToScene(Scene scene) {
        if (scene == null || scene.getRoot() == null) {
            return;
        }
        applyToRoot(scene.getRoot());
    }

    public void applyToRoot(Parent root) {
        if (root == null) {
            return;
        }
        int scale;
        boolean hc;
        synchronized (this) {
            scale = this.textScale;
            hc = this.highContrast;
        }
        root.getStyleClass().removeAll(SCALE_CLASSES);
        root.getStyleClass().add("text-scale-" + scale);
        root.getStyleClass().remove("high-contrast");
        if (hc) {
            root.getStyleClass().add("high-contrast");
        }
    }

    public static int normalizeScale(int raw) {
        if (raw >= 140) {
            return SCALE_XLARGE;
        }
        if (raw >= 115) {
            return SCALE_LARGE;
        }
        return SCALE_STANDARD;
    }
}
