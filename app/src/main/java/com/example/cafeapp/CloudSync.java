package com.example.cafeapp;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.Iterator;

/**
 * Sync rules between SQLite and a Firebase Realtime Database, using its REST API.
 *   Menu:   download first, then upload. The newest change (updated_at) wins.
 *   Orders: upload only, as a cloud backup.
 */
public final class CloudSync {
    private CloudSync() { }

    /** Counts shown to the user after a sync. */
    public static class Result {
        public int downloaded;
        public int uploaded;
    }

    public static Result run(CafeDbHelper helper, String baseUrl) throws IOException, JSONException {
        SQLiteDatabase db = helper.getWritableDatabase();
        Result result = new Result();
        result.downloaded = downloadMenu(db, baseUrl + "/cafe/menu.json");
        result.uploaded = uploadMenu(db, baseUrl + "/cafe/menu.json")
                + uploadOrders(db, baseUrl + "/cafe/orders.json");
        return result;
    }

    private static int downloadMenu(SQLiteDatabase db, String url) throws IOException, JSONException {
        String body = HttpClient.request("GET", url, null);
        if (body.trim().equals("null")) return 0; // the cloud is still empty
        JSONObject cloud = new JSONObject(body);
        int count = 0;
        for (Iterator<String> keys = cloud.keys(); keys.hasNext(); ) {
            String uuid = keys.next();
            if (applyCloudItem(db, uuid, cloud.getJSONObject(uuid))) count++;
        }
        return count;
    }

    /** Saves one cloud item locally if it is new or newer than the local copy. */
    private static boolean applyCloudItem(SQLiteDatabase db, String uuid, JSONObject json)
            throws JSONException {
        long cloudTime = json.getLong("updated_at");
        long localTime = -1; // -1 means the item is not on this phone
        try (Cursor c = db.rawQuery("SELECT updated_at FROM menu_items WHERE uuid = ?",
                new String[]{uuid})) {
            if (c.moveToFirst()) localTime = c.getLong(0);
        }
        if (localTime >= cloudTime) return false;

        ContentValues cv = new ContentValues();
        cv.put("uuid", uuid);
        cv.put("name", json.getString("name"));
        cv.put("category", json.getString("category"));
        cv.put("description", json.getString("description"));
        cv.put("price", json.getInt("price"));
        cv.put("deleted", json.getBoolean("deleted") ? 1 : 0);
        cv.put("updated_at", cloudTime);
        cv.put("synced", 1);
        if (localTime == -1) {
            db.insertOrThrow("menu_items", null, cv);
        } else {
            db.update("menu_items", cv, "uuid = ?", new String[]{uuid});
        }
        return true;
    }

    private static int uploadMenu(SQLiteDatabase db, String url) throws IOException, JSONException {
        JSONObject changes = new JSONObject();
        try (Cursor c = db.rawQuery("SELECT uuid, name, category, description, price, deleted, "
                + "updated_at FROM menu_items WHERE synced = 0", null)) {
            while (c.moveToNext()) {
                changes.put(c.getString(0), new JSONObject()
                        .put("name", c.getString(1))
                        .put("category", c.getString(2))
                        .put("description", c.getString(3))
                        .put("price", c.getInt(4))
                        .put("deleted", c.getInt(5) == 1)
                        .put("updated_at", c.getLong(6)));
            }
        }
        if (changes.length() == 0) return 0;
        HttpClient.request("PATCH", url, changes.toString());

        ContentValues synced = new ContentValues();
        synced.put("synced", 1);
        for (Iterator<String> keys = changes.keys(); keys.hasNext(); ) {
            String uuid = keys.next();
            // The time check keeps an edit made during the upload marked as not synced
            db.update("menu_items", synced, "uuid = ? AND updated_at = ?", new String[]{
                    uuid, String.valueOf(changes.getJSONObject(uuid).getLong("updated_at"))});
        }
        return changes.length();
    }

    private static int uploadOrders(SQLiteDatabase db, String url) throws IOException, JSONException {
        JSONObject changes = new JSONObject();
        try (Cursor c = db.rawQuery("SELECT uuid, placed_at, summary, total, completed "
                + "FROM orders WHERE synced = 0", null)) {
            while (c.moveToNext()) {
                changes.put(c.getString(0), new JSONObject()
                        .put("placed_at", c.getString(1))
                        .put("summary", c.getString(2))
                        .put("total", c.getInt(3))
                        .put("completed", c.getInt(4) == 1));
            }
        }
        if (changes.length() == 0) return 0;
        HttpClient.request("PATCH", url, changes.toString());

        ContentValues synced = new ContentValues();
        synced.put("synced", 1);
        for (Iterator<String> keys = changes.keys(); keys.hasNext(); ) {
            String uuid = keys.next();
            int completed = changes.getJSONObject(uuid).getBoolean("completed") ? 1 : 0;
            db.update("orders", synced, "uuid = ? AND completed = " + completed,
                    new String[]{uuid});
        }
        return changes.length();
    }
}
