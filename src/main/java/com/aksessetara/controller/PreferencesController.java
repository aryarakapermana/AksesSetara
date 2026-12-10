package com.aksessetara.controller;

import com.aksessetara.config.AppContext;
import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.enums.AssistanceStatus;
import com.aksessetara.model.User;
import com.aksessetara.service.DisplayAccessibilityManager;
import com.aksessetara.service.PreferenceService;
import com.aksessetara.util.AsyncUiRunner;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.layout.HBox;

/**
 * Controller for 07-Accessibility-Preferences: configures accessibility profile,
 * WCAG display settings (text scale, high contrast, reduced motion), and privacy-hardened location sharing.
 */
public class PreferencesController {

    @FXML private RadioButton wheelchairRadio;
    @FXML private RadioButton lowVisionRadio;
    @FXML private RadioButton hearingRadio;
    @FXML private RadioButton companionRadio;

    @FXML private RadioButton scale100Radio;
    @FXML private RadioButton scale125Radio;
    @FXML private RadioButton scale150Radio;
    @FXML private CheckBox highContrastCheck;
    @FXML private CheckBox reduceMotionCheck;

    @FXML private CheckBox sharePresenceCheck;
    @FXML private CheckBox needsAssistanceCheck;

    @FXML private HBox confirmationBanner;
    @FXML private Label confirmationLabel;
    @FXML private Button saveButton;

    private PreferenceService preferenceService;
    private DisplayAccessibilityManager displayManager;

    @FXML
    private void initialize() {
        AppContext context = AppContext.getInstance();
        this.preferenceService = context.getPreferenceService();
        this.displayManager = context.getDisplayAccessibilityManager();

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

        int scale = displayManager.getTextScale();
        if (scale == DisplayAccessibilityManager.SCALE_XLARGE) {
            scale150Radio.setSelected(true);
        } else if (scale == DisplayAccessibilityManager.SCALE_LARGE) {
            scale125Radio.setSelected(true);
        } else {
            scale100Radio.setSelected(true);
        }
        highContrastCheck.setSelected(displayManager.isHighContrast());
        reduceMotionCheck.setSelected(displayManager.isReduceMotion());

        needsAssistanceCheck.disableProperty().bind(sharePresenceCheck.selectedProperty().not());
    }

    @FXML
    private void handleSavePreferences() {
        saveButton.setDisable(true);
        AccessibilityPreference selected = AccessibilityPreference.WHEELCHAIR;
        if (lowVisionRadio.isSelected()) selected = AccessibilityPreference.LOW_VISION;
        else if (hearingRadio.isSelected()) selected = AccessibilityPreference.HEARING;
        else if (companionRadio.isSelected()) selected = AccessibilityPreference.COMPANION;

        int chosenScale = DisplayAccessibilityManager.SCALE_STANDARD;
        if (scale150Radio.isSelected()) chosenScale = DisplayAccessibilityManager.SCALE_XLARGE;
        else if (scale125Radio.isSelected()) chosenScale = DisplayAccessibilityManager.SCALE_LARGE;

        final int finalScale = chosenScale;
        boolean highContrast = highContrastCheck.isSelected();
        boolean reduceMotion = reduceMotionCheck.isSelected();
        displayManager.updateSettings(finalScale, highContrast, reduceMotion);
        AppContext.getInstance().getNavigator().refreshAccessibilityStyles();

        boolean share = sharePresenceCheck.isSelected();
        boolean needsAssistance = needsAssistanceCheck.isSelected();
        AccessibilityPreference finalSelected = selected;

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
                        confirmationLabel.setText("×  Pengaturan tampilan diterapkan, namun gagal menyinkronkan profil ke server: "
                                + (cause.getMessage() != null ? cause.getMessage() : "Kesalahan tidak diketahui."));
                    } else {
                        confirmationBanner.getStyleClass().add("badge-available");
                        confirmationLabel.getStyleClass().add("body-text");
                        confirmationLabel.setText("✓  Preferensi (" + finalSelected.getLabel()
                                + ") & tampilan (" + finalScale + "%) berhasil diterapkan."
                                + (share ? " Perkiraan lokasi (±100 m) aktif di peta." : ""));
                    }
                }));
    }
}
