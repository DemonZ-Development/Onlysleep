package com.demonzdevelopment.onlysleep.common;

public final class LegacyCodes {

    private static final char SECTION = '\u00A7';
    private static final String TRANSLATABLE_CODES = "0123456789AaBbCcDdEeFfKkLlMmNnOoRrXx";
    private static final String STRIPPABLE_CODES = "0123456789AaBbCcDdEeFfKkLlMmNnOoRr";

    private LegacyCodes() {}

    public static String colorize(String text) {
        if (text == null) return null;
        char[] chars = text.toCharArray();
        for (int i = 0; i < chars.length - 1; i++) {
            if (chars[i] == '&' && TRANSLATABLE_CODES.indexOf(chars[i + 1]) >= 0) {
                chars[i] = SECTION;
                chars[i + 1] = Character.toLowerCase(chars[i + 1]);
            }
        }
        return new String(chars);
    }

    public static String stripSection(String text) {
        return stripMatching(text, false);
    }

    public static String stripAll(String text) {
        return stripMatching(text, true);
    }

    private static String stripMatching(String text, boolean includeAmpersand) {
        if (text == null) return null;
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            boolean isMarker = c == SECTION || (includeAmpersand && c == '&');
            if (isMarker && i + 1 < text.length() && STRIPPABLE_CODES.indexOf(text.charAt(i + 1)) >= 0) {
                i++;
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }
}
