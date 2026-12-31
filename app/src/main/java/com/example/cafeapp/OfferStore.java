package com.example.cafeapp;

import android.content.Context;
import android.content.SharedPreferences;

/** Remembers which offer (position in the offers array) is applied to the cart. */
public class OfferStore {
    private static final String KEY_OFFER = "selected_offer";
    private final SharedPreferences sp;
    private final int[] percents;

    public OfferStore(Context context) {
        sp = context.getSharedPreferences("offer_prefs", Context.MODE_PRIVATE);
        percents = context.getResources().getIntArray(R.array.offer_percents);
    }

    public int getSelected() {
        return sp.getInt(KEY_OFFER, 0);
    }

    public void select(int position) {
        sp.edit().putInt(KEY_OFFER, position).apply();
    }

    public int getPercent() {
        return percents[getSelected()];
    }
}
