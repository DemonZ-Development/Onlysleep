package com.demonzdevelopment.onlysleep.fabric.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UpdateCheckerResultTest {

    @Test
    void resultTracksFailureAndSourceSeparatelyFromUpToDate() {
        UpdateChecker.Result upToDate = new UpdateChecker.Result(false, "1.5.0", "Up to date", false, "DemonZ & Modrinth");
        UpdateChecker.Result failed = new UpdateChecker.Result(false, null, "Check failed", true);
        assertFalse(upToDate.failed());
        assertEquals("DemonZ & Modrinth", upToDate.source());
        assertTrue(failed.failed());
    }
}
