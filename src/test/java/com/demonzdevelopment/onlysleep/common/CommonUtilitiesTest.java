package com.demonzdevelopment.onlysleep.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommonUtilitiesTest {

    @Test
    void versionComparatorHandlesOrderingAndNulls() {
        assertTrue(VersionComparator.compare("1.4.4", "1.5.0") < 0);
        assertTrue(VersionComparator.compare("1.5.0", "1.4.9") > 0);
        assertTrue(VersionComparator.compare("v1.4.4-rc1", "onlysleep-1.5.0-mc26.3") < 0);
        assertTrue(VersionComparator.compare("prefix 1.2 skip 1.4.4", "1.2.x.1.5.0") < 0);
        assertEquals(0, VersionComparator.compare("1.5.0", "1.5.0"));
        assertEquals(0, VersionComparator.compare(null, "1.5.0"));
        assertEquals(0, VersionComparator.compare("9".repeat(50_000), "1.5.0"));
        assertEquals(0, VersionComparator.compare("99999999999999999999.1.2", "1.5.0"));
    }

    @Test
    void sleepMathComputesNightThresholdsAndDistances() {
        assertTrue(SleepMath.isNight(12542));
        assertFalse(SleepMath.isNight(12000));
        assertEquals(1, SleepMath.requiredSleepers(5, 0));
        assertEquals(3, SleepMath.requiredSleepers(5, 50));
        assertEquals(11000L, SleepMath.distanceTo(13000, 0));
        assertEquals(334, SleepMath.gradualSteps(10000, 30));
        assertEquals("", SleepMath.progressBar(5, 10, "", 10));
    }

    @Test
    void jsonStringsAndLegacyCodesHandleEdgeCases() {
        assertEquals("abc123", JsonStrings.extractValue("{\"key\": \"abc123\"}", "\"key\""));
        assertNull(JsonStrings.extractValue("{\"other\":\"1\"}", "\"key\""));
        assertEquals("1.5.0", ModrinthUpdater.extractLatestVersion("[{\"version_number\":\"1.4.4\"},{\"version_number\":\"1.5.0\"}]"));
        assertEquals("1.5.0", ModrinthUpdater.extractLatestDemonZVersion("{\"current_version\":\"1.4.4\",\"latest_version\":\"1.5.0\"}"));
        assertNull(ModrinthUpdater.extractLatestDemonZVersion("{\"latest_version\":null}"));
        assertEquals("Hello World", LegacyCodes.stripAll("&aHello \u00A7lWorld"));
    }

    @Test
    void dualUpdaterPicksHighestVersionAcrossDemonZAndModrinth() {
        ModrinthUpdater.CheckResult demonzAhead = ModrinthUpdater.combineVersions(
            "1.4.4", "1.4.4", null, "1.5.0", null);
        assertTrue(demonzAhead.updateAvailable());
        assertFalse(demonzAhead.failed());
        assertEquals("1.5.0", demonzAhead.latestVersion());
        assertEquals("DemonZ", demonzAhead.source());

        ModrinthUpdater.CheckResult modrinthAhead = ModrinthUpdater.combineVersions(
            "1.4.4", "1.5.1", null, "1.5.0", null);
        assertTrue(modrinthAhead.updateAvailable());
        assertEquals("1.5.1", modrinthAhead.latestVersion());
        assertEquals("Modrinth", modrinthAhead.source());

        ModrinthUpdater.CheckResult tied = ModrinthUpdater.combineVersions(
            "1.5.0", "1.5.0", null, "1.5.0", null);
        assertFalse(tied.updateAvailable());
        assertFalse(tied.failed());
        assertEquals("DemonZ & Modrinth", tied.source());

        ModrinthUpdater.CheckResult fallback = ModrinthUpdater.combineVersions(
            "1.4.4", null, "Modrinth down", "1.5.0", null);
        assertTrue(fallback.updateAvailable());
        assertFalse(fallback.failed());
        assertEquals("1.5.0", fallback.latestVersion());
        assertEquals("DemonZ", fallback.source());

        ModrinthUpdater.CheckResult bothDown = ModrinthUpdater.combineVersions(
            "1.4.4", null, "Modrinth down", null, "DemonZ down");
        assertFalse(bothDown.updateAvailable());
        assertTrue(bothDown.failed());
    }

    @Test
    void updaterUrlsIncludeMinecraftVersionFilter() {
        String modrinthUrl = ModrinthUpdater.buildModrinthUrl("%5B%22fabric%22%5D", "26.4");
        assertTrue(modrinthUrl.contains("loaders=%5B%22fabric%22%5D"));
        assertTrue(modrinthUrl.contains("game_versions=%5B%2226.4%22%5D"));

        String modrinthUnfiltered = ModrinthUpdater.buildModrinthUrl("%5B%22fabric%22%5D", null);
        assertFalse(modrinthUnfiltered.contains("game_versions"));

        String demonzUrl = ModrinthUpdater.buildDemonZUrl("1.5.0", "fabric", "26.3");
        assertTrue(demonzUrl.contains("platform=fabric"));
        assertTrue(demonzUrl.contains("channel=stable"));
        assertTrue(demonzUrl.contains("&mc=26.3"));

        String demonzUnfiltered = ModrinthUpdater.buildDemonZUrl("1.5.0", "paper", null);
        assertFalse(demonzUnfiltered.contains("&mc="));
        assertTrue(demonzUnfiltered.contains("channel=stable"));
    }
}
