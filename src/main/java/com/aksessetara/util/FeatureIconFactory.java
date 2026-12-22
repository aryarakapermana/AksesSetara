package com.aksessetara.util;

import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;

import java.util.Locale;

/**
 * Factory producing crisp, consistent vector SVGPath icons for each accessibility feature
 * so users can recognize Ramp, Lift, Toilet, Guiding Block, Braille, Audio Loop, BISINDO,
 * and Ruang Sela at a glance across maps, catalog, detail, favorites, and admin views.
 */
public final class FeatureIconFactory {

    // Clean 24x24 viewBox vector paths for reliable cross-platform rendering in JavaFX 21
    private static final String PATH_RAMP =
            "M12 3.5a2 2 0 1 0 0 4 2 2 0 0 0 0-4z"
                    + "M10 9.5v5.2h5.1l2.2 4.3 1.7-.9-2.7-5.1H12v-1.3h3.6V9.5H10z"
                    + "M7.6 13.4a4.6 4.6 0 1 0 6.8 4h-1.8a2.8 2.8 0 1 1-4.1-2.5l-.9-1.5z";

    private static final String PATH_LIFT =
            "M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z"
                    + "M5 5v14h14V5H5zM12 7l3.2 4.2H8.8L12 7zM12 17l-3.2-4.2h6.4L12 17z";

    private static final String PATH_TOILET =
            "M7.5 3.8a1.8 1.8 0 1 0 0 3.6 1.8 1.8 0 0 0 0-3.6z"
                    + "M16.5 3.8a1.8 1.8 0 1 0 0 3.6 1.8 1.8 0 0 0 0-3.6z"
                    + "M5.5 8.8A1.5 1.5 0 0 0 4 10.3V15h1.6v5.2h3.8V15H11v-4.7a1.5 1.5 0 0 0-1.5-1.5h-4z"
                    + "M14.9 8.8c-.7 0-1.3.5-1.5 1.2L12 15h2.2v5.2h4.6V15H21l-1.4-5c-.2-.7-.8-1.2-1.5-1.2h-3.2z";

    private static final String PATH_GUIDING_BLOCK =
            "M3 4h3v16H3V4zM8.2 4h3v16h-3V4z"
                    + "M17 4.2a2.1 2.1 0 1 0 0 4.2 2.1 2.1 0 0 0 0-4.2z"
                    + "M17 9.9a2.1 2.1 0 1 0 0 4.2 2.1 2.1 0 0 0 0-4.2z"
                    + "M17 15.6a2.1 2.1 0 1 0 0 4.2 2.1 2.1 0 0 0 0-4.2z";

    private static final String PATH_BRAILLE =
            "M8 4a2.2 2.2 0 1 0 0 4.4A2.2 2.2 0 0 0 8 4z"
                    + "M16 4a2.2 2.2 0 1 0 0 4.4A2.2 2.2 0 0 0 16 4z"
                    + "M8 9.8a2.2 2.2 0 1 0 0 4.4A2.2 2.2 0 0 0 8 9.8z"
                    + "M16 10.6a1.4 1.4 0 1 0 0 2.8 1.4 1.4 0 0 0 0-2.8z"
                    + "M8 15.6a2.2 2.2 0 1 0 0 4.4A2.2 2.2 0 0 0 8 15.6z"
                    + "M16 16.4a1.4 1.4 0 1 0 0 2.8 1.4 1.4 0 0 0 0-2.8z";

    private static final String PATH_AUDIO_LOOP =
            "M4 9v6h3.5L12 19V5L7.5 9H4z"
                    + "M15.2 4.6c2.7 1.4 4.3 4.2 4.3 7.4s-1.6 6-4.3 7.4l-1-1.7c2.1-1.1 3.3-3.2 3.3-5.7s-1.2-4.6-3.3-5.7l1-1.7z"
                    + "M13.6 7.8c1.5.9 2.4 2.4 2.4 4.2s-.9 3.3-2.4 4.2l-1-1.7c.9-.5 1.4-1.4 1.4-2.5s-.5-2-1.4-2.5l1-1.7z";

