package com.demonzdevelopment.onlysleep.fabric.util;

import com.demonzdevelopment.onlysleep.common.VersionComparator;

public final class VersionUtil {

    private VersionUtil() {}

    public static int compare(String v1, String v2) {
        return VersionComparator.compare(v1, v2);
    }
}
