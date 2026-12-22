package com.aksessetara.navigation;

import com.aksessetara.config.AppConfig;
import com.aksessetara.service.DisplayAccessibilityManager;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.net.URL;

/**
 * Handles top-level scene transitions with smooth fade motion matching Figma Smart Animate.
 */
public class ViewNavigator {

    public static final String VIEW_REGISTER = "/fxml/register.fxml";
    public static final String VIEW_LOGIN = "/fxml/login.fxml";
    public static final String VIEW_MAIN_SHELL = "/fxml/main-shell.fxml";
    private static final String THEME_CSS = "/css/theme.css";

    private final Stage stage;
    private Scene scene;
    private DisplayAccessibilityManager displayAccessibilityManager;

    public ViewNavigator(Stage stage) {
        this.stage = stage;
    }

    public void setDisplayAccessibilityManager(DisplayAccessibilityManager manager) {
        this.displayAccessibilityManager = manager;
        if (manager != null && scene != null) {
            manager.applyToScene(scene);
        }
    }

    public void refreshAccessibilityStyles() {
        if (displayAccessibilityManager != null && scene != null) {
            displayAccessibilityManager.applyToScene(scene);
        }
    }

    public void showRegister() {
        navigateTo(VIEW_REGISTER);
    }

    public void showLogin() {
        navigateTo(VIEW_LOGIN);
    }

    public void showDashboard() {
        navigateTo(VIEW_MAIN_SHELL);
    }

    private void navigateTo(String fxmlPath) {
        URL fxmlUrl = getClass().getResource(fxmlPath);
        if (fxmlUrl == null) {
            throw new IllegalStateException("FXML view not found: " + fxmlPath);
        }

        try {
            FXMLLoader loader = new FXMLLoader(fxmlUrl);
            Parent root = loader.load();

            if (scene == null) {
                scene = new Scene(root, AppConfig.DEFAULT_WIDTH, AppConfig.DEFAULT_HEIGHT);
                URL cssUrl = getClass().getResource(THEME_CSS);
                if (cssUrl != null) {
                    scene.getStylesheets().add(cssUrl.toExternalForm());
                }
                stage.setScene(scene);
            } else {
                scene.setRoot(root);
            }

            if (displayAccessibilityManager != null) {
                displayAccessibilityManager.applyToRoot(root);
            }

            if (displayAccessibilityManager != null && displayAccessibilityManager.isReduceMotion()) {
                root.setOpacity(1.0);
            } else {
                root.setOpacity(0.0);
                FadeTransition fade = new FadeTransition(Duration.millis(260), root);
                fade.setFromValue(0.0);
                fade.setToValue(1.0);
                fade.setInterpolator(Interpolator.SPLINE(0.22, 1.0, 0.36, 1.0));
                fade.play();
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load FXML view: " + fxmlPath, e);
        }
    }
}
