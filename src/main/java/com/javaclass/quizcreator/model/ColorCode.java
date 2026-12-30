package com.javaclass.quizcreator.model;

import java.util.regex.Pattern;

/** Validates colors stored as #RRGGBB text. The model never depends on JavaFX colors. */
public final class ColorCode {
    private static final Pattern HEX = Pattern.compile("#[0-9A-Fa-f]{6}");

    private ColorCode() {
    }

    public static boolean isValid(String color) {
        return color != null && HEX.matcher(color).matches();
    }

    /** Returns the color in upper case if it is valid, otherwise the fallback (which may be null). */
    public static String normalize(String color, String fallback) {
        return isValid(color) ? color.toUpperCase() : fallback;
    }
}
