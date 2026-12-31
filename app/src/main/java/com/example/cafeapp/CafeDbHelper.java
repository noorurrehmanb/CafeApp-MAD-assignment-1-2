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

/** Data source of the app: a local SQLite database with the menu, cart and orders. */
public class CafeDbHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "cafe.db";
    private static final int DB_VERSION = 1;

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
                + "price INTEGER NOT NULL, favourite INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE cart (item_id INTEGER PRIMARY KEY, quantity INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE orders (id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "placed_at TEXT NOT NULL, summary TEXT NOT NULL, total INTEGER NOT NULL, "
                + "completed INTEGER NOT NULL DEFAULT 0)");
        seedMenu(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS menu_items");
        db.execSQL("DROP TABLE IF EXISTS cart");
        db.execSQL("DROP TABLE IF EXISTS orders");
        onCreate(db);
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
        CafeItem item = new CafeItem();
        item.name = name;
        item.category = category;
        item.description = desc;
        item.price = price;
        db.insert("menu_items", null, toValues(item));
    }

    private static ContentValues toValues(CafeItem item) {
        ContentValues cv = new ContentValues();
        cv.put("name", item.name);
        cv.put("category", item.category);
        cv.put("description", item.description);
        cv.put("price", item.price);
        cv.put("favourite", item.favourite ? 1 : 0);
        return cv;
    }

    // ---------- Menu items ----------

    /** Reads menu items that match the search text, in the given order. */
    public List<CafeItem> getItems(String search, String sort, boolean favouritesOnly) {
        String like = "%" + search.trim() + "%";
        String where = "(name LIKE ? OR category LIKE ?)" + (favouritesOnly ? " AND favourite = 1" : "");
        List<CafeItem> items = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query("menu_items",
                new String[]{"id", "name", "category", "description", "price", "favourite"},
                where, new String[]{like, like}, null, null, sort)) {
            while (c.moveToNext()) {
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

    /** Inserts a new item (id 0) or updates the existing one. */
    public void saveItem(CafeItem item) {
        if (item.id == 0) {
            item.id = getWritableDatabase().insert("menu_items", null, toValues(item));
        } else {
            getWritableDatabase().update("menu_items", toValues(item), "id = ?", args(item.id));
        }
    }

    public void deleteItem(long id) {
        getWritableDatabase().delete("menu_items", "id = ?", args(id));
        getWritableDatabase().delete("cart", "item_id = ?", args(id));
    }

    // ---------- Cart ----------

    public List<CartLine> getCart() {
        List<CartLine> lines = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT m.id, m.name, m.category, m.price, c.quantity "
                        + "FROM cart c JOIN menu_items m ON m.id = c.item_id ORDER BY m.name", null)) {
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
                "SELECT COALESCE(SUM(quantity), 0) FROM cart", null)) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    public void clearCart() {
        getWritableDatabase().delete("cart", null, null);
    }

    // ---------- Orders ----------

    /** Saves the cart as an order and empties the cart, both in one transaction. */
    public void placeOrder(List<CartLine> lines, int total) {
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

        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.insertOrThrow("orders", null, cv);
            db.delete("cart", null, null);
            db.setTransactionSuccessful();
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
        getWritableDatabase().update("orders", cv, "id = ?", args(id));
    }

    public void deleteOrder(long id) {
        getWritableDatabase().delete("orders", "id = ?", args(id));
    }

    private static String[] args(long id) {
        return new String[]{String.valueOf(id)};
    }
}
