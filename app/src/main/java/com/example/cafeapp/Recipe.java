package com.example.cafeapp;

/** One recipe from the web service. toString() is the text shown by the default adapter. */
public class Recipe {
    public final String id;
    public final String name;

    public Recipe(String id, String name) {
        this.id = id;
        this.name = name;
    }

    @Override
    public String toString() {
        return name;
    }
}
