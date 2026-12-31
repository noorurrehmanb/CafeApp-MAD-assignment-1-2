package com.example.cafeapp;

import android.graphics.BitmapFactory;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** AI module: Google ML Kit reads a menu photo and finds the items and prices in it. */
public class ScanMenuActivity extends AppCompatActivity {
    private TextRecognizer recognizer;
    private ImageView ivPhoto;
    private TextView tvStatus;
    private ArrayAdapter<String> adapter;
    private final List<CafeItem> found = new ArrayList<>();

    /** Android's own picker returns the chosen image, so no storage permission is needed. */
    private final ActivityResultLauncher<String> pickImage = registerForActivityResult(
            new ActivityResultContracts.GetContent(), this::onImagePicked);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scan_menu);
        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        ivPhoto = findViewById(R.id.ivPhoto);
        tvStatus = findViewById(R.id.tvStatus);
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1);
        ListView lvFound = findViewById(R.id.lvFound);
        lvFound.setAdapter(adapter);
        lvFound.setOnItemClickListener((parent, view, position, id) -> addToMenu(position));

        findViewById(R.id.btnChoose).setOnClickListener(v -> pickImage.launch("image/*"));
        findViewById(R.id.btnSample).setOnClickListener(v -> {
            ivPhoto.setImageResource(R.drawable.sample_menu);
            recognise(InputImage.fromBitmap(BitmapFactory.decodeResource(
                    getResources(), R.drawable.sample_menu), 0));
        });
    }

    private void onImagePicked(Uri uri) {
        if (uri == null) return; // cancelled
        try {
            InputImage image = InputImage.fromFilePath(this, uri);
            ivPhoto.setImageURI(uri);
            recognise(image);
        } catch (IOException e) {
            tvStatus.setText(R.string.scan_failed);
        }
    }

    /** Runs the on-device model. It works without internet. */
    private void recognise(InputImage image) {
        tvStatus.setText(R.string.scanning);
        recognizer.process(image)
                .addOnSuccessListener(this::showItems)
                .addOnFailureListener(e -> tvStatus.setText(R.string.scan_failed));
    }

    private void showItems(Text text) {
        List<MenuTextParser.TextPiece> pieces = new ArrayList<>();
        for (Text.TextBlock block : text.getTextBlocks()) {
            for (Text.Line line : block.getLines()) {
                Rect box = line.getBoundingBox();
                if (box != null) {
                    pieces.add(new MenuTextParser.TextPiece(
                            line.getText(), box.left, box.top, box.bottom));
                }
            }
        }
        found.clear();
        found.addAll(MenuTextParser.parse(pieces));
        refreshList();
        tvStatus.setText(found.isEmpty() ? R.string.scan_nothing : R.string.scan_found);
    }

    /** The user checks the scanned values in the form before saving. */
    private void addToMenu(int position) {
        CafeItem item = found.get(position);
        ItemFormDialog.show(this, item, () -> {
            found.remove(item);
            refreshList();
            tvStatus.setText(R.string.item_saved);
        });
    }

    private void refreshList() {
        adapter.clear();
        for (CafeItem item : found) {
            adapter.add(getString(R.string.scan_row, item.name, item.price));
        }
    }

    @Override
    protected void onDestroy() {
        recognizer.close();
        super.onDestroy();
    }
}
