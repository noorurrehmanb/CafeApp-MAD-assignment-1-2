package com.example.cafeapp;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Map;

/**
 * Content provider of the app. One interface over two kinds of internal storage:
 *   content://com.example.cafeapp.provider/menu_items  -> SQLite table
 *   content://com.example.cafeapp.provider/settings    -> SharedPreferences (key, value)
 */
public class CafeProvider extends ContentProvider {
    public static final String AUTHORITY = "com.example.cafeapp.provider";
    public static final Uri MENU_URI = Uri.parse("content://" + AUTHORITY + "/menu_items");
    public static final Uri SETTINGS_URI = Uri.parse("content://" + AUTHORITY + "/settings");

    private static final int MENU = 1;
    private static final int SETTINGS = 2;
    private static final UriMatcher MATCHER = new UriMatcher(UriMatcher.NO_MATCH);

    static {
        MATCHER.addURI(AUTHORITY, "menu_items", MENU);
        MATCHER.addURI(AUTHORITY, "settings", SETTINGS);
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Nullable
    @Override
    public Cursor query(@NonNull Uri uri, @Nullable String[] columns, @Nullable String where,
                        @Nullable String[] args, @Nullable String sort) {
        if (MATCHER.match(uri) == SETTINGS) {
            MatrixCursor cursor = new MatrixCursor(new String[]{"key", "value"});
            for (Map.Entry<String, ?> entry : settings().getAll().entrySet()) {
                cursor.addRow(new Object[]{entry.getKey(), String.valueOf(entry.getValue())});
            }
            return cursor;
        }
        requireMenu(uri);
        return db().query("menu_items", columns, where, args, null, null, sort);
    }

    @Nullable
    @Override
    public Uri insert(@NonNull Uri uri, @Nullable ContentValues values) {
        requireMenu(uri);
        long id = db().insertOrThrow("menu_items", null, values);
        notifyChange(uri);
        return Uri.withAppendedPath(uri, String.valueOf(id));
    }

    @Override
    public int update(@NonNull Uri uri, @Nullable ContentValues values, @Nullable String where,
                      @Nullable String[] args) {
        if (MATCHER.match(uri) == SETTINGS) {
            SharedPreferences.Editor editor = settings().edit();
            for (String key : values.keySet()) {
                editor.putString(key, values.getAsString(key));
            }
            editor.apply();
            notifyChange(uri);
            return values.size();
        }
        requireMenu(uri);
        int count = db().update("menu_items", values, where, args);
        notifyChange(uri);
        return count;
    }

    @Override
    public int delete(@NonNull Uri uri, @Nullable String where, @Nullable String[] args) {
        requireMenu(uri);
        int count = db().delete("menu_items", where, args);
        notifyChange(uri);
        return count;
    }

    @Nullable
    @Override
    public String getType(@NonNull Uri uri) {
        return "vnd.android.cursor.dir/vnd." + AUTHORITY + "." + uri.getLastPathSegment();
    }

    private void requireMenu(Uri uri) {
        if (MATCHER.match(uri) != MENU) {
            throw new IllegalArgumentException("Unsupported uri: " + uri);
        }
    }

    private SQLiteDatabase db() {
        return CafeDbHelper.get(getContext()).getWritableDatabase();
    }

    private SharedPreferences settings() {
        return getContext().getSharedPreferences("app_settings", Context.MODE_PRIVATE);
    }

    /** Tells every registered ContentObserver that the data changed. */
    private void notifyChange(Uri uri) {
        getContext().getContentResolver().notifyChange(uri, null);
    }
}
