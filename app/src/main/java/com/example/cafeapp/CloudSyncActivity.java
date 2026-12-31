package com.example.cafeapp;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Saves the Firebase database URL and starts a sync. */
public class CloudSyncActivity extends AppCompatActivity {
    private TextInputLayout tilUrl;
    private TextInputEditText etUrl;
    private TextView tvPending, tvLastSync, tvResult;
    private Button btnSync;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cloud_sync);
        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        tilUrl = findViewById(R.id.tilUrl);
        etUrl = findViewById(R.id.etUrl);
        tvPending = findViewById(R.id.tvPending);
        tvLastSync = findViewById(R.id.tvLastSync);
        tvResult = findViewById(R.id.tvResult);
        btnSync = findViewById(R.id.btnSync);

        etUrl.setText(AppSettings.get(this, AppSettings.CLOUD_URL));
        btnSync.setOnClickListener(v -> saveAndSync());
        showStatus();
    }

    private void saveAndSync() {
        String url = Validators.text(etUrl);
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        if (!url.matches("https://[\\w.-]+")) {
            tilUrl.setError(getString(R.string.error_cloud_url));
            return;
        }
        tilUrl.setError(null);
        AppSettings.put(this, AppSettings.CLOUD_URL, url);

        btnSync.setEnabled(false);
        tvResult.setText(R.string.syncing);
        SyncManager.start(this, (result, error) -> {
            btnSync.setEnabled(true);
            tvResult.setText(error == null
                    ? getString(R.string.sync_done, result.uploaded, result.downloaded)
                    : getString(R.string.sync_failed, error));
            showStatus();
        });
    }

    private void showStatus() {
        tvPending.setText(getString(R.string.sync_pending, CafeDbHelper.get(this).getPendingCount()));
        String lastSync = AppSettings.get(this, AppSettings.LAST_SYNC);
        tvLastSync.setText(getString(R.string.last_sync,
                lastSync.isEmpty() ? getString(R.string.never) : lastSync));
    }
}
