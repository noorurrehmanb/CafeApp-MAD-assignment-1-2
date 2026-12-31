package com.example.cafeapp;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import java.util.Locale;

/** Shows the café on OpenStreetMap's embedded map, which needs no API key. */
public class MapActivity extends AppCompatActivity {
    private static final double LATITUDE = 33.6490;
    private static final double LONGITUDE = 73.0815;
    private static final double SPAN = 0.006; // how much area is visible

    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_map);
        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        webView = findViewById(R.id.webView);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.setWebViewClient(new WebViewClient());
        webView.loadUrl(String.format(Locale.US,
                "https://www.openstreetmap.org/export/embed.html"
                        + "?bbox=%.4f%%2C%.4f%%2C%.4f%%2C%.4f&layer=mapnik&marker=%.4f%%2C%.4f",
                LONGITUDE - SPAN, LATITUDE - SPAN, LONGITUDE + SPAN, LATITUDE + SPAN,
                LATITUDE, LONGITUDE));

        findViewById(R.id.btnOpenMaps).setOnClickListener(v -> openMapsApp());
    }

    /** Implicit intent: any installed maps app can answer it. */
    private void openMapsApp() {
        Uri uri = Uri.parse(String.format(Locale.US, "geo:%1$.4f,%2$.4f?q=%1$.4f,%2$.4f(%3$s)",
                LATITUDE, LONGITUDE, Uri.encode(getString(R.string.app_name))));
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.no_app_found, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onDestroy() {
        webView.destroy();
        super.onDestroy();
    }
}