    private static final String PATH_BISINDO =
            "M11 3a1 1 0 0 1 2 0v6.8h1V4a1 1 0 0 1 2 0v5.8h1V6a1 1 0 0 1 2 0v8.4c0 3.6-2.9 6.6-6.5 6.6H10"
                    + "c-2.7 0-5.1-1.8-5.9-4.4L2.7 12.2a1.1 1.1 0 0 1 2-.9L6 13.6V5.5a1 1 0 0 1 2 0v4.3h1V3.5a1 1 0 0 1 2 0V10h0V3z";

    private static final String PATH_RUANG_SELA =
            "M12.2 3a9 9 0 1 0 8.8 10.8 7 7 0 0 1-8.8-10.8z";

    private static final String PATH_DEFAULT =
            "M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20zm-1.3 14.3L6.5 12l1.4-1.4 2.8 2.8 5.4-5.4 1.4 1.4-6.8 6.9z";

    private FeatureIconFactory() {
    }

    /**
     * Resolves the SVG path string for an accessibility feature by code or display name.
     */
    public static String resolvePathData(String featureCode, String featureName) {
        String key = featureCode != null ? featureCode.trim().toUpperCase(Locale.ROOT) : "";
        switch (key) {
            case "RAMP":
                return PATH_RAMP;
            case "LIFT":
                return PATH_LIFT;
            case "ACCESSIBLE_TOILET":
                return PATH_TOILET;
            case "GUIDING_BLOCK":
                return PATH_GUIDING_BLOCK;
            case "BRAILLE":
                return PATH_BRAILLE;
            case "AUDIO_LOOP":
                return PATH_AUDIO_LOOP;
            case "BISINDO":
                return PATH_BISINDO;
            case "RUANG_SELA":
                return PATH_RUANG_SELA;
            default:
                break;
        }

        String name = featureName != null ? featureName.trim().toLowerCase(Locale.ROOT) : "";
        if (name.contains("ramp") || name.contains("landai")) return PATH_RAMP;
        if (name.contains("lift") || name.contains("elevator")) return PATH_LIFT;
        if (name.contains("toilet") || name.contains("wc")) return PATH_TOILET;
        if (name.contains("guiding") || name.contains("pemandu")) return PATH_GUIDING_BLOCK;
        if (name.contains("braille")) return PATH_BRAILLE;
        if (name.contains("loop") || name.contains("pendengaran")) return PATH_AUDIO_LOOP;
        if (name.contains("bisindo") || name.contains("isyarat")) return PATH_BISINDO;
        if (name.contains("sela") || name.contains("tenang")) return PATH_RUANG_SELA;
        return PATH_DEFAULT;
    }

    /**
     * Creates a 26x26 soft-tinted rounded icon badge for checklist rows (Map Drawer, Detail, Admin).
     */
    public static StackPane createBadgeIcon(String featureCode, String featureName) {
        StackPane badge = new StackPane();
        badge.getStyleClass().add("feature-icon-badge");
        badge.setMinSize(26.0, 26.0);
        badge.setPrefSize(26.0, 26.0);
        badge.setMaxSize(26.0, 26.0);
        badge.setAlignment(Pos.CENTER);
        badge.setMouseTransparent(true);
        badge.getChildren().add(createScaledSvgGroup(resolvePathData(featureCode, featureName), 14.0));
        return badge;
    }

    /**
     * Creates a compact inline vector icon for filter chips and small feature status badges.
     */
    public static StackPane createInlineIcon(String featureCode, String featureName, double size) {
        StackPane holder = new StackPane();
        holder.setMinSize(size, size);
        holder.setPrefSize(size, size);
        holder.setMaxSize(size, size);
        holder.setAlignment(Pos.CENTER);
        holder.setMouseTransparent(true);
        holder.getChildren().add(createScaledSvgGroup(resolvePathData(featureCode, featureName), size));
        return holder;
    }

    private static Group createScaledSvgGroup(String pathData, double targetSize) {
        SVGPath svg = new SVGPath();
        svg.setContent(pathData);
        svg.getStyleClass().add("feature-icon-glyph");
        double scale = targetSize / 24.0;
        svg.setScaleX(scale);
        svg.setScaleY(scale);
        return new Group(svg);
    }
}
