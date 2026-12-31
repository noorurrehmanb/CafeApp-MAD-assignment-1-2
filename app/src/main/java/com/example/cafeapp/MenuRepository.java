package com.example.cafeapp;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Reads and writes menu items through CafeProvider, using the ContentResolver. */
public class MenuRepository {
    private final Context context;
    private final ContentResolver resolver;

    public MenuRepository(Context context) {
        this.context = context.getApplicationContext();
        resolver = this.context.getContentResolver();
    }

    /** Reads menu items that match the search text, in the given order. */
    public List<CafeItem> getItems(String search, String sort, boolean favouritesOnly) {
        String like = "%" + search.trim() + "%";
        String where = "deleted = 0 AND (name LIKE ? OR category LIKE ?)"
                + (favouritesOnly ? " AND favourite = 1" : "");
        List<CafeItem> items = new ArrayList<>();
        try (Cursor c = resolver.query(CafeProvider.MENU_URI,
                new String[]{"id", "name", "category", "description", "price", "favourite"},
                where, new String[]{like, like}, sort)) {
            while (c != null && c.moveToNext()) {
                CafeItem item = new CafeItem();
                item.id = c.getLong(0);
                item.name = c.getString(1);
                item.category = c.getString(2);
                item.description = c.getString(3);
                item.price = c.getInt(4);
                item.favourite = c.getInt(5) == 1;
                items.add(item);
            }
        }
        return items;
    }

    /** Inserts a new item (id 0) or updates the existing one, then tries to sync. */
    public void save(CafeItem item) {
        ContentValues cv = changed();
        cv.put("name", item.name);
        cv.put("category", item.category);
        cv.put("description", item.description);
        cv.put("price", item.price);
        if (item.id == 0) {
            cv.put("uuid", UUID.randomUUID().toString());
            resolver.insert(CafeProvider.MENU_URI, cv);
        } else {
            update(item.id, cv);
        }
        SyncManager.start(context, null);
    }

    /** Hides the item. The row stays so the deletion can be sent to the cloud. */
    public void delete(long id) {
        ContentValues cv = changed();
        cv.put("deleted", 1);
        update(id, cv);
        CafeDbHelper.get(context).setQuantity(id, 0);
        SyncManager.start(context, null);
    }

    /** Favourites are personal to this phone, so they are not synced. */
    public void setFavourite(long id, boolean favourite) {
        ContentValues cv = new ContentValues();
        cv.put("favourite", favourite ? 1 : 0);
        update(id, cv);
    }

    private void update(long id, ContentValues cv) {
        resolver.update(CafeProvider.MENU_URI, cv, "id = ?", new String[]{String.valueOf(id)});
    }

    /** Marks a row as changed now and not uploaded yet. */
    private static ContentValues changed() {
        ContentValues cv = new ContentValues();
        cv.put("updated_at", System.currentTimeMillis());
        cv.put("synced", 0);
        return cv;
    }
}
