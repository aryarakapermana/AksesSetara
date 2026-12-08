package com.aksessetara.config;

/**
 * Central application constants, window sizing, and color palette tokens.
 */
public final class AppConfig {

    public static final String APP_NAME = "AksesSetara";
    public static final String APP_TAGLINE = "SDG 10  /  Mengurangi kesenjangan, membuka kesempatan.";

    public static final double DEFAULT_WIDTH = 1280.0;
    public static final double DEFAULT_HEIGHT = 800.0;
    public static final double MIN_WIDTH = 1024.0;
    public static final double MIN_HEIGHT = 720.0;

    // Default reference coordinates (Jakarta Pusat) for desktop without native GPS
    public static final double DEFAULT_LATITUDE = -6.1950;
    public static final double DEFAULT_LONGITUDE = 106.8200;
    public static final String DEFAULT_CITY = "Jakarta Pusat";

    public static final String COLOR_NAVY = "#00105B";
    public static final String COLOR_INDIGO = "#6061B6";
    public static final String COLOR_LAVENDER = "#C9B5E0";
    public static final String COLOR_CREAM = "#FCF9EC";

    private AppConfig() {
    }
}
