package com.example.cafeapp;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Web service demo: dessert ideas from TheMealDB REST API.
 * The last list is saved, so it can still be read offline.
 */
public class RecipesActivity extends AppCompatActivity {
    private static final String API = "https://www.themealdb.com/api/json/v1/1/";
    private static final String KEY_LIST = "dessert_list";

    private SharedPreferences cache;
    private ArrayAdapter<Recipe> adapter;
    private ProgressBar progress;
    private TextView tvStatus;
    private Button btnReload;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_recipes);
        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        cache = getSharedPreferences("recipe_cache", MODE_PRIVATE);
        progress = findViewById(R.id.progress);
        tvStatus = findViewById(R.id.tvStatus);
        btnReload = findViewById(R.id.btnReload);
        btnReload.setOnClickListener(v -> loadRecipes());

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1);
        ListView lvRecipes = findViewById(R.id.lvRecipes);
        lvRecipes.setAdapter(adapter);
        lvRecipes.setOnItemClickListener((parent, view, position, id) ->
                loadDetails(adapter.getItem(position)));

        loadRecipes();
    }

    /** GET filter.php?c=Dessert */
    private void loadRecipes() {
        setLoading(true);
        HttpClient.getAsync(API + "filter.php?c=Dessert", new HttpClient.Callback() {
            @Override
            public void onSuccess(String body) {
                if (isDestroyed()) return;
                setLoading(false);
                if (showList(body)) {
                    cache.edit().putString(KEY_LIST, body).apply();
                    tvStatus.setText(R.string.recipes_online);
                } else {
                    tvStatus.setText(R.string.recipes_failed);
                }
            }

            @Override
            public void onError(String message) {
                if (isDestroyed()) return;
                setLoading(false);
                boolean shown = showList(cache.getString(KEY_LIST, ""));
                tvStatus.setText(shown ? R.string.recipes_offline : R.string.recipes_failed);
            }
        });
    }

    /** Parses the JSON and fills the adapter. Returns false if the JSON is not valid. */
    private boolean showList(String json) {
        try {
            JSONArray meals = new JSONObject(json).getJSONArray("meals");
            adapter.clear();
            for (int i = 0; i < meals.length(); i++) {
                JSONObject meal = meals.getJSONObject(i);
                adapter.add(new Recipe(meal.getString("idMeal"), meal.getString("strMeal")));
            }
            return true;
        } catch (JSONException e) {
            return false;
        }
    }

    /** GET lookup.php?i=ID */
    private void loadDetails(Recipe recipe) {
        setLoading(true);
        HttpClient.getAsync(API + "lookup.php?i=" + recipe.id, new HttpClient.Callback() {
            @Override
            public void onSuccess(String body) {
                if (isDestroyed()) return;
                setLoading(false);
                try {
                    JSONObject meal = new JSONObject(body).getJSONArray("meals").getJSONObject(0);
                    showDetails(recipe, meal.getString("strInstructions"));
                } catch (JSONException e) {
                    tvStatus.setText(R.string.recipes_failed);
                }
            }

            @Override
            public void onError(String message) {
                if (isDestroyed()) return;
                setLoading(false);
                tvStatus.setText(R.string.details_need_internet);
            }
        });
    }

    private void showDetails(Recipe recipe, String instructions) {
        new AlertDialog.Builder(this)
                .setTitle(recipe.name)
                .setMessage(instructions)
                .setPositiveButton(R.string.add_item, (dialog, which) -> {
                    CafeItem item = new CafeItem();
                    item.name = recipe.name;
                    item.category = "Desserts";
                    item.description = getString(R.string.recipe_description);
                    ItemFormDialog.show(this, item, () -> tvStatus.setText(R.string.item_saved));
                })
                .setNegativeButton(R.string.close, null)
                .show();
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnReload.setEnabled(!loading);
    }
}
