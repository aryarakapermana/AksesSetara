package com.aksessetara.controller;

import com.aksessetara.config.AppContext;
import com.aksessetara.util.AsyncUiRunner;
import com.aksessetara.util.AuthUiHelper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Controller for 02-Login: One-Time Login with persistent session toggle, error banner, and loading state.
 */
public class LoginController {

    @FXML private VBox heroCopyBox;
    @FXML private StackPane heroIllustrationBox;
    @FXML private VBox formContainer;
    @FXML private HBox passwordContainer;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private TextField visiblePasswordField;
    @FXML private Button togglePasswordButton;
    @FXML private CheckBox rememberSessionCheckbox;
    @FXML private HBox errorBanner;
    @FXML private Label errorLabel;
    @FXML private Button loginButton;
    @FXML private ProgressIndicator loadingSpinner;
    @FXML private Hyperlink adminDemoLink;

    private boolean passwordVisible;

    @FXML
    private void initialize() {
        visiblePasswordField.textProperty().bindBidirectional(passwordField.textProperty());
        togglePasswordButton.setAccessibleText("Tampilkan kata sandi");

        // Never expose production admin email shortcut when running in Cloud mode
        boolean showDemoAdmin = !AppContext.getInstance().isCloudMode();
        if (adminDemoLink != null) {
            adminDemoLink.setVisible(showDemoAdmin);
            adminDemoLink.setManaged(showDemoAdmin);
        }

        AuthUiHelper.bindPasswordFocusRing(passwordContainer, passwordField, visiblePasswordField);
        AuthUiHelper.playAuthEntrance(heroCopyBox, heroIllustrationBox, formContainer);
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
    private void handleLogin() {
        clearError();
        setLoading(true);

        String email = emailField.getText();
        String password = passwordField.getText();
        boolean remember = rememberSessionCheckbox.isSelected();

        AppContext context = AppContext.getInstance();
        context.getAuthService()
                .loginAsync(email, password, remember)
                .whenComplete((session, error) -> AsyncUiRunner.runOnUi(() -> {
                    setLoading(false);
                    if (error != null) {
                        Throwable cause = error.getCause() != null ? error.getCause() : error;
                        showError(cause.getMessage() != null ? cause.getMessage() : "Email atau kata sandi tidak sesuai");
                        return;
                    }
                    context.getNavigator().showDashboard();
                }));
    }

    @FXML
    private void handleGoToRegister() {
        AppContext.getInstance().getNavigator().showRegister();
    }

    @FXML
    private void handleFillAdminDemo() {
        if (AppContext.getInstance().isCloudMode()) {
            return;
        }
        clearError();
        emailField.setText("admin@aksessetara.id");
        passwordField.requestFocus();
    }

    private void showError(String message) {
        errorLabel.setText("×  " + message);
        errorBanner.setVisible(true);
        errorBanner.setManaged(true);
        AuthUiHelper.animateErrorBannerIfAllowed(errorBanner);
    }

    private void clearError() {
        errorBanner.setVisible(false);
        errorBanner.setManaged(false);
        errorLabel.setText("");
    }

    private void setLoading(boolean loading) {
        loadingSpinner.setVisible(loading);
        loadingSpinner.setManaged(loading);
        loginButton.setDisable(loading);
        loginButton.setText(loading ? "Memverifikasi sesi…" : "Masuk ke AksesSetara");
    }
}
