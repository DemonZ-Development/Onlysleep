package com.demonzdevelopment.onlysleep.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LegacyTextTest {

    @Test
    void colorize_TranslatesAmpersandCodes() {
        assertEquals("\u00A78[\u00A7bOnlysleep\u00A78] \u00A7r",
            LegacyText.colorize("&8[&bOnlysleep&8] &r"),
            "Prefix translation must keep its trailing reset");
        assertEquals("\u00A7aPaste uploaded: \u00A7bhttps://example.invalid",
            LegacyText.colorize("&aPaste uploaded: &bhttps://example.invalid"));
    }

    @Test
    void colorize_LowercasesCodeLetters_AndLeavesOtherAmpersandsAlone() {
        assertEquals("\u00A7aAlert", LegacyText.colorize("&AAlert"));
        assertEquals("value with literal & inside", LegacyText.colorize("value with literal & inside"));
        assertEquals("&#00ff00 stays literal", LegacyText.colorize("&#00ff00 stays literal"));
    }

    @Test
    void colorize_KeepsStandaloneCodes() {
        assertEquals("\u00A7r", LegacyText.colorize("&r"));
        assertEquals("done\u00A7a", LegacyText.colorize("done&a"));
    }

    @Test
    void strip_RemovesSectionCodes() {
        assertEquals("All green", LegacyText.strip("\u00A7aAll \u00A7lgreen"));
    }

    @Test
    void nullInputsArePassedThrough() {
        assertNull(LegacyText.colorize(null));
        assertNull(LegacyText.strip(null));
    }
}
