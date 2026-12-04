package com.demonzdevelopment.onlysleep.util;

import com.demonzdevelopment.onlysleep.common.LegacyCodes;

public final class LegacyText {

    private LegacyText() {}

    public static String colorize(String text) {
        return LegacyCodes.colorize(text);
    }

    public static String strip(String text) {
        return LegacyCodes.stripSection(text);
    }
}
