package com.aksessetara.util;

import com.aksessetara.config.AppContext;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.HBox;
import javafx.util.Duration;

/**
 * Shared UI polish helpers for authentication screens (focus rings & reduced-motion-aware entrance animations).
 */
public final class AuthUiHelper {

    private static final Interpolator EASE_OUT = Interpolator.SPLINE(0.22, 1.0, 0.36, 1.0);

    private AuthUiHelper() {
    }

    public static void bindPasswordFocusRing(HBox container, TextInputControl primary, TextInputControl secondary) {
        if (container == null || primary == null || secondary == null) {
            return;
        }
        Runnable syncFocus = () -> {
            boolean focused = primary.isFocused() || secondary.isFocused();
            if (focused) {
                if (!container.getStyleClass().contains("password-container-focused")) {
                    container.getStyleClass().add("password-container-focused");
                }
            } else {
                container.getStyleClass().remove("password-container-focused");
            }
        };
        primary.focusedProperty().addListener((obs, o, n) -> syncFocus.run());
        secondary.focusedProperty().addListener((obs, o, n) -> syncFocus.run());
    }

    public static void playAuthEntrance(Node heroCopy, Node heroIllustration, Node formContainer) {
        if (AppContext.getInstance().getDisplayAccessibilityManager().isReduceMotion()) {
            return;
        }
        animateSlideFade(heroCopy, 12.0, 320, 0);
        animateSlideFade(heroIllustration, 16.0, 380, 60);
        animateSlideFade(formContainer, 14.0, 340, 40);
    }

    public static void animateErrorBannerIfAllowed(Node errorBanner) {
        if (errorBanner == null || AppContext.getInstance().getDisplayAccessibilityManager().isReduceMotion()) {
            return;
        }
        animateSlideFade(errorBanner, 6.0, 200, 0);
    }

    public static void animateSlideFade(Node node, double offsetY, int durationMs, int delayMs) {
        if (node == null) {
            return;
        }
        node.setOpacity(0.0);
        node.setTranslateY(offsetY);

        FadeTransition fade = new FadeTransition(Duration.millis(durationMs), node);
        fade.setFromValue(0.0);
        fade.setToValue(1.0);
        fade.setInterpolator(EASE_OUT);

        TranslateTransition slide = new TranslateTransition(Duration.millis(durationMs), node);
        slide.setFromY(offsetY);
        slide.setToY(0.0);
        slide.setInterpolator(EASE_OUT);

        ParallelTransition anim = new ParallelTransition(fade, slide);
        anim.setDelay(Duration.millis(delayMs));
        anim.play();
    }
}
