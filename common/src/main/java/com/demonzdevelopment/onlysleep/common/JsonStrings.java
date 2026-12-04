package com.demonzdevelopment.onlysleep.common;

final class JsonStrings {

    private JsonStrings() {}

    static String extractValue(String json, String field) {
        return extractValue(json, field, 0);
    }

    static String extractValue(String json, String field, int fromIndex) {
        if (json == null || field == null || fromIndex < 0) {
            return null;
        }
        int cursor = json.indexOf(field, fromIndex);
        if (cursor < 0) {
            return null;
        }
        cursor += field.length();
        while (cursor < json.length() && Character.isWhitespace(json.charAt(cursor))) {
            cursor++;
        }
        if (cursor >= json.length() || json.charAt(cursor) != ':') {
            return null;
        }
        cursor++;
        while (cursor < json.length() && Character.isWhitespace(json.charAt(cursor))) {
            cursor++;
        }
        if (cursor >= json.length() || json.charAt(cursor) != '"') {
            return null;
        }
        cursor++;
        int end = json.indexOf('"', cursor);
        if (end < 0) {
            return null;
        }
        return json.substring(cursor, end);
    }
}
