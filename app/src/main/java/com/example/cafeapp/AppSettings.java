package com.example.cafeapp;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;

/** Simple settings, stored in SharedPreferences and reached through CafeProvider. */
public final class AppSettings {
    public static final String CLOUD_URL = "cloud_url";
    public static final String LAST_SYNC = "last_sync";

    private AppSettings() { }

    public static String get(Context context, String key) {
        try (Cursor c = context.getContentResolver()
                .query(CafeProvider.SETTINGS_URI, null, null, null, null)) {
            while (c != null && c.moveToNext()) {
                if (key.equals(c.getString(0))) return c.getString(1);
            }
        }
        return "";
    }

    public static void put(Context context, String key, String value) {
        ContentValues cv = new ContentValues();
        cv.put(key, value);
        context.getContentResolver().update(CafeProvider.SETTINGS_URI, cv, null, null);
    }
}
