package com.aksessetara.controller;

import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.util.Duration;

/**
 * Controller for the Phase 1 foundation validation screen (welcome.fxml).
 */
public class WelcomeController {

    @FXML
    private Label statusMessageLabel;

    @FXML
    private Button verifyButton;

    @FXML
    private ProgressIndicator loadingIndicator;

    @FXML
    private void handleVerifyInteraction() {
        setLoadingState(true);

        PauseTransition transition = new PauseTransition(Duration.millis(450));
        transition.setOnFinished(event -> {
            setLoadingState(false);
            if (statusMessageLabel != null) {
                statusMessageLabel.setText(
                        "✓  Interaksi UI, fokus keyboard, dan transisi JavaFX 21 berjalan normal.");
            }
        });
        transition.play();
    }

    private void setLoadingState(boolean loading) {
        if (loadingIndicator != null) {
            loadingIndicator.setVisible(loading);
            loadingIndicator.setManaged(loading);
        }
        if (verifyButton != null) {
            verifyButton.setDisable(loading);
            verifyButton.setText(loading ? "Memverifikasi…" : "Uji Interaksi UI");
        }
    }
}
