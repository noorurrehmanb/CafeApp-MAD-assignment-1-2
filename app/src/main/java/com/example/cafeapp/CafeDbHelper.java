package com.example.cafeapp;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Local SQLite database with the menu, cart and orders.
 * The uuid, updated_at, synced and deleted columns are used by CloudSync.
 */
public class CafeDbHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "cafe.db";
    private static final int DB_VERSION = 2;

    public static final String SORT_CATEGORY = "category, name";
    public static final String SORT_NAME = "name";
    public static final String SORT_PRICE_LOW = "price ASC, name";
    public static final String SORT_PRICE_HIGH = "price DESC, name";

    private static CafeDbHelper instance;

    /** One shared connection for the whole app. */
    public static synchronized CafeDbHelper get(Context context) {
        if (instance == null) {
            instance = new CafeDbHelper(context.getApplicationContext());
        }
        return instance;
    }

    private CafeDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE menu_items (id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "name TEXT NOT NULL, category TEXT NOT NULL, description TEXT NOT NULL, "
                + "price INTEGER NOT NULL, favourite INTEGER NOT NULL DEFAULT 0, "
                + "uuid TEXT, updated_at INTEGER NOT NULL DEFAULT 1, "
                + "synced INTEGER NOT NULL DEFAULT 0, deleted INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE cart (item_id INTEGER PRIMARY KEY, quantity INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE orders (id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "placed_at TEXT NOT NULL, summary TEXT NOT NULL, total INTEGER NOT NULL, "
                + "completed INTEGER NOT NULL DEFAULT 0, "
                + "uuid TEXT, synced INTEGER NOT NULL DEFAULT 0)");
        seedMenu(db);
    }

    /** Version 1 was Assignment 3. New columns are added so existing data is kept. */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE menu_items ADD COLUMN uuid TEXT");
            db.execSQL("ALTER TABLE menu_items ADD COLUMN updated_at INTEGER NOT NULL DEFAULT 1");
            db.execSQL("ALTER TABLE menu_items ADD COLUMN synced INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE menu_items ADD COLUMN deleted INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE orders ADD COLUMN uuid TEXT");
            db.execSQL("ALTER TABLE orders ADD COLUMN synced INTEGER NOT NULL DEFAULT 0");
            // The 12 starter items have the same uuid on every phone
            db.execSQL("UPDATE menu_items SET uuid = CASE WHEN id <= 12 THEN 'seed-' || id "
                    + "ELSE lower(hex(randomblob(16))) END");
            db.execSQL("UPDATE orders SET uuid = lower(hex(randomblob(16)))");
        }
    }

    private void seedMenu(SQLiteDatabase db) {
        addSeed(db, "Cappuccino", "Hot Drinks", "Espresso with steamed milk and foam", 450);
        addSeed(db, "Café Latte", "Hot Drinks", "Smooth espresso with plenty of milk", 480);
        addSeed(db, "Espresso", "Hot Drinks", "A strong single shot", 300);
        addSeed(db, "Karak Chai", "Hot Drinks", "Strong milk tea with cardamom", 180);
        addSeed(db, "Iced Coffee", "Cold Drinks", "Chilled coffee with milk and ice", 500);
        addSeed(db, "Mint Margarita", "Cold Drinks", "Fresh mint, lemon and crushed ice", 350);
        addSeed(db, "Club Sandwich", "Snacks", "Chicken, egg and salad, served with fries", 650);
        addSeed(db, "Chicken Patty", "Snacks", "Freshly baked puff pastry", 150);
        addSeed(db, "Loaded Fries", "Snacks", "Fries with cheese sauce and chicken", 520);
        addSeed(db, "Chocolate Brownie", "Desserts", "Warm fudge brownie", 320);
        addSeed(db, "Cheesecake", "Desserts", "Baked cheesecake slice", 550);
        addSeed(db, "Donut", "Desserts", "Chocolate glazed donut", 220);
    }

    private void addSeed(SQLiteDatabase db, String name, String category, String desc, int price) {
        ContentValues cv = new ContentValues();
        cv.put("name", name);
        cv.put("category", category);
        cv.put("description", desc);
        cv.put("price", price);
        long id = db.insert("menu_items", null, cv);
        db.execSQL("UPDATE menu_items SET uuid = 'seed-' || id WHERE id = " + id);
    }

    // ---------- Cart ----------

    public List<CartLine> getCart() {
        List<CartLine> lines = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT m.id, m.name, m.category, m.price, c.quantity "
                        + "FROM cart c JOIN menu_items m ON m.id = c.item_id "
                        + "WHERE m.deleted = 0 ORDER BY m.name", null)) {
            while (c.moveToNext()) {
                CartLine line = new CartLine();
                line.itemId = c.getLong(0);
                line.name = c.getString(1);
                line.category = c.getString(2);
                line.price = c.getInt(3);
                line.quantity = c.getInt(4);
                lines.add(line);
            }
        }
        return lines;
    }

    public void addToCart(long itemId) {
        int current = 0;
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT quantity FROM cart WHERE item_id = ?", args(itemId))) {
            if (c.moveToFirst()) current = c.getInt(0);
        }
        setQuantity(itemId, current + 1);
    }

    /** Sets the quantity; zero removes the item from the cart. */
    public void setQuantity(long itemId, int quantity) {
        if (quantity <= 0) {
            getWritableDatabase().delete("cart", "item_id = ?", args(itemId));
            return;
        }
        ContentValues cv = new ContentValues();
        cv.put("item_id", itemId);
        cv.put("quantity", quantity);
        getWritableDatabase().insertWithOnConflict("cart", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public int getCartCount() {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT COALESCE(SUM(c.quantity), 0) FROM cart c "
                        + "JOIN menu_items m ON m.id = c.item_id WHERE m.deleted = 0", null)) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    public void clearCart() {
        getWritableDatabase().delete("cart", null, null);
    }

    // ---------- Orders ----------

    /** Saves the cart as an order and empties the cart in one transaction. Returns the order id. */
    public long placeOrder(List<CartLine> lines, int total) {
        StringBuilder summary = new StringBuilder();
        for (CartLine line : lines) {
            if (summary.length() > 0) summary.append(", ");
            summary.append(line.quantity).append(" x ").append(line.name);
        }
        ContentValues cv = new ContentValues();
        cv.put("placed_at", new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                .format(new Date()));
        cv.put("summary", summary.toString());
        cv.put("total", total);
        cv.put("uuid", UUID.randomUUID().toString());

        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            long orderId = db.insertOrThrow("orders", null, cv);
            db.delete("cart", null, null);
            db.setTransactionSuccessful();
            return orderId;
        } finally {
            db.endTransaction();
        }
    }

    public List<Order> getOrders() {
        List<Order> orders = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, placed_at, summary, total, completed FROM orders ORDER BY id DESC", null)) {
            while (c.moveToNext()) {
                Order order = new Order();
                order.id = c.getLong(0);
                order.placedAt = c.getString(1);
                order.summary = c.getString(2);
                order.total = c.getInt(3);
                order.completed = c.getInt(4) == 1;
                orders.add(order);
            }
        }
        return orders;
    }

    public void completeOrder(long id) {
        ContentValues cv = new ContentValues();
        cv.put("completed", 1);
        cv.put("synced", 0);
        getWritableDatabase().update("orders", cv, "id = ?", args(id));
    }

    /** True while the order exists and is not completed. */
    public boolean isOrderOpen(long id) {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT 1 FROM orders WHERE id = ? AND completed = 0", args(id))) {
            return c.moveToFirst();
        }
    }

    public void deleteOrder(long id) {
        getWritableDatabase().delete("orders", "id = ?", args(id));
    }

    // ---------- Sync ----------

    /** Number of menu and order changes not uploaded yet. */
    public int getPendingCount() {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT (SELECT COUNT(*) FROM menu_items WHERE synced = 0) "
                        + "+ (SELECT COUNT(*) FROM orders WHERE synced = 0)", null)) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    private static String[] args(long id) {
        return new String[]{String.valueOf(id)};
    }
}
