package com.aksessetara.navigation;

import com.aksessetara.config.AppConfig;
import javafx.animation.FadeTransition;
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
    public static final String VIEW_SESSION_HOME = "/fxml/session-home.fxml";
    private static final String THEME_CSS = "/css/theme.css";

    private final Stage stage;
    private Scene scene;

    public ViewNavigator(Stage stage) {
        this.stage = stage;
    }

    public void showRegister() {
        navigateTo(VIEW_REGISTER);
    }

    public void showLogin() {
        navigateTo(VIEW_LOGIN);
    }

    public void showDashboard() {
        navigateTo(VIEW_SESSION_HOME);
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

            root.setOpacity(0.0);
            FadeTransition fade = new FadeTransition(Duration.millis(220), root);
            fade.setFromValue(0.0);
            fade.setToValue(1.0);
            fade.play();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load FXML view: " + fxmlPath, e);
        }
    }
}
