package com.aksessetara;

/**
 * Non-Application entry point so IDEs (such as NetBeans exec-maven-plugin) and shaded JARs
 * can launch JavaFX 21 without requiring explicit module-path JVM arguments.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        App.main(args);
    }
}
