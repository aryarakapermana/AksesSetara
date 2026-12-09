package com.aksessetara;

import com.aksessetara.config.AppConfig;
import com.aksessetara.config.AppContext;
import com.aksessetara.navigation.ViewNavigator;
import javafx.application.Application;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.InputStream;

/**
 * Main JavaFX 21 application entry point for AksesSetara with One-Time Login session restoration.
 */
public class App extends Application {

    private static final String LOGO_MARK_PATH = "/images/logo-mark.png";

    @Override
    public void start(Stage primaryStage) {
        ViewNavigator navigator = new ViewNavigator(primaryStage);
        AppContext.initialize(navigator);

        loadWindowIcon(primaryStage);
        primaryStage.setTitle(AppConfig.APP_NAME);
        primaryStage.setMinWidth(AppConfig.MIN_WIDTH);
        primaryStage.setMinHeight(AppConfig.MIN_HEIGHT);

        if (AppContext.getInstance().getAuthService().restoreSession().isPresent()) {
            // Keep startup instantaneous while silently refreshing expired cloud tokens in background
            AppContext.getInstance().getAuthService().refreshSessionAsync();
            navigator.showDashboard();
        } else {
            navigator.showRegister();
        }
        primaryStage.show();
    }

    private void loadWindowIcon(Stage stage) {
        try (InputStream iconStream = getClass().getResourceAsStream(LOGO_MARK_PATH)) {
            if (iconStream != null) {
                stage.getIcons().add(new Image(iconStream));
            }
        } catch (IOException ignored) {
            // Non-fatal: window launches with default OS icon if logo fails to load
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
