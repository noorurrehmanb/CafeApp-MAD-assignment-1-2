package com.example.cafeapp;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

/** Offers from a string-array, shown with Android's default ArrayAdapter. */
public class OffersActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_offers);
        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        OfferStore store = new OfferStore(this);
        ListView lvOffers = findViewById(R.id.lvOffers);
        lvOffers.setAdapter(ArrayAdapter.createFromResource(this,
                R.array.offers, android.R.layout.simple_list_item_single_choice));
        lvOffers.setChoiceMode(ListView.CHOICE_MODE_SINGLE);
        lvOffers.setItemChecked(store.getSelected(), true);

        lvOffers.setOnItemClickListener((parent, view, position, id) -> {
            store.select(position);
            Toast.makeText(this, position == 0 ? R.string.offer_removed : R.string.offer_applied,
                    Toast.LENGTH_SHORT).show();
        });
    }
}
