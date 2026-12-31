package com.example.cafeapp;

/** One café product (a row of the menu_items table). */
public class CafeItem {
    public long id;
    public String name;
    public String category;
    public String description;
    public int price;
    public boolean favourite;

    /** Icon that represents the category in lists. */
    public static int iconFor(String category) {
        switch (category) {
            case "Cold Drinks": return R.drawable.ic_cold_drink;
            case "Snacks": return R.drawable.ic_menu;
            case "Desserts": return R.drawable.ic_dessert;
            default: return R.drawable.ic_logo;
        }
    }
}
