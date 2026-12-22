package com.aksessetara.controller;

import com.aksessetara.config.AppContext;
import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.util.AsyncUiRunner;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * Controller for 01-Register: registers a Member and immediately auto-logs in to the Dashboard.
 */
public class RegisterController {

    @FXML
    private VBox heroCopyBox;

    @FXML
    private StackPane heroIllustrationBox;

    @FXML
    private VBox formContainer;

    @FXML
    private HBox passwordContainer;

    @FXML
    private TextField fullNameField;

    @FXML
    private TextField emailField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private TextField visiblePasswordField;

    @FXML
    private Button togglePasswordButton;

    @FXML
    private ComboBox<AccessibilityPreference> preferenceCombo;

    @FXML
    private HBox errorBanner;

    @FXML
    private Label errorLabel;

    @FXML
    private Button registerButton;

    @FXML
    private ProgressIndicator loadingSpinner;

    private boolean passwordVisible;

    @FXML
    private void initialize() {
        preferenceCombo.setItems(FXCollections.observableArrayList(AccessibilityPreference.values()));
        preferenceCombo.getSelectionModel().select(AccessibilityPreference.WHEELCHAIR);

        visiblePasswordField.textProperty().bindBidirectional(passwordField.textProperty());
        togglePasswordButton.setAccessibleText("Tampilkan kata sandi");
        bindPasswordFocusRing();
        playEntranceAnimation();
    }

    private void bindPasswordFocusRing() {
        if (passwordContainer == null) {
            return;
        }
        Runnable syncFocus = () -> {
            boolean focused = passwordField.isFocused() || visiblePasswordField.isFocused();
            if (focused) {
                if (!passwordContainer.getStyleClass().contains("password-container-focused")) {
                    passwordContainer.getStyleClass().add("password-container-focused");
                }
            } else {
                passwordContainer.getStyleClass().remove("password-container-focused");
            }
        };
        passwordField.focusedProperty().addListener((obs, o, n) -> syncFocus.run());
        visiblePasswordField.focusedProperty().addListener((obs, o, n) -> syncFocus.run());
    }

    private void playEntranceAnimation() {
        if (AppContext.getInstance().getDisplayAccessibilityManager().isReduceMotion()) {
            return;
        }
        animateSlideFade(heroCopyBox, 12.0, 320, 0);
        animateSlideFade(heroIllustrationBox, 16.0, 380, 60);
        animateSlideFade(formContainer, 14.0, 340, 40);
    }

    private static void animateSlideFade(Node node, double offsetY, int durationMs, int delayMs) {
        if (node == null) {
            return;
        }
        Interpolator easeOut = Interpolator.SPLINE(0.22, 1.0, 0.36, 1.0);
        node.setOpacity(0.0);
        node.setTranslateY(offsetY);

        FadeTransition fade = new FadeTransition(Duration.millis(durationMs), node);
        fade.setFromValue(0.0);
        fade.setToValue(1.0);
        fade.setInterpolator(easeOut);

        TranslateTransition slide = new TranslateTransition(Duration.millis(durationMs), node);
        slide.setFromY(offsetY);
        slide.setToY(0.0);
        slide.setInterpolator(easeOut);

        ParallelTransition anim = new ParallelTransition(fade, slide);
        anim.setDelay(Duration.millis(delayMs));
        anim.play();
    }

    @FXML
    private void handleTogglePassword() {
        passwordVisible = !passwordVisible;
        visiblePasswordField.setVisible(passwordVisible);
        visiblePasswordField.setManaged(passwordVisible);
        passwordField.setVisible(!passwordVisible);
        passwordField.setManaged(!passwordVisible);
        togglePasswordButton.setText(passwordVisible ? "◎" : "◉");
        togglePasswordButton.setAccessibleText(passwordVisible ? "Sembunyikan kata sandi" : "Tampilkan kata sandi");
    }

    @FXML
    private void handleRegister() {
        clearError();
        setLoading(true);

        String fullName = fullNameField.getText();
        String email = emailField.getText();
        String password = passwordField.getText();
        AccessibilityPreference preference = preferenceCombo.getValue();

        AppContext context = AppContext.getInstance();
        context.getAuthService()
                .registerAsync(fullName, email, password, preference)
                .whenComplete((session, error) -> AsyncUiRunner.runOnUi(() -> {
                    setLoading(false);
                    if (error != null) {
                        Throwable cause = error.getCause() != null ? error.getCause() : error;
                        showError(cause.getMessage() != null ? cause.getMessage() : "Registrasi gagal.");
                        return;
                    }
                    context.getNavigator().showDashboard();
                }));
    }

    @FXML
    private void handleGoToLogin() {
        AppContext.getInstance().getNavigator().showLogin();
    }

    private void showError(String message) {
        errorLabel.setText("×  " + message);
        errorBanner.setVisible(true);
        errorBanner.setManaged(true);
        if (!AppContext.getInstance().getDisplayAccessibilityManager().isReduceMotion()) {
            animateSlideFade(errorBanner, 6.0, 200, 0);
        }
    }

    private void clearError() {
        errorBanner.setVisible(false);
        errorBanner.setManaged(false);
        errorLabel.setText("");
    }

    private void setLoading(boolean loading) {
        loadingSpinner.setVisible(loading);
        loadingSpinner.setManaged(loading);
        registerButton.setDisable(loading);
        registerButton.setText(loading ? "Menyimpan sesi…" : "Daftar & Langsung Masuk");
    }
}
