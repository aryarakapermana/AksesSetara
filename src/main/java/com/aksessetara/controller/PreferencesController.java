package com.aksessetara.controller;

import com.aksessetara.config.AppContext;
import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.enums.AssistanceStatus;
import com.aksessetara.model.User;
import com.aksessetara.service.PreferenceService;
import com.aksessetara.util.AsyncUiRunner;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.layout.HBox;

/**
 * Controller for 07-Accessibility-Preferences: configures user accessibility profile and opt-in map presence.
 */
public class PreferencesController {

    @FXML
    private RadioButton wheelchairRadio;

    @FXML
    private RadioButton lowVisionRadio;

    @FXML
    private RadioButton hearingRadio;

    @FXML
    private RadioButton companionRadio;

    @FXML
    private CheckBox sharePresenceCheck;

    @FXML
    private CheckBox needsAssistanceCheck;

    @FXML
    private HBox confirmationBanner;

    @FXML
    private Label confirmationLabel;

    @FXML
    private Button saveButton;

    private PreferenceService preferenceService;

    @FXML
    private void initialize() {
        AppContext context = AppContext.getInstance();
        this.preferenceService = context.getPreferenceService();

        context.getAuthService().getCurrentSession().ifPresent(session -> {
            User user = session.getUser();
            if (user == null) {
                return;
            }
            AccessibilityPreference pref = user.getAccessibilityPreference() != null
                    ? user.getAccessibilityPreference()
                    : AccessibilityPreference.WHEELCHAIR;
            switch (pref) {
                case LOW_VISION -> lowVisionRadio.setSelected(true);
                case HEARING -> hearingRadio.setSelected(true);
                case COMPANION -> companionRadio.setSelected(true);
                default -> wheelchairRadio.setSelected(true);
            }
            sharePresenceCheck.setSelected(user.isSharePresence());
            needsAssistanceCheck.setSelected(user.getAssistanceStatus() == AssistanceStatus.NEEDS_ASSISTANCE);
        });

        needsAssistanceCheck.disableProperty().bind(sharePresenceCheck.selectedProperty().not());
    }

    @FXML
    private void handleSavePreferences() {
        saveButton.setDisable(true);
        AccessibilityPreference selected = AccessibilityPreference.WHEELCHAIR;
        if (lowVisionRadio.isSelected()) selected = AccessibilityPreference.LOW_VISION;
        else if (hearingRadio.isSelected()) selected = AccessibilityPreference.HEARING;
        else if (companionRadio.isSelected()) selected = AccessibilityPreference.COMPANION;

        boolean share = sharePresenceCheck.isSelected();
        boolean needsAssistance = needsAssistanceCheck.isSelected();

        preferenceService.updatePreferencesAsync(selected, share, needsAssistance)
                .whenComplete((updated, error) -> AsyncUiRunner.runOnUi(() -> {
                    saveButton.setDisable(false);
                    confirmationBanner.setVisible(true);
                    confirmationBanner.setManaged(true);
                    confirmationBanner.getStyleClass().removeAll("badge-available", "error-banner");
                    confirmationLabel.getStyleClass().removeAll("body-text", "error-banner-text");
                    if (error != null) {
                        Throwable cause = error.getCause() != null ? error.getCause() : error;
                        confirmationBanner.getStyleClass().add("error-banner");
                        confirmationLabel.getStyleClass().add("error-banner-text");
                        confirmationLabel.setText("×  Gagal menyimpan preferensi: "
                                + (cause.getMessage() != null ? cause.getMessage() : "Kesalahan tidak diketahui."));
                    } else {
                        confirmationBanner.getStyleClass().add("badge-available");
                        confirmationLabel.getStyleClass().add("body-text");
                        confirmationLabel.setText(share
                                ? "✓  Preferensi & titik keberadaan Anda aktif di peta."
                                : "✓  Preferensi tersimpan untuk sesi Anda.");
                    }
                }));
    }
}
