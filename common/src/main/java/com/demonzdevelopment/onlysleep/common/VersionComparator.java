package com.demonzdevelopment.onlysleep.common;

public final class VersionComparator {

    private VersionComparator() {}

    public static int compare(String v1, String v2) {
        int[] parsed1 = parseSemver(v1);
        int[] parsed2 = parseSemver(v2);
        if (parsed1 == null || parsed2 == null) {
            return 0;
        }
        if (parsed1[0] != parsed2[0]) return Integer.compare(parsed1[0], parsed2[0]);
        if (parsed1[1] != parsed2[1]) return Integer.compare(parsed1[1], parsed2[1]);
        return Integer.compare(parsed1[2], parsed2[2]);
    }

    private static int[] parseSemver(String value) {
        if (value == null) {
            return null;
        }
        int len = value.length();
        int i = 0;
        while (i < len) {
            if (!isAsciiDigit(value.charAt(i))) {
                i++;
                continue;
            }
            int majorStart = i;
            while (i < len && isAsciiDigit(value.charAt(i))) {
                i++;
            }
            int majorEnd = i;
            if (i + 1 >= len || value.charAt(i) != '.' || !isAsciiDigit(value.charAt(i + 1))) {
                continue;
            }
            i++;
            int minorStart = i;
            while (i < len && isAsciiDigit(value.charAt(i))) {
                i++;
            }
            int minorEnd = i;
            if (i + 1 >= len || value.charAt(i) != '.' || !isAsciiDigit(value.charAt(i + 1))) {
                continue;
            }
            i++;
            int patchStart = i;
            while (i < len && isAsciiDigit(value.charAt(i))) {
                i++;
            }
            int patchEnd = i;
            try {
                int major = Integer.parseInt(value, majorStart, majorEnd, 10);
                int minor = Integer.parseInt(value, minorStart, minorEnd, 10);
                int patch = Integer.parseInt(value, patchStart, patchEnd, 10);
                return new int[]{major, minor, patch};
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    private static boolean isAsciiDigit(char c) {
        return c >= '0' && c <= '9';
    }
}
